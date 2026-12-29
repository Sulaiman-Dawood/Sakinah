package com.sakinah.app

import com.sakinah.app.data.notification.PrayerNotificationScheduler
import com.sakinah.app.domain.model.AlarmPreferences
import com.sakinah.app.domain.model.AppLanguage
import com.sakinah.app.domain.model.CalculationMethod
import com.sakinah.app.domain.model.IqamahDurations
import com.sakinah.app.domain.model.PrayerName
import com.sakinah.app.domain.prayer.DefaultCities
import com.sakinah.app.domain.prayer.PrayerTimeCalculator
import com.sakinah.app.widget.SakinahWidgetUpdater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

class NotificationAndFridayTest {

    @Test
    fun dhuhrDisplaysAsFridayPrayerOnFridaysOnly() {
        val friday = LocalDate.of(2026, 12, 25) // Friday
        val thursday = LocalDate.of(2026, 12, 24) // Thursday
        assertEquals(DayOfWeek.FRIDAY, friday.dayOfWeek)
        assertEquals(DayOfWeek.THURSDAY, thursday.dayOfWeek)

        assertEquals("Friday Prayer", PrayerName.DHUHR.localizedName(AppLanguage.ENGLISH, friday))
        assertEquals("الجمعة", PrayerName.DHUHR.localizedName(AppLanguage.ARABIC, friday))
        assertEquals("Friday", PrayerName.DHUHR.localizedCompactName(AppLanguage.ENGLISH, isFriday = true))
        assertEquals("الجمعة", PrayerName.DHUHR.localizedCompactName(AppLanguage.ARABIC, isFriday = true))

        assertEquals("Dhuhr", PrayerName.DHUHR.localizedName(AppLanguage.ENGLISH, thursday))
        assertEquals("الظهر", PrayerName.DHUHR.localizedName(AppLanguage.ARABIC, thursday))

        // Other prayers are unchanged on Friday
        assertEquals("Asr", PrayerName.ASR.localizedName(AppLanguage.ENGLISH, friday))
        assertEquals("العصر", PrayerName.ASR.localizedName(AppLanguage.ARABIC, friday))
    }

    @Test
    fun iqamahTimer_isDisabledForFridayPrayerOnly() {
        val friday = LocalDate.of(2026, 12, 25)
        val thursday = LocalDate.of(2026, 12, 24)
        val durations = IqamahDurations(fajr = 20, dhuhr = 15, asr = 15, maghrib = 10, isha = 15)

        val fridaySchedule = PrayerTimeCalculator.calculateSchedule(
            date = friday,
            location = DefaultCities.mecca,
            method = CalculationMethod.UMM_AL_QURA
        )
        val thursdaySchedule = PrayerTimeCalculator.calculateSchedule(
            date = thursday,
            location = DefaultCities.mecca,
            method = CalculationMethod.UMM_AL_QURA
        )

        // 5 minutes after Friday Dhuhr/Jumuah Adhan -> NO Iqamah timer
        val fridayAfterDhuhr = fridaySchedule.dhuhr.plusMinutes(5)
        assertNull(
            SakinahWidgetUpdater.resolveActiveIqamah(fridayAfterDhuhr, fridaySchedule, durations, enabled = true)
        )

        // 5 minutes after Friday Asr Adhan -> Iqamah timer STILL works
        val fridayAfterAsr = fridaySchedule.asr.plusMinutes(5)
        val fridayAsrIqamah = SakinahWidgetUpdater.resolveActiveIqamah(fridayAfterAsr, fridaySchedule, durations, enabled = true)
        assertNotNull(fridayAsrIqamah)
        assertEquals(PrayerName.ASR, fridayAsrIqamah?.prayerName)

        // 5 minutes after Thursday Dhuhr Adhan -> Iqamah timer STILL works
        val thursdayAfterDhuhr = thursdaySchedule.dhuhr.plusMinutes(5)
        val thursdayDhuhrIqamah = SakinahWidgetUpdater.resolveActiveIqamah(thursdayAfterDhuhr, thursdaySchedule, durations, enabled = true)
        assertNotNull(thursdayDhuhrIqamah)
        assertEquals(PrayerName.DHUHR, thursdayDhuhrIqamah?.prayerName)
    }

    @Test
    fun salawatAndShortAthkar_defaultToOff() {
        val defaults = AlarmPreferences()
        assertFalse(defaults.salawatEnabled)
        assertFalse(defaults.shortAthkarEnabled)
    }

