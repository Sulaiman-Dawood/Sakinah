package com.sakinah.app

import com.sakinah.app.domain.model.AsrMethod
import com.sakinah.app.domain.model.CalculationMethod
import com.sakinah.app.domain.model.HighLatitudeRule
import com.sakinah.app.domain.model.PrayerLocation
import com.sakinah.app.domain.model.PrayerName
import com.sakinah.app.domain.model.SkyCondition
import com.sakinah.app.domain.prayer.DefaultCities
import com.sakinah.app.domain.prayer.HijriDateFormatter
import com.sakinah.app.domain.prayer.PrayerTimeCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

class PrayerTimeCalculatorTest {

    @Test
    fun meccaUmmAlQura_producesAccurateChronologicalPrayerTimes() {
        val date = LocalDate.of(2026, 3, 20) // Spring equinox
        val schedule = PrayerTimeCalculator.calculateSchedule(
            date = date,
            location = DefaultCities.mecca,
            method = CalculationMethod.UMM_AL_QURA
        )

        // Strictly chronological order
        assertTrue(schedule.fajr.isBefore(schedule.sunrise))
        assertTrue(schedule.sunrise.isBefore(schedule.dhuhr))
        assertTrue(schedule.dhuhr.isBefore(schedule.asr))
        assertTrue(schedule.asr.isBefore(schedule.maghrib))
        assertTrue(schedule.maghrib.isBefore(schedule.isha))
        assertTrue(schedule.isha.isBefore(schedule.islamicMidnight))
        assertTrue(schedule.islamicMidnight.isBefore(schedule.lastThirdOfNight))
        assertTrue(schedule.lastThirdOfNight.isBefore(schedule.nextDayFajr))

        // Umm al-Qura Isha must be exactly 90 minutes after Maghrib
        val maghribToIshaMinutes = Duration.between(schedule.maghrib, schedule.isha).toMinutes()
        assertEquals(90L, maghribToIshaMinutes)

        // Around equinox in Makkah: Sunrise ~6:26, Dhuhr ~12:29, Maghrib ~18:32 (Asia/Riyadh UTC+3)
        assertTrue("Sunrise hour expected ~6, got ${schedule.sunrise}", schedule.sunrise.hour == 6)
        assertTrue("Dhuhr hour expected ~12, got ${schedule.dhuhr}", schedule.dhuhr.hour == 12)
        assertTrue("Maghrib hour expected ~18, got ${schedule.maghrib}", schedule.maghrib.hour == 18)
    }

    @Test
    fun hanafiAsr_isLaterThanStandardAsr() {
        val date = LocalDate.of(2026, 6, 15)
        val standard = PrayerTimeCalculator.calculateSchedule(
            date = date,
            location = DefaultCities.london,
            method = CalculationMethod.MUSLIM_WORLD_LEAGUE,
            asrMethod = AsrMethod.STANDARD
        )
        val hanafi = PrayerTimeCalculator.calculateSchedule(
            date = date,
            location = DefaultCities.london,
            method = CalculationMethod.MUSLIM_WORLD_LEAGUE,
            asrMethod = AsrMethod.HANAFI
        )

        val diffMinutes = Duration.between(standard.asr, hanafi.asr).toMinutes()
        assertTrue("Hanafi Asr should be 45-95 min later in London summer, got $diffMinutes min", diffMinutes in 45..95)
    }

    @Test
    fun highLatitudeSummer_stockholmHandlesPersistentTwilightCleanly() {
        val stockholm = PrayerLocation(
            id = "stockholm",
            name = "Stockholm",
            country = "Sweden",
            latitude = 59.3293,
            longitude = 18.0686,
            zoneId = "Europe/Stockholm"
        )
        val schedule = PrayerTimeCalculator.calculateSchedule(
            date = LocalDate.of(2026, 6, 21), // Summer solstice
            location = stockholm,
            method = CalculationMethod.MUSLIM_WORLD_LEAGUE,
            highLatitudeRule = HighLatitudeRule.ANGLE_BASED
        )

        assertTrue(schedule.fajr.isBefore(schedule.sunrise))
        assertTrue(schedule.sunrise.isBefore(schedule.dhuhr))
        assertTrue(schedule.maghrib.isBefore(schedule.isha))
    }

    @Test
    fun activePrayer_transitionsProperlyAcrossDay() {
        val date = LocalDate.of(2026, 11, 26)
        val schedule = PrayerTimeCalculator.calculateSchedule(
            date = date,
            location = DefaultCities.mecca,
            method = CalculationMethod.UMM_AL_QURA
        )

        val midMorning = schedule.sunrise.plusHours(2)
        val activeMidMorning = PrayerTimeCalculator.calculateActivePrayer(midMorning, schedule)
        assertEquals(PrayerName.SUNRISE, activeMidMorning.currentPhaseName)
        assertEquals(PrayerName.DHUHR, activeMidMorning.nextPrayerName)
        assertTrue(activeMidMorning.remainingMillis > 0L)

        val lateNight = schedule.isha.plusHours(1)
        val activeLateNight = PrayerTimeCalculator.calculateActivePrayer(lateNight, schedule)
        assertEquals(PrayerName.ISHA, activeLateNight.currentPhaseName)
        assertEquals(PrayerName.FAJR, activeLateNight.nextPrayerName)
        assertEquals(schedule.nextDayFajr, activeLateNight.nextPrayerTime)
    }

