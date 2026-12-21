package com.sakinah.app.domain.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

enum class AppLanguage(val displayName: String, val isRtl: Boolean) {
    ENGLISH("English", false),
    ARABIC("العربية", true)
}

enum class PrayerName(
    val displayName: String,
    val arabicName: String,
    val isObligatory: Boolean = true
) {
    FAJR("Fajr", "الفجر", true),
    SUNRISE("Sunrise", "الشروق", false),
    DHUHR("Dhuhr", "الظهر", true),
    ASR("Asr", "العصر", true),
    MAGHRIB("Maghrib", "المغرب", true),
    ISHA("Isha", "العشاء", true);

    fun localizedName(language: AppLanguage, isFriday: Boolean = false): String =
        if (this == DHUHR && isFriday) {
            if (language == AppLanguage.ARABIC) "الجمعة" else "Friday Prayer"
        } else {
            if (language == AppLanguage.ARABIC) arabicName else displayName
        }

    fun localizedName(language: AppLanguage, date: LocalDate): String =
        localizedName(language, date.dayOfWeek == DayOfWeek.FRIDAY)

    fun localizedCompactName(language: AppLanguage, isFriday: Boolean = false): String =
        if (this == DHUHR && isFriday) {
            if (language == AppLanguage.ARABIC) "الجمعة" else "Friday"
        } else {
            localizedName(language, isFriday = false)
        }
}

enum class CalculationMethod(
    val displayName: String,
    val arabicDisplayName: String,
    val shortName: String,
    val fajrAngle: Double,
    val ishaAngle: Double?,
    val ishaMinutesAfterMaghrib: Int? = null,
    val dhuhrOffsetMinutes: Int = 1
) {
    UMM_AL_QURA(
        displayName = "Umm al-Qura, Makkah",
        arabicDisplayName = "أم القرى، مكة المكرمة",
        shortName = "Umm al-Qura",
        fajrAngle = 18.5,
        ishaAngle = null,
        ishaMinutesAfterMaghrib = 90
    ),
    MUSLIM_WORLD_LEAGUE(
        displayName = "Muslim World League",
        arabicDisplayName = "رابطة العالم الإسلامي",
        shortName = "MWL",
        fajrAngle = 18.0,
        ishaAngle = 17.0
    ),
    ISNA(
        displayName = "Islamic Society of North America",
        arabicDisplayName = "الجمعية الإسلامية لأمريكا الشمالية",
        shortName = "ISNA",
        fajrAngle = 15.0,
        ishaAngle = 15.0
    ),
    EGYPTIAN(
        displayName = "Egyptian General Authority",
        arabicDisplayName = "الهيئة المصرية العامة للمساحة",
        shortName = "Egyptian",
        fajrAngle = 19.5,
        ishaAngle = 17.5
    ),
    KARACHI(
        displayName = "University of Islamic Sciences, Karachi",
        arabicDisplayName = "جامعة العلوم الإسلامية، كراتشي",
        shortName = "Karachi",
        fajrAngle = 18.0,
        ishaAngle = 18.0
    ),
    DUBAI(
        displayName = "Dubai / Gulf Region",
        arabicDisplayName = "دبي / الخليج",
        shortName = "Dubai",
        fajrAngle = 18.2,
        ishaAngle = 18.2
    ),
    SINGAPORE(
        displayName = "MUIS, Singapore",
        arabicDisplayName = "المجلس الإسلامي، سنغافورة",
        shortName = "Singapore",
        fajrAngle = 20.0,
        ishaAngle = 18.0
    ),
    TURKEY(
        displayName = "Diyanet, Turkey",
        arabicDisplayName = "رئاسة الشؤون الدينية، تركيا",
        shortName = "Diyanet",
        fajrAngle = 18.0,
        ishaAngle = 17.0
    );

    fun localizedName(language: AppLanguage): String =
        if (language == AppLanguage.ARABIC) arabicDisplayName else displayName
}