    @Test
    fun salawatAndShortAthkar_triggersAreDeterministicAndWithinWindow() {
        val zone = ZoneId.of("Asia/Riyadh")
        val date = LocalDate.of(2026, 12, 21)

        val salawat1 = PrayerNotificationScheduler.salawatTimeForDate(date, zone)
        val salawat2 = PrayerNotificationScheduler.salawatTimeForDate(date, zone)
        assertEquals(salawat1, salawat2)
        assertTrue(salawat1.hour in 8..21)

        val earlyMorning = ZonedDateTime.of(date, LocalTime.of(6, 0), zone)
        val lateNight = ZonedDateTime.of(date, LocalTime.of(23, 0), zone)
        assertEquals(date, PrayerNotificationScheduler.nextSalawatTrigger(earlyMorning).toLocalDate())
        assertEquals(date.plusDays(1), PrayerNotificationScheduler.nextSalawatTrigger(lateNight).toLocalDate())

        val shortTriggers = PrayerNotificationScheduler.shortAthkarTimesForDate(date, zone, count = 5)
        assertEquals(5, shortTriggers.size)
        for (i in shortTriggers.indices) {
            assertTrue(shortTriggers[i].hour in 8..21)
            if (i > 0) {
                assertTrue(shortTriggers[i].isAfter(shortTriggers[i - 1]))
            }
        }
        val nextShortLate = PrayerNotificationScheduler.nextShortAthkarTriggers(lateNight, count = 3)
        assertEquals(3, nextShortLate.size)
        assertTrue(nextShortLate.all { it.toLocalDate() == date.plusDays(1) })
    }

    @Test
    fun dailyFridayAndFastingTriggers_computeExpectedNextTimes() {
        val zone = ZoneId.of("Asia/Riyadh")
        val mondayNoon = ZonedDateTime.of(LocalDate.of(2026, 12, 21), LocalTime.of(12, 0), zone)

        // Daily trigger: future today vs past -> tomorrow
        val eveningToday = PrayerNotificationScheduler.nextDailyTrigger(mondayNoon, 17, 30)
        assertEquals(LocalDate.of(2026, 12, 21), eveningToday.toLocalDate())
        assertEquals(LocalTime.of(17, 30), eveningToday.toLocalTime())

        val morningTomorrow = PrayerNotificationScheduler.nextDailyTrigger(mondayNoon, 7, 0)
        assertEquals(LocalDate.of(2026, 12, 22), morningTomorrow.toLocalDate())
        assertEquals(LocalTime.of(7, 0), morningTomorrow.toLocalTime())

        // Friday trigger from Monday -> Friday Dec 25
        val kahf = PrayerNotificationScheduler.nextFridayTrigger(mondayNoon, 10, 0)
        assertEquals(DayOfWeek.FRIDAY, kahf.dayOfWeek)
        assertEquals(LocalDate.of(2026, 12, 25), kahf.toLocalDate())

        // Mon/Thu fasting from Monday -> Wednesday 18:00
        val monThu = PrayerNotificationScheduler.nextMonThuFastingTrigger(mondayNoon)
        assertEquals(DayOfWeek.WEDNESDAY, monThu.dayOfWeek)
        assertEquals(LocalTime.of(18, 0), monThu.toLocalTime())

        // White days trigger -> 12th of Hijri month at 18:00
        val whiteDays = PrayerNotificationScheduler.nextWhiteDaysTrigger(mondayNoon, hijriDayOffset = 0)
        assertNotNull(whiteDays)
        assertEquals(LocalTime.of(18, 0), whiteDays!!.toLocalTime())
        val hijri = HijrahDate.from(whiteDays.toLocalDate())
        assertEquals(12, hijri.get(ChronoField.DAY_OF_MONTH))
    }

    @Test
    fun tafsirTextFormatter_splitsLongBlocksAndAppliesRichSpans() {
        val longArabic = "المعنى: يخبر الله تعالى عباده المؤمنين أن الصبر مفتاح الفرج في الدنيا والآخرة. " +
            "وقد قال الله تعالى ﴿إِنَّ اللَّهَ مَعَ الصَّابِرِينَ﴾ في موضع عظيم من كتابه الكريم. " +
            "وفي الحديث: \"عجبا لأمر المؤمن إن أمره كله خير\" رواه مسلم عن النبي ﷺ. " +
            "وهذا يدل على فضل الصبر واليقين في كل الأحوال التي يمر بها الإنسان في حياته اليومية."

        val blocks = com.sakinah.app.ui.components.TafsirTextFormatter.splitIntoParagraphs(longArabic, isArabic = true)
        assertTrue("Long tafsir should be split into multiple paragraphs", blocks.size >= 2)

        val rich = com.sakinah.app.ui.components.TafsirTextFormatter.buildRichAnnotatedString(longArabic)
        assertTrue("Rich text should contain multiple styled spans", rich.spanStyles.size >= 4)
    }

