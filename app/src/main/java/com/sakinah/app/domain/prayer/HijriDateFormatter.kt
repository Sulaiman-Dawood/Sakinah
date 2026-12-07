package com.sakinah.app.domain.prayer

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit

/**
 * Formats Islamic Hijri dates and calculates exact upcoming Islamic event countdowns
 * using Java's built-in Umm al-Qura HijrahDate calendar.
 */
object HijriDateFormatter {

    private val monthNames = listOf(
        "Muharram",
        "Safar",
        "Rabi' al-Awwal",
        "Rabi' al-Thani",
        "Jumada al-Ula",
        "Jumada al-Akhirah",
        "Rajab",
        "Sha'ban",
        "Ramadan",
        "Shawwal",
        "Dhu al-Qi'dah",
        "Dhu al-Hijjah"
    )

    private val arabicMonthNames = listOf(
        "محرم",
        "صفر",
        "ربيع الأول",
        "ربيع الآخر",
        "جمادى الأولى",
        "جمادى الآخرة",
        "رجب",
        "شعبان",
        "رمضان",
        "شوال",
        "ذو القعدة",
        "ذو الحجة"
    )

    data class HijriDateInfo(
        val day: Int,
        val monthName: String,
        val arabicMonthName: String,
        val year: Int
    ) {
        val formattedEnglish: String get() = "$day $monthName $year AH"
        val formattedShort: String get() = "$day $monthName"
    }

    data class IslamicEvent(
        val id: String,
        val titleEn: String,
        val titleAr: String,
        val hijriDay: Int,
        val hijriMonth: Int,
        val hijriYear: Int,
        val gregorianDate: LocalDate,
        val daysRemaining: Long
    ) {
        val hijriDateInfo: HijriDateInfo
            get() = HijriDateInfo(
                day = hijriDay,
                monthName = monthNames[(hijriMonth - 1).coerceIn(0, 11)],
                arabicMonthName = arabicMonthNames[(hijriMonth - 1).coerceIn(0, 11)],
                year = hijriYear
            )
    }

    private data class EventSpec(
        val id: String,
        val titleEn: String,
        val titleAr: String,
        val month: Int,
        val day: Int
    )

    private val majorEvents = listOf(
        EventSpec("new_year", "Islamic New Year", "رأس السنة الهجرية", 1, 1),
        EventSpec("ashura", "Day of Ashura", "يوم عاشوراء", 1, 10),
        EventSpec("mawlid", "Mawlid al-Nabi", "المولد النبوي", 3, 12),
        EventSpec("isra_miraj", "Isra' and Mi'raj", "الإسراء والمعراج", 7, 27),
        EventSpec("mid_shaban", "Mid-Sha'ban", "ليلة النصف من شعبان", 8, 15),
        EventSpec("ramadan", "Start of Ramadan", "بداية رمضان", 9, 1),
        EventSpec("laylat_qadr", "Laylat al-Qadr (27th)", "ليلة القدر", 9, 27),
        EventSpec("eid_fitr", "Eid al-Fitr", "عيد الفطر", 10, 1),
        EventSpec("arafah", "Day of Arafah", "يوم عرفة", 12, 9),
        EventSpec("eid_adha", "Eid al-Adha", "عيد الأضحى", 12, 10)
    )

    fun format(date: LocalDate, dayOffset: Int = 0): HijriDateInfo {
        val adjustedDate = date.plusDays(dayOffset.coerceIn(-2, 2).toLong())
        val hijrah = runCatching { HijrahDate.from(adjustedDate) }.getOrNull()
            ?: return HijriDateInfo(day = 1, monthName = monthNames[0], arabicMonthName = arabicMonthNames[0], year = 1447)
        val day = hijrah.get(ChronoField.DAY_OF_MONTH)
        val monthIndex = (hijrah.get(ChronoField.MONTH_OF_YEAR) - 1).coerceIn(0, 11)
        val year = hijrah.get(ChronoField.YEAR)
        return HijriDateInfo(
            day = day,
            monthName = monthNames[monthIndex],
            arabicMonthName = arabicMonthNames[monthIndex],
            year = year
        )
    }

    /**
     * Returns all major Islamic events sorted chronologically from nearest to farthest,
     * honoring the user's Hijri day offset.
     */
    fun upcomingEvents(today: LocalDate, dayOffset: Int = 0): List<IslamicEvent> {
        val clampedOffset = dayOffset.coerceIn(-2, 2).toLong()
        val effectiveToday = today.plusDays(clampedOffset)
        val currentHijri = runCatching { HijrahDate.from(effectiveToday) }.getOrNull() ?: return emptyList()
        val currentYear = currentHijri.get(ChronoField.YEAR)

        return majorEvents.mapNotNull { spec ->
            runCatching {
                var targetYear = currentYear
                var targetGregorian = LocalDate.from(HijrahDate.of(targetYear, spec.month, spec.day))
                    .minusDays(clampedOffset)
                if (targetGregorian.isBefore(today)) {
                    targetYear += 1
                    targetGregorian = LocalDate.from(HijrahDate.of(targetYear, spec.month, spec.day))
                        .minusDays(clampedOffset)
                }
                val daysLeft = ChronoUnit.DAYS.between(today, targetGregorian).coerceAtLeast(0L)
                IslamicEvent(
                    id = spec.id,
                    titleEn = spec.titleEn,
                    titleAr = spec.titleAr,
                    hijriDay = spec.day,
                    hijriMonth = spec.month,
                    hijriYear = targetYear,
                    gregorianDate = targetGregorian,
                    daysRemaining = daysLeft
                )
            }.getOrNull()
        }.sortedBy { it.daysRemaining }
    }

    fun localizeDigits(input: String, useArabicNumerals: Boolean): String {
        if (!useArabicNumerals) return input
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(('٠'.code + (ch - '0')).toChar())
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }
}