enum class AsrMethod(val displayName: String, val arabicName: String, val shadowFactor: Int) {
    STANDARD("Standard (Shafi'i)", "الجمهور (الشافعي)", 1),
    HANAFI("Hanafi", "الحنفي", 2);

    fun localizedName(language: AppLanguage): String =
        if (language == AppLanguage.ARABIC) arabicName else displayName
}

enum class HighLatitudeRule(val displayName: String, val arabicName: String) {
    ANGLE_BASED("Angle-Based", "حسب الزاوية"),
    SEVENTH_OF_NIGHT("Seventh of Night", "سُبع الليل"),
    MIDDLE_OF_NIGHT("Middle of Night", "منتصف الليل");

    fun localizedName(language: AppLanguage): String =
        if (language == AppLanguage.ARABIC) arabicName else displayName
}

enum class NotificationTone(
    val displayName: String,
    val arabicName: String,
    val description: String,
    val arabicDescription: String,
    val usesMuezzin: Boolean
) {
    SAKINAH_CHIME(
        displayName = "Sakinah Chime",
        arabicName = "نغمة سكينة",
        description = "Calm minimalist ambient chime",
        arabicDescription = "نغمة هادئة وبسيطة للتنبيه",
        usesMuezzin = false
    ),
    TAKBIR_ONLY(
        displayName = "Takbiratayn",
        arabicName = "التكبيرتين",
        description = "Opening Takbiratayn by your chosen muezzin",
        arabicDescription = "التكبيرتين بصوت المؤذن المختار",
        usesMuezzin = true
    );

    fun localizedName(language: AppLanguage): String =
        if (language == AppLanguage.ARABIC) arabicName else displayName

    fun localizedDescription(language: AppLanguage): String =
        if (language == AppLanguage.ARABIC) arabicDescription else description
}

enum class Muezzin(
    val displayName: String,
    val arabicName: String,
    val origin: String,
    val arabicOrigin: String
) {
    MAKKAH_ALI_MULLA(
        displayName = "Ali Ahmed Mulla",
        arabicName = "علي أحمد ملا",
        origin = "Masjid al-Haram, Makkah",
        arabicOrigin = "المسجد الحرام، مكة المكرمة"
    ),
    MADINAH_ESSAM_BUKHARI(
        displayName = "Essam Bukhari",
        arabicName = "عصام بخاري",
        origin = "Al-Masjid an-Nabawi, Madinah",
        arabicOrigin = "المسجد النبوي، المدينة المنورة"
    ),
    MISHARY_ALAFASY(
        displayName = "Mishary Rashid Alafasy",
        arabicName = "مشاري راشد العفاسي",
        origin = "Kuwait",
        arabicOrigin = "الكويت"
    ),
    ABDUL_BASIT(
        displayName = "Abdul Basit Abd us-Samad",
        arabicName = "عبد الباسط عبد الصمد",
        origin = "Cairo, Egypt",
        arabicOrigin = "القاهرة، مصر"
    ),
    MUHAMMAD_RIFAT(
        displayName = "Muhammad Rifat",
        arabicName = "محمد رفعت",
        origin = "Classic Egyptian",
        arabicOrigin = "مصر · تراثي"
    ),
    NASSER_AL_QATAMI(
        displayName = "Nasser Al-Qatami",
        arabicName = "ناصر القطامي",
        origin = "Riyadh, Saudi Arabia",
        arabicOrigin = "الرياض، السعودية"
    ),
    MANSOUR_AL_ZAHRANI(
        displayName = "Mansour Al-Zahrani",
        arabicName = "منصور الزهراني",
        origin = "Hijazi Style",
        arabicOrigin = "الأسلوب الحجازي"
    ),
    AL_AQSA(
        displayName = "Naji Qazzaz",
        arabicName = "ناجي قزاز",
        origin = "Al-Quds",
        arabicOrigin = "القدس الشريف"
    );

    fun localizedName(language: AppLanguage): String =
        if (language == AppLanguage.ARABIC) arabicName else displayName

    fun localizedOrigin(language: AppLanguage): String =
        if (language == AppLanguage.ARABIC) arabicOrigin else origin
}