    @Test
    fun notifications_doNotStackAndShortRemindersAutoDismissQuickly() {
        // Prayer alerts (at-time and before) share one slot
        assertEquals(PrayerNotificationScheduler.NOTIF_ID_PRAYER, PrayerNotificationScheduler.notificationIdForAlarm(4000))
        assertEquals(PrayerNotificationScheduler.NOTIF_ID_PRAYER, PrayerNotificationScheduler.notificationIdForAlarm(4004))
        assertEquals(PrayerNotificationScheduler.NOTIF_ID_PRAYER, PrayerNotificationScheduler.notificationIdForAlarm(4052))

        // All non-prayer reminders (Salawat, Short Athkar slots, Khatmah, Athkar, etc.) share one slot so they never stack
        val salawatId = PrayerNotificationScheduler.notificationIdForAlarm(PrayerNotificationScheduler.ID_SALAWAT)
        val short0Id = PrayerNotificationScheduler.notificationIdForAlarm(PrayerNotificationScheduler.ID_BASE_SHORT_ATHKAR)
        val short5Id = PrayerNotificationScheduler.notificationIdForAlarm(PrayerNotificationScheduler.ID_BASE_SHORT_ATHKAR + 5)
        val khatmahId = PrayerNotificationScheduler.notificationIdForAlarm(PrayerNotificationScheduler.ID_KHATMAH_DAILY)
        assertEquals(PrayerNotificationScheduler.NOTIF_ID_REMINDER, salawatId)
        assertEquals(PrayerNotificationScheduler.NOTIF_ID_REMINDER, short0Id)
        assertEquals(PrayerNotificationScheduler.NOTIF_ID_REMINDER, short5Id)
        assertEquals(PrayerNotificationScheduler.NOTIF_ID_REMINDER, khatmahId)

        // Salawat and Short Athkar auto-dismiss after a short time (3 minutes)
        assertEquals(
            PrayerNotificationScheduler.TIMEOUT_SHORT_REMINDER_MS,
            PrayerNotificationScheduler.timeoutMillisForAlarm(PrayerNotificationScheduler.ID_SALAWAT)
        )
        for (slot in 0 until PrayerNotificationScheduler.MAX_SHORT_ATHKAR_SLOTS) {
            assertEquals(
                PrayerNotificationScheduler.TIMEOUT_SHORT_REMINDER_MS,
                PrayerNotificationScheduler.timeoutMillisForAlarm(PrayerNotificationScheduler.ID_BASE_SHORT_ATHKAR + slot)
            )
        }
        // Regular prayer and Khatmah alerts use the standard 30-minute timeout
        assertEquals(
            PrayerNotificationScheduler.TIMEOUT_DEFAULT_MS,
            PrayerNotificationScheduler.timeoutMillisForAlarm(4000)
        )
        assertEquals(
            PrayerNotificationScheduler.TIMEOUT_DEFAULT_MS,
            PrayerNotificationScheduler.timeoutMillisForAlarm(PrayerNotificationScheduler.ID_KHATMAH_DAILY)
        )
    }

    @Test
    fun offlineCityDatabase_resolvesNearestAndSearchesInBothLanguages() {
        val nearCairoEn = com.sakinah.app.data.location.OfflineCityDatabase
            .findNearest(30.05, 31.24, AppLanguage.ENGLISH)
        assertNotNull(nearCairoEn)
        assertEquals("Cairo", nearCairoEn?.first)
        assertEquals("Egypt", nearCairoEn?.second)

        val nearCairoAr = com.sakinah.app.data.location.OfflineCityDatabase
            .findNearest(30.05, 31.24, AppLanguage.ARABIC)
        assertNotNull(nearCairoAr)
        assertEquals("القاهرة", nearCairoAr?.first)
        assertEquals("مصر", nearCairoAr?.second)

        // Middle of Pacific Ocean -> null
        assertNull(
            com.sakinah.app.data.location.OfflineCityDatabase.findNearest(0.0, -160.0, AppLanguage.ENGLISH)
        )

        // Offline search in English & Arabic
        val searchEn = com.sakinah.app.data.location.OfflineCityDatabase.search("Riyadh", AppLanguage.ENGLISH)
        assertTrue(searchEn.any { it.name == "Riyadh" && it.zoneId == "Asia/Riyadh" })

        val searchAr = com.sakinah.app.data.location.OfflineCityDatabase.search("الرياض", AppLanguage.ARABIC)
        assertTrue(searchAr.any { it.name == "الرياض" && it.zoneId == "Asia/Riyadh" })
    }
}