    @Test
    fun qiblaDirection_isAccurateForMajorCities() {
        // London -> Makkah is ~119 degrees ESE, ~4,792 km
        val londonQibla = PrayerTimeCalculator.calculateQibla(51.5072, -0.1276)
        assertTrue("London Qibla expected ~119°, got ${londonQibla.bearingDegrees}", londonQibla.bearingDegrees in 117.0..121.0)
        assertTrue("London distance expected ~4792 km, got ${londonQibla.distanceKm}", londonQibla.distanceKm in 4750.0..4840.0)

        // New York -> Makkah is ~58.5 degrees ENE
        val nyQibla = PrayerTimeCalculator.calculateQibla(40.7128, -74.0060)
        assertTrue("NY Qibla expected ~58.5°, got ${nyQibla.bearingDegrees}", nyQibla.bearingDegrees in 57.0..60.0)
    }

    @Test
    fun skyMoment_distinguishesDayAndNightSmoothly() {
        val date = LocalDate.of(2026, 4, 15)
        val schedule = PrayerTimeCalculator.calculateSchedule(
            date = date,
            location = DefaultCities.mecca,
            method = CalculationMethod.UMM_AL_QURA
        )

        val noonMoment = PrayerTimeCalculator.calculateSkyMoment(
            now = ZonedDateTime.of(date, LocalTime.of(12, 30), DefaultCities.mecca.zone),
            schedule = schedule,
            skyCondition = SkyCondition.CLEAR
        )
        val midnightMoment = PrayerTimeCalculator.calculateSkyMoment(
            now = ZonedDateTime.of(date, LocalTime.of(2, 0), DefaultCities.mecca.zone),
            schedule = schedule,
            skyCondition = SkyCondition.CLEAR
        )

        assertTrue(noonMoment.daylightFactor > 0.9f)
        assertTrue(noonMoment.starVisibility < 0.05f)
        assertTrue(noonMoment.sunArcProgress in 0.4f..0.6f)

        assertTrue(midnightMoment.daylightFactor < 0.1f)
        assertTrue(midnightMoment.starVisibility > 0.85f)
        assertTrue(midnightMoment.moonArcProgress in 0.1f..0.9f)
    }

    @Test
    fun hijriDateFormatter_formatsValidDate() {
        val hijri = HijriDateFormatter.format(LocalDate.of(2026, 11, 26))
        assertTrue(hijri.year >= 1447)
        assertTrue(hijri.day in 1..30)
        assertTrue(hijri.formattedEnglish.endsWith("AH"))
    }

    @Test
    fun supererogatoryAndTomorrowSchedule_areChronologicallyConsistent() {
        val today = LocalDate.of(2026, 11, 26)
        val schedule = PrayerTimeCalculator.calculateSchedule(
            date = today,
            location = DefaultCities.mecca,
            method = CalculationMethod.UMM_AL_QURA
        )
        val tomorrow = PrayerTimeCalculator.calculateSchedule(
            date = today.plusDays(1),
            location = DefaultCities.mecca,
            method = CalculationMethod.UMM_AL_QURA
        )

        assertEquals(20L, Duration.between(schedule.sunrise, schedule.duhaStart).toMinutes())
        assertTrue(schedule.duhaStart.isBefore(schedule.dhuhr))
        assertTrue(schedule.maghrib.isBefore(schedule.firstThirdOfNight))
        assertTrue(schedule.firstThirdOfNight.isBefore(schedule.islamicMidnight))
        assertTrue(schedule.islamicMidnight.isBefore(schedule.lastThirdOfNight))
        assertTrue(schedule.lastThirdOfNight.isBefore(schedule.nextDayFajr))
        assertEquals(today.plusDays(1), tomorrow.date)
        assertTrue(tomorrow.fajr.isAfter(schedule.isha))
    }

    @Test
    fun preciseGeolocationFormatting_preservesNeighborhoodPrecision() {
        val en = com.sakinah.app.ui.theme.SakinahLocalization.formatPreciseLocation(
            name = "Maadi",
            country = "Cairo Governorate, Egypt",
            language = com.sakinah.app.domain.model.AppLanguage.ENGLISH
        )
        val ar = com.sakinah.app.ui.theme.SakinahLocalization.formatPreciseLocation(
            name = "المعادي",
            country = "محافظة القاهرة، مصر",
            language = com.sakinah.app.domain.model.AppLanguage.ARABIC
        )
        assertEquals("Maadi, Egypt", en)
        assertEquals("المعادي، محافظة القاهرة، مصر", ar)
    }

    @Test
    fun upcomingIslamicEvents_areSortedChronologicallyWithinLunarYear() {
        val today = LocalDate.of(2026, 11, 27)
        val events = com.sakinah.app.domain.prayer.HijriDateFormatter.upcomingEvents(today)
        assertEquals(10, events.size)
        for (i in 0 until events.lastIndex) {
            assertTrue(events[i].daysRemaining <= events[i + 1].daysRemaining)
        }
        assertTrue(events.all { it.daysRemaining in 0L..356L })
    }

    @Test
    fun athkarCatalog_coversAllGroupsWithValidEntries() {
        val collections = com.sakinah.app.domain.model.AthkarCatalog.collections
        assertEquals(17, collections.size)
        assertTrue(collections.any { it.group == com.sakinah.app.domain.model.AthkarGroup.DAILY })
        assertTrue(collections.any { it.group == com.sakinah.app.domain.model.AthkarGroup.PLACES })
        assertTrue(collections.any { it.group == com.sakinah.app.domain.model.AthkarGroup.OCCASIONS })
        assertTrue(collections.any { it.group == com.sakinah.app.domain.model.AthkarGroup.REMEMBRANCE })
        assertTrue(collections.all { col ->
            col.items.isNotEmpty() && col.items.all { it.textAr.isNotBlank() && it.sourceEn.isNotBlank() && it.repeatCount >= 1 }
        })
    }
}