enum class SkyCondition(val label: String) {
    CLEAR("Clear Sky"),
    PARTLY_CLOUDY("Cloudy"),
    RAIN("Rain")
}

enum class SkyPhase(val label: String) {
    DEEP_NIGHT("Night"),
    FAJR_DAWN("Dawn"),
    SUNRISE("Sunrise"),
    DAYLIGHT("Day"),
    ASR_GOLDEN("Late Afternoon"),
    MAGHRIB_SUNSET("Sunset"),
    ISHA_DUSK("Dusk")
}

data class PrayerLocation(
    val id: String,
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val zoneId: String,
    val isCurrentGps: Boolean = false
) {
    val zone: ZoneId
        get() = runCatching { ZoneId.of(zoneId) }.getOrElse { ZoneId.systemDefault() }

    val displaySubtitle: String
        get() = if (country.isNotBlank()) country else String.format("%.2f°, %.2f°", latitude, longitude)
}

data class PrayerEntry(
    val name: PrayerName,
    val time: ZonedDateTime
)

data class PrayerMinuteOffsets(
    val fajr: Int = 0,
    val sunrise: Int = 0,
    val dhuhr: Int = 0,
    val asr: Int = 0,
    val maghrib: Int = 0,
    val isha: Int = 0
) {
    fun offsetOf(name: PrayerName): Int = when (name) {
        PrayerName.FAJR -> fajr
        PrayerName.SUNRISE -> sunrise
        PrayerName.DHUHR -> dhuhr
        PrayerName.ASR -> asr
        PrayerName.MAGHRIB -> maghrib
        PrayerName.ISHA -> isha
    }

    fun withOffset(name: PrayerName, minutes: Int): PrayerMinuteOffsets {
        val clamped = minutes.coerceIn(-30, 30)
        return when (name) {
            PrayerName.FAJR -> copy(fajr = clamped)
            PrayerName.SUNRISE -> copy(sunrise = clamped)
            PrayerName.DHUHR -> copy(dhuhr = clamped)
            PrayerName.ASR -> copy(asr = clamped)
            PrayerName.MAGHRIB -> copy(maghrib = clamped)
            PrayerName.ISHA -> copy(isha = clamped)
        }
    }

    val hasAnyAdjustment: Boolean
        get() = fajr != 0 || sunrise != 0 || dhuhr != 0 || asr != 0 || maghrib != 0 || isha != 0
}

enum class PrayerAlertSound(
    val labelEn: String,
    val labelAr: String,
    val muezzin: Muezzin? = null
) {
    SYSTEM_DEFAULT("System Default", "الافتراضي للنظام", null),
    TAKBIR_MAKKAH_ALI_MULLA("Takbiratayn - Ali Ahmed Mulla", "التكبيرتين - علي أحمد ملا", Muezzin.MAKKAH_ALI_MULLA),
    TAKBIR_MADINAH_ESSAM_BUKHARI("Takbiratayn - Essam Bukhari", "التكبيرتين - عصام بخاري", Muezzin.MADINAH_ESSAM_BUKHARI),
    TAKBIR_MISHARY_ALAFASY("Takbiratayn - Mishary Rashid Alafasy", "التكبيرتين - مشاري راشد العفاسي", Muezzin.MISHARY_ALAFASY),
    TAKBIR_ABDUL_BASIT("Takbiratayn - Abdul Basit Abd us-Samad", "التكبيرتين - عبد الباسط عبد الصمد", Muezzin.ABDUL_BASIT),
    TAKBIR_MUHAMMAD_RIFAT("Takbiratayn - Muhammad Rifat", "التكبيرتين - محمد رفعت", Muezzin.MUHAMMAD_RIFAT),
    TAKBIR_NASSER_AL_QATAMI("Takbiratayn - Nasser Al-Qatami", "التكبيرتين - ناصر القطامي", Muezzin.NASSER_AL_QATAMI),
    TAKBIR_MANSOUR_AL_ZAHRANI("Takbiratayn - Mansour Al-Zahrani", "التكبيرتين - منصور الزهراني", Muezzin.MANSOUR_AL_ZAHRANI),
    TAKBIR_AL_AQSA("Takbiratayn - Naji Qazzaz", "التكبيرتين - ناجي قزاز", Muezzin.AL_AQSA),
    SILENT("Silent", "بدون صوت", null);

    fun localizedName(language: AppLanguage): String =
        if (language == AppLanguage.ARABIC) labelAr else labelEn
}

data class PrayerNotificationConfig(
    val atTimeEnabled: Boolean = true,
    val beforeEnabled: Boolean = false,
    val beforeMinutes: Int = 10,
    val sound: PrayerAlertSound = PrayerAlertSound.SYSTEM_DEFAULT
)

data class AlarmPreferences(
    val leadMinutes: Map<PrayerName, Int> = mapOf(
        PrayerName.FAJR to 0,
        PrayerName.DHUHR to 0,
        PrayerName.ASR to 0,
        PrayerName.MAGHRIB to 0,
        PrayerName.ISHA to 0
    ),
    val prayerConfigs: Map<PrayerName, PrayerNotificationConfig> = mapOf(
        PrayerName.FAJR to PrayerNotificationConfig(atTimeEnabled = true, beforeEnabled = false, beforeMinutes = 10),
        PrayerName.SUNRISE to PrayerNotificationConfig(atTimeEnabled = false, beforeEnabled = false, beforeMinutes = 10),
        PrayerName.DHUHR to PrayerNotificationConfig(atTimeEnabled = true, beforeEnabled = false, beforeMinutes = 10),
        PrayerName.ASR to PrayerNotificationConfig(atTimeEnabled = true, beforeEnabled = false, beforeMinutes = 10),
        PrayerName.MAGHRIB to PrayerNotificationConfig(atTimeEnabled = true, beforeEnabled = false, beforeMinutes = 10),
        PrayerName.ISHA to PrayerNotificationConfig(atTimeEnabled = true, beforeEnabled = false, beforeMinutes = 10)
    ),
    val fajrSunriseScheduleEnabled: Boolean = false,
    val qiyamEnabled: Boolean = false,
    val shuruqEnabled: Boolean = false,
    val dhuhaEnabled: Boolean = false,
    val dhuhaHour: Int = 9,
    val dhuhaMinute: Int = 0,
    val witrEnabled: Boolean = false,
    val witrHour: Int = 23,
    val witrMinute: Int = 0,
    val fridayLastHourEnabled: Boolean = false,
    val jumuahEnabled: Boolean = true,
    val suhoorEnabled: Boolean = false,
    val suhoorLeadMinutes: Int = 45,
    val iftarEnabled: Boolean = false,
    val arafahEnabled: Boolean = false,
    val monThuFastingEnabled: Boolean = false,
    val whiteDaysFastingEnabled: Boolean = false,
    val khatmahReminderEnabled: Boolean = false,
    val khatmahReminderHour: Int = 13,
    val khatmahReminderMinute: Int = 0,
    val khatmahFollowUpEnabled: Boolean = false,
    val khatmahFollowUpHour: Int = 22,
    val khatmahFollowUpMinute: Int = 0,
    val kahfEnabled: Boolean = false,
    val kahfHour: Int = 10,
    val kahfMinute: Int = 0,
    val mulkEnabled: Boolean = false,
    val mulkHour: Int = 22,
    val mulkMinute: Int = 0,
    val baqarahEnabled: Boolean = false,
    val baqarahHour: Int = 20,
    val baqarahMinute: Int = 0,
    val morningAthkarEnabled: Boolean = false,
    val morningAthkarHour: Int = 7,
    val morningAthkarMinute: Int = 0,
    val eveningAthkarEnabled: Boolean = false,
    val eveningAthkarHour: Int = 17,
    val eveningAthkarMinute: Int = 0,
    val sleepAthkarEnabled: Boolean = false,
    val sleepAthkarHour: Int = 22,
    val sleepAthkarMinute: Int = 30,
    val salawatEnabled: Boolean = false,
    val shortAthkarEnabled: Boolean = false,
    val shortAthkarDailyCount: Int = 3,
    val appUpdatesEnabled: Boolean = false,
    val silentDuringPrayerEnabled: Boolean = false,
    val silentDurationMinutes: Int = 20,
    val silentPrayers: Set<PrayerName> = setOf(
        PrayerName.FAJR,
        PrayerName.DHUHR,
        PrayerName.ASR,
        PrayerName.MAGHRIB,
        PrayerName.ISHA
    )
) {
    fun leadMinutesFor(prayer: PrayerName): Int = leadMinutes[prayer] ?: 0

    fun configFor(prayer: PrayerName): PrayerNotificationConfig =
        prayerConfigs[prayer] ?: PrayerNotificationConfig(atTimeEnabled = prayer != PrayerName.SUNRISE)
}

data class PrayerSchedule(
    val date: LocalDate,
    val location: PrayerLocation,
    val fajr: ZonedDateTime,
    val sunrise: ZonedDateTime,
    val duhaStart: ZonedDateTime,
    val dhuha: ZonedDateTime,
    val dhuhr: ZonedDateTime,
    val asr: ZonedDateTime,
    val maghrib: ZonedDateTime,
    val isha: ZonedDateTime,
    val nextDayFajr: ZonedDateTime,
    val firstThirdOfNight: ZonedDateTime,
    val islamicMidnight: ZonedDateTime,
    val lastThirdOfNight: ZonedDateTime
) {
    val entries: List<PrayerEntry>
        get() = listOf(
            PrayerEntry(PrayerName.FAJR, fajr),
            PrayerEntry(PrayerName.SUNRISE, sunrise),
            PrayerEntry(PrayerName.DHUHR, dhuhr),
            PrayerEntry(PrayerName.ASR, asr),
            PrayerEntry(PrayerName.MAGHRIB, maghrib),
            PrayerEntry(PrayerName.ISHA, isha)
        )

    fun timeOf(name: PrayerName): ZonedDateTime = when (name) {
        PrayerName.FAJR -> fajr
        PrayerName.SUNRISE -> sunrise
        PrayerName.DHUHR -> dhuhr
        PrayerName.ASR -> asr
        PrayerName.MAGHRIB -> maghrib
        PrayerName.ISHA -> isha
    }
}

data class ActivePrayerInfo(
    val currentPhaseName: PrayerName,
    val nextPrayerName: PrayerName,
    val nextPrayerTime: ZonedDateTime,
    val remainingMillis: Long,
    val currentWindowProgress: Float,
    val daylightProgress: Float,
    val daylightDurationMinutes: Long
)

data class IqamahDurations(
    val fajr: Int = 20,
    val dhuhr: Int = 15,
    val asr: Int = 15,
    val maghrib: Int = 10,
    val isha: Int = 15
) {
    fun minutesFor(prayer: PrayerName): Int = when (prayer) {
        PrayerName.FAJR -> fajr
        PrayerName.SUNRISE -> 0
        PrayerName.DHUHR -> dhuhr
        PrayerName.ASR -> asr
        PrayerName.MAGHRIB -> maghrib
        PrayerName.ISHA -> isha
    }

    fun withMinutes(prayer: PrayerName, minutes: Int): IqamahDurations {
        val clamped = minutes.coerceIn(0, 60)
        return when (prayer) {
            PrayerName.FAJR -> copy(fajr = clamped)
            PrayerName.SUNRISE -> this
            PrayerName.DHUHR -> copy(dhuhr = clamped)
            PrayerName.ASR -> copy(asr = clamped)
            PrayerName.MAGHRIB -> copy(maghrib = clamped)
            PrayerName.ISHA -> copy(isha = clamped)
        }
    }
}

data class ActiveIqamahInfo(
    val prayerName: PrayerName,
    val adhanTime: ZonedDateTime,
    val iqamahTime: ZonedDateTime,
    val durationMinutes: Int
)

data class QiblaInfo(
    val bearingDegrees: Double,
    val distanceKm: Double
) {
    val cardinalDirection: String
        get() {
            val dirs = listOf("N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW")
            val index = (((bearingDegrees % 360.0) + 360.0) % 360.0 / 22.5 + 0.5).toInt() % 16
            return dirs[index]
        }

    val arabicCardinalDirection: String
        get() {
            val dirs = listOf("ش", "ششق", "شق", "قشق", "ق", "قجق", "جق", "ججق", "ج", "ججغ", "جغ", "غجغ", "غ", "غشغ", "شغ", "ششغ")
            val index = (((bearingDegrees % 360.0) + 360.0) % 360.0 / 22.5 + 0.5).toInt() % 16
            return dirs[index]
        }

    fun localizedCardinal(language: AppLanguage): String =
        if (language == AppLanguage.ARABIC) arabicCardinalDirection else cardinalDirection
}

data class SkyMomentState(
    val solarAltitudeDegrees: Double,
    val sunArcProgress: Float,
    val moonArcProgress: Float,
    val minuteOfDay: Float,
    val phase: SkyPhase,
    val skyCondition: SkyCondition,
    val daylightFactor: Float,
    val horizonWarmth: Float,
    val starVisibility: Float,
    val lunarPhaseFraction: Float
)

enum class WidgetStyle(
    val labelEn: String,
    val labelAr: String
) {
    FROSTED_GLASS("Frosted Glass", "زجاج ضبابي"),
    DYNAMIC_SKY("Dynamic Sky", "سماء حيّة"),
    PURE_MONOCHROME("Monochrome", "أحادي اللون");

    fun localizedLabel(language: AppLanguage): String =
        if (language == AppLanguage.ARABIC) labelAr else labelEn
}

enum class TimeFormatPreference(
    val labelEn: String,
    val labelAr: String
) {
    SYSTEM_DEFAULT("System", "النظام"),
    TWELVE_HOUR("12-Hour", "12 ساعة"),
    TWENTY_FOUR_HOUR("24-Hour", "24 ساعة");

    fun localizedLabel(language: AppLanguage): String =
        if (language == AppLanguage.ARABIC) labelAr else labelEn
}

data class UserSettings(
    val selectedLocation: PrayerLocation,
    val savedLocations: List<PrayerLocation>,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val autoCalculationMethod: Boolean = true,
    val calculationMethod: CalculationMethod = CalculationMethod.UMM_AL_QURA,
    val showIsnaComparison: Boolean = false,
    val asrMethod: AsrMethod = AsrMethod.STANDARD,
    val highLatitudeRule: HighLatitudeRule = HighLatitudeRule.ANGLE_BASED,
    val daylightSavingEnabled: Boolean = false,
    val timeFormatPreference: TimeFormatPreference = TimeFormatPreference.SYSTEM_DEFAULT,
    val use24HourFormat: Boolean = false,
    val showHijriDate: Boolean = true,
    val hijriDayOffset: Int = 0,
    val useArabicNumerals: Boolean = false,
    val showTomorrowPrayers: Boolean = false,
    val showSupererogatoryPrayers: Boolean = false,
    val autoLocationEnabled: Boolean = true,
    val notificationTone: NotificationTone = NotificationTone.SAKINAH_CHIME,
    val selectedMuezzin: Muezzin = Muezzin.MAKKAH_ALI_MULLA,
    val minuteOffsets: PrayerMinuteOffsets = PrayerMinuteOffsets(),
    val notificationsEnabled: Boolean = true,
    val enabledPrayerAlerts: Set<PrayerName> = setOf(
        PrayerName.FAJR,
        PrayerName.DHUHR,
        PrayerName.ASR,
        PrayerName.MAGHRIB,
        PrayerName.ISHA
    ),
    val alarmPreferences: AlarmPreferences = AlarmPreferences(),
    val widgetStyle: WidgetStyle = WidgetStyle.FROSTED_GLASS,
    val iqamahTimerEnabled: Boolean = false,
    val iqamahDurations: IqamahDurations = IqamahDurations(),
    val onboardingCompleted: Boolean = false,
    val persistentNotificationEnabled: Boolean = false
)
