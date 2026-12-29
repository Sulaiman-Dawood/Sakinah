package com.sakinah.app.data.notification

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.sakinah.app.MainActivity
import com.sakinah.app.R
import com.sakinah.app.data.audio.AthanAudioPreviewPlayer
import com.sakinah.app.data.preferences.QuranPreferencesRepository
import com.sakinah.app.data.preferences.SettingsRepository
import com.sakinah.app.domain.model.AppLanguage
import com.sakinah.app.domain.model.Muezzin
import com.sakinah.app.domain.model.NotificationTone
import com.sakinah.app.domain.model.PrayerAlertSound
import com.sakinah.app.domain.model.PrayerName
import com.sakinah.app.domain.model.PrayerSchedule
import com.sakinah.app.domain.model.UserSettings
import com.sakinah.app.domain.prayer.PrayerTimeCalculator
import com.sakinah.app.ui.theme.AlarmLocalization
import com.sakinah.app.ui.theme.SakinahLocalization
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.time.temporal.TemporalAdjusters
import java.util.Random

object PrayerNotificationScheduler {

    const val CHANNEL_AUDIBLE = "sakinah_prayer_times"
    const val CHANNEL_SILENT = "sakinah_prayer_times_silent"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_ALARM_ID = "extra_alarm_id"
    const val EXTRA_SILENT = "extra_silent"
    const val EXTRA_SOUND = "extra_sound"
    const val EXTRA_DND_ACTION = "extra_dnd_action"
    const val DND_ACTION_START = "start"
    const val DND_ACTION_END = "end"

    private const val ID_BASE_PRAYER = 4000
    private const val ID_BASE_PRAYER_BEFORE = 4050
    private const val ID_BASE_DND_START = 4600
    private const val ID_BASE_DND_END = 4650
    private const val ID_QIYAM = 4101
    private const val ID_SHURUQ = 4102
    private const val ID_DHUHA = 4103
    private const val ID_JUMUAH = 4104
    private const val ID_SUHOOR = 4105
    private const val ID_IFTAR = 4106
    private const val ID_ARAFAH = 4107
    private const val ID_FAJR_SUNRISE_SCHEDULE = 4201
    internal const val ID_KHATMAH_DAILY = 4202
    internal const val ID_KHATMAH_FOLLOWUP = 4203
    private const val ID_KAHF = 4204
    private const val ID_MULK = 4205
    private const val ID_BAQARAH = 4206
    private const val ID_MORNING_ATHKAR = 4207
    private const val ID_EVENING_ATHKAR = 4208
    private const val ID_SLEEP_ATHKAR = 4209
    internal const val ID_SALAWAT = 4210
    private const val ID_WITR = 4211
    private const val ID_FRIDAY_LAST_HOUR = 4212
    private const val ID_MON_THU_FASTING = 4213
    private const val ID_WHITE_DAYS_FASTING = 4214
    internal const val ID_BASE_SHORT_ATHKAR = 4300
    internal const val MAX_SHORT_ATHKAR_SLOTS = 10

    internal const val NOTIF_ID_PREVIEW = 5099
    internal const val NOTIF_ID_PRAYER = 5100
    internal const val NOTIF_ID_REMINDER = 5200
    internal const val TIMEOUT_SHORT_REMINDER_MS = 3L * 60L * 1000L
    internal const val TIMEOUT_DEFAULT_MS = 30L * 60L * 1000L
    internal const val TIMEOUT_PREVIEW_MS = 15_000L

    private const val RANDOM_WINDOW_START_MINUTES = 8 * 60 // 8:00 AM
    private const val RANDOM_WINDOW_SPAN_MINUTES = 14 * 60 // 8:00 AM to 10:00 PM

    private val salawatMessagesAr = listOf(
        "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ ﷺ.",
        "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ وَعَلَى آلِ مُحَمَّدٍ كَمَا صَلَّيْتَ عَلَى إِبْرَاهِيمَ وَعَلَى آلِ إِبْرَاهِيمَ إِنَّكَ حَمِيدٌ مَجِيدٌ.",
        "مَنْ صَلَّى عَلَيَّ صَلَاةً صَلَّى اللَّهُ عَلَيْهِ بِهَا عَشْراً ﷺ."
    )

    private val salawatMessagesEn = listOf(
        "Allahumma salli wa sallim 'ala Nabiyyina Muhammad ﷺ.",
        "Send blessings upon Prophet Muhammad ﷺ — whoever sends one blessing, Allah sends ten upon them.",
        "Allahumma salli 'ala Muhammad wa 'ala ali Muhammad ﷺ."
    )

    private val shortAthkarMessagesAr = listOf(
        "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ.",
        "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ.",
        "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ الْعَلِيِّ الْعَظِيمِ.",
        "لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ.",
        "سُبْحَانَ اللَّهِ، وَالْحَمْدُ لِلَّهِ، وَلَا إِلَهَ إِلَّا اللَّهُ، وَاللَّهُ أَكْبَرُ.",
        "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ.",
        "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ.",
        "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ، أَصْلِحْ لِي شَأْنِي كُلَّهُ.",
        "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْهُدَى وَالتُّقَى وَالْعَفَافَ وَالْغِنَى.",
        "رَبِّ اغْفِرْ لِي وَتُبْ عَلَيَّ إِنَّكَ أَنْتَ التَّوَّابُ الرَّحِيمُ."
    )

    private val shortAthkarMessagesEn = listOf(
        "SubhanAllahi wa bihamdihi, SubhanAllahil-Azim.",
        "Astaghfirullaha al-Azim wa atubu ilayh — I seek forgiveness from Allah and repent to Him.",
        "La hawla wa la quwwata illa billah — There is no power nor strength except through Allah.",
        "La ilaha illa Anta, Subhanaka inni kuntu minaz-zalimin.",
        "SubhanAllah, Alhamdulillah, La ilaha illallah, Allahu Akbar.",
        "Rabbana atina fid-dunya hasanatan wa fil-akhirati hasanatan wa qina 'adhaban-nar.",
        "O Allah, help me to remember You, thank You, and worship You well.",
        "Ya Hayyu Ya Qayyum, in Your mercy I seek relief — set right all of my affairs.",
        "O Allah, I ask You for guidance, piety, chastity, and self-sufficiency.",
        "My Lord, forgive me and accept my repentance; You are the Ever-Relenting, Most Merciful."
    )

    fun ensureChannelForPrayerSound(
        context: Context,
        sound: com.sakinah.app.domain.model.PrayerAlertSound
    ): String {
        if (sound == com.sakinah.app.domain.model.PrayerAlertSound.SILENT) return CHANNEL_SILENT
        val resId = AthanAudioPreviewPlayer.rawResIdForPrayerSound(sound)
            ?: return CHANNEL_AUDIBLE
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return CHANNEL_AUDIBLE
        val channelId = "sakinah_prayer_${sound.name.lowercase()}"
        val soundUri = Uri.parse("android.resource://${context.packageName}/$resId")
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        val channel = NotificationChannel(
            channelId,
            sound.labelEn,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Takbiratayn prayer notification alerts"
            setSound(soundUri, attrs)
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
        return channelId
    }

    fun ensureSoundChannelFor(
        context: Context,
        tone: NotificationTone,
        muezzin: Muezzin
    ): String {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return CHANNEL_AUDIBLE
        val resId = AthanAudioPreviewPlayer.rawResIdFor(tone, muezzin)
        val channelId = "sakinah_alert_${tone.name.lowercase()}_${muezzin.name.lowercase()}"
        val soundUri = Uri.parse("android.resource://${context.packageName}/$resId")
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val channel = NotificationChannel(
            channelId,
            "Prayer Alerts (${tone.displayName})",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Takbiratayn & Sakinah notification alerts"
            setSound(soundUri, attrs)
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
        return channelId
    }

    fun ensureNotificationChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val defaultSoundUri = Uri.parse("android.resource://${context.packageName}/${R.raw.sakinah_notification}")
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val audible = NotificationChannel(
            CHANNEL_AUDIBLE,
            "Prayer Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Prayer and Sunnah alerts from Sakinah"
            setSound(defaultSoundUri, attrs)
            enableVibration(true)
        }
        val silent = NotificationChannel(
            CHANNEL_SILENT,
            "Silent Prayer Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Vibrate-only gentle prayer alerts from Sakinah"
            setSound(null, null)
            enableVibration(true)
        }
        manager.createNotificationChannel(audible)
        manager.createNotificationChannel(silent)
    }

    fun scheduleForSettings(context: Context, settings: UserSettings) {
        ensureNotificationChannels(context)
        ensureSoundChannelFor(context, settings.notificationTone, settings.selectedMuezzin)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        // Cancel all previously scheduled slots cleanly
        PrayerName.entries.forEach { prayer ->
            alarmManager.cancel(createPendingIntent(context, ID_BASE_PRAYER + prayer.ordinal, "", "", false))
            alarmManager.cancel(createPendingIntent(context, ID_BASE_PRAYER_BEFORE + prayer.ordinal, "", "", false))
            alarmManager.cancel(createDndPendingIntent(context, ID_BASE_DND_START + prayer.ordinal, DND_ACTION_START))
            alarmManager.cancel(createDndPendingIntent(context, ID_BASE_DND_END + prayer.ordinal, DND_ACTION_END))
        }
        listOf(
            ID_QIYAM,
            ID_SHURUQ,
            ID_DHUHA,
            ID_JUMUAH,
            ID_SUHOOR,
            ID_IFTAR,
            ID_ARAFAH,
            ID_FAJR_SUNRISE_SCHEDULE,
            ID_KHATMAH_DAILY,
            ID_KHATMAH_FOLLOWUP,
            ID_KAHF,
            ID_MULK,
            ID_BAQARAH,
            ID_MORNING_ATHKAR,
            ID_EVENING_ATHKAR,
            ID_SLEEP_ATHKAR,
            ID_SALAWAT,
            ID_WITR,
            ID_FRIDAY_LAST_HOUR,
            ID_MON_THU_FASTING,
            ID_WHITE_DAYS_FASTING
        ).forEach { id ->
            alarmManager.cancel(createPendingIntent(context, id, "", "", false))
        }
        for (slot in 0 until MAX_SHORT_ATHKAR_SLOTS) {
            alarmManager.cancel(createPendingIntent(context, ID_BASE_SHORT_ATHKAR + slot, "", "", false))
        }

        val now = ZonedDateTime.now(settings.selectedLocation.zone)
        val today = PrayerTimeCalculator.calculateSchedule(
            date = now.toLocalDate(),
            location = settings.selectedLocation,
            method = settings.calculationMethod,
            asrMethod = settings.asrMethod,
            highLatitudeRule = settings.highLatitudeRule,
            minuteOffsets = settings.minuteOffsets,
            daylightSavingEnabled = settings.daylightSavingEnabled
        )
        val tomorrow = PrayerTimeCalculator.calculateSchedule(
            date = now.toLocalDate().plusDays(1),
            location = settings.selectedLocation,
            method = settings.calculationMethod,
            asrMethod = settings.asrMethod,
            highLatitudeRule = settings.highLatitudeRule,
            minuteOffsets = settings.minuteOffsets,
            daylightSavingEnabled = settings.daylightSavingEnabled
        )

        // Schedule Silent During Prayer (Do Not Disturb) independently of notification banner toggle
        scheduleSilentDuringPrayer(context, alarmManager, settings, now, today, tomorrow)

        if (!settings.notificationsEnabled) return

        val silent = false

        val lang = settings.language
        val isAr = lang == AppLanguage.ARABIC
        val arNums = settings.useArabicNumerals
        val strings = AlarmLocalization.strings(lang)
        val locName = SakinahLocalization.localizeCityName(settings.selectedLocation.name, lang)
        fun fmt(t: ZonedDateTime): String = SakinahLocalization.formatTime(t, settings.use24HourFormat, lang, arNums)
        fun dig(s: String): String = SakinahLocalization.digits(s, lang, arNums)
        val alarms = settings.alarmPreferences

        // 1. All 6 prayer time reminders (Fajr, Sunrise, Dhuhr/Friday Prayer, Asr, Maghrib, Isha)
        PrayerName.entries.forEach { prayer ->
            val cfg = alarms.configFor(prayer)
            val prayerSound = if (prayer.isObligatory) {
                cfg.sound
            } else if (cfg.sound == PrayerAlertSound.SILENT) {
                PrayerAlertSound.SILENT
            } else {
                PrayerAlertSound.SYSTEM_DEFAULT
            }
            val isPrayerSilent = prayerSound == PrayerAlertSound.SILENT

            if (cfg.atTimeEnabled) {
                val targetTime = nextFuture(now, today.timeOf(prayer), tomorrow.timeOf(prayer))
                val isTargetFriday = targetTime.dayOfWeek == DayOfWeek.FRIDAY
                val prayerTitle = prayer.localizedName(lang, isTargetFriday)
                val body = if (prayer == PrayerName.SUNRISE) {
                    if (isAr) "وقت الشروق في $locName (${fmt(targetTime)})"
                    else "Sunrise in $locName (${fmt(targetTime)})"
                } else if (isAr) {
                    "حان الآن موعد أذان $prayerTitle في $locName (${fmt(targetTime)})"
                } else {
                    "It is time for $prayerTitle in $locName (${fmt(targetTime)})"
                }
                ensureChannelForPrayerSound(context, prayerSound)
                scheduleAlarm(
                    alarmManager,
                    targetTime.toInstant().toEpochMilli(),
                    createPendingIntent(
                        context = context,
                        alarmId = ID_BASE_PRAYER + prayer.ordinal,
                        title = prayerTitle,
                        body = body,
                        silent = isPrayerSilent,
                        soundName = prayerSound.name
                    )
                )
            }

            val leadMin = if (cfg.beforeEnabled) cfg.beforeMinutes.coerceAtLeast(1) else 0
            if (leadMin > 0) {
                val todayBefore = today.timeOf(prayer).minusMinutes(leadMin.toLong())
                val tomorrowBefore = tomorrow.timeOf(prayer).minusMinutes(leadMin.toLong())
                val targetTrigger = nextFuture(now, todayBefore, tomorrowBefore)
                val actualPrayerTime = targetTrigger.plusMinutes(leadMin.toLong())
                val isActualFriday = actualPrayerTime.dayOfWeek == DayOfWeek.FRIDAY
                val prayerTitle = prayer.localizedName(lang, isActualFriday)
                val body = if (isAr) {
                    dig("متبقي $leadMin دقيقة على $prayerTitle (${fmt(actualPrayerTime)})")
                } else {
                    "$leadMin minutes until $prayerTitle (${fmt(actualPrayerTime)})"
                }
                scheduleAlarm(
                    alarmManager,
                    targetTrigger.toInstant().toEpochMilli(),
                    createPendingIntent(
                        context = context,
                        alarmId = ID_BASE_PRAYER_BEFORE + prayer.ordinal,
                        title = prayerTitle,
                        body = body,
                        silent = false
                    )
                )
            }
        }

        // 1B. Fajr & Sunrise Schedule (daily at 12:00 AM)
        if (alarms.fajrSunriseScheduleEnabled) {
            val trigger = nextDailyTrigger(now, 0, 0)
            val targetSchedule = if (trigger.toLocalDate() == tomorrow.date) tomorrow else PrayerTimeCalculator.calculateSchedule(
                date = trigger.toLocalDate(),
                location = settings.selectedLocation,
                method = settings.calculationMethod,
                asrMethod = settings.asrMethod,
                highLatitudeRule = settings.highLatitudeRule,
                minuteOffsets = settings.minuteOffsets,
                daylightSavingEnabled = settings.daylightSavingEnabled
            )
            val body = if (isAr) {
                "الفجر ${fmt(targetSchedule.fajr)} · الشروق ${fmt(targetSchedule.sunrise)}"
            } else {
                "Fajr ${fmt(targetSchedule.fajr)} · Sunrise ${fmt(targetSchedule.sunrise)}"
            }
            scheduleAlarm(
                alarmManager,
                trigger.toInstant().toEpochMilli(),
                createPendingIntent(context, ID_FAJR_SUNRISE_SCHEDULE, strings.fajrSunriseTitle, body, silent)
            )
        }

        // 2. Quran reminders (Khatmah daily + follow-up, Al-Kahf, Al-Mulk, Al-Baqarah)
        if (alarms.khatmahReminderEnabled) {
            val trigger = nextDailyTrigger(now, alarms.khatmahReminderHour, alarms.khatmahReminderMinute)
            val body = if (isAr) "حان وقت وردك اليومي من القرآن الكريم." else "Time for your daily Quran Khatmah Wird."
            scheduleAlarm(
                alarmManager,
                trigger.toInstant().toEpochMilli(),
                createPendingIntent(context, ID_KHATMAH_DAILY, strings.khatmahTitle, body, silent)
            )
            if (alarms.khatmahFollowUpEnabled) {
                val followUpTrigger = nextDailyTrigger(now, alarms.khatmahFollowUpHour, alarms.khatmahFollowUpMinute)
                val followUpBody = if (isAr) {
                    "تذكير مسائي: لا تنسَ إتمام ورد اليوم قبل النوم."
                } else {
                    "Evening follow-up: complete today's Wird before sleep."
                }
                scheduleAlarm(
                    alarmManager,
                    followUpTrigger.toInstant().toEpochMilli(),
                    createPendingIntent(context, ID_KHATMAH_FOLLOWUP, strings.sheetEveningFollowUpSection, followUpBody, silent)
                )
            }
        }

        if (alarms.kahfEnabled) {
            val trigger = nextFridayTrigger(now, alarms.kahfHour, alarms.kahfMinute)
            val body = if (isAr) "نور ما بين الجمعتين · اقرأ سورة الكهف اليوم." else "A light between two Fridays — recite Surah Al-Kahf."
            scheduleAlarm(
                alarmManager,
                trigger.toInstant().toEpochMilli(),
                createPendingIntent(context, ID_KAHF, strings.kahfTitle, body, silent)
            )
        }

        if (alarms.mulkEnabled) {
            val trigger = nextDailyTrigger(now, alarms.mulkHour, alarms.mulkMinute)
            val body = if (isAr) "لا تنسَ قراءة سورة الملك قبل النوم." else "Recite Surah Al-Mulk before sleep tonight."
            scheduleAlarm(
                alarmManager,
                trigger.toInstant().toEpochMilli(),
                createPendingIntent(context, ID_MULK, strings.mulkTitle, body, silent)
            )
        }

        if (alarms.baqarahEnabled) {
            val trigger = nextDailyTrigger(now, alarms.baqarahHour, alarms.baqarahMinute)
            val body = if (isAr) "تذكير بقراءة سورة البقرة في البيت." else "Daily reminder to recite Surah Al-Baqarah."
            scheduleAlarm(
                alarmManager,
                trigger.toInstant().toEpochMilli(),
                createPendingIntent(context, ID_BAQARAH, strings.baqarahTitle, body, silent)
            )
        }

        // 3. Athkar reminders (Morning, Evening, Sleep, Salawat, Short Athkar & Duas)
        if (alarms.morningAthkarEnabled) {
            val trigger = nextDailyTrigger(now, alarms.morningAthkarHour, alarms.morningAthkarMinute)
            val body = if (isAr) "ابدأ يومك بأذكار الصباح وحصّن نفسك." else "Begin your morning with remembrance of Allah."
            scheduleAlarm(
                alarmManager,
                trigger.toInstant().toEpochMilli(),
                createPendingIntent(context, ID_MORNING_ATHKAR, strings.morningAthkarTitle, body, silent)
            )
        }

        if (alarms.eveningAthkarEnabled) {
            val trigger = nextDailyTrigger(now, alarms.eveningAthkarHour, alarms.eveningAthkarMinute)
            val body = if (isAr) "حان وقت أذكار المساء." else "Time for your Evening Athkar."
            scheduleAlarm(
                alarmManager,
                trigger.toInstant().toEpochMilli(),
                createPendingIntent(context, ID_EVENING_ATHKAR, strings.eveningAthkarTitle, body, silent)
            )
        }

        if (alarms.sleepAthkarEnabled) {
            val trigger = nextDailyTrigger(now, alarms.sleepAthkarHour, alarms.sleepAthkarMinute)
            val body = if (isAr) "اختم ليلتك بأذكار النوم." else "End your night with Sleep Athkar."
            scheduleAlarm(
                alarmManager,
                trigger.toInstant().toEpochMilli(),
                createPendingIntent(context, ID_SLEEP_ATHKAR, strings.sleepAthkarTitle, body, silent)
            )
        }

        if (alarms.salawatEnabled) {
            val trigger = nextSalawatTrigger(now)
            val msgs = if (isAr) salawatMessagesAr else salawatMessagesEn
            val idx = ((trigger.toLocalDate().toEpochDay() % msgs.size) + msgs.size).toInt() % msgs.size
            scheduleAlarm(
                alarmManager,
                trigger.toInstant().toEpochMilli(),
                createPendingIntent(context, ID_SALAWAT, strings.salawatTitle, msgs[idx], silent)
            )
        }

        if (alarms.shortAthkarEnabled) {
            val count = alarms.shortAthkarDailyCount.coerceIn(1, MAX_SHORT_ATHKAR_SLOTS)
            val triggers = nextShortAthkarTriggers(now, count)
            val msgs = if (isAr) shortAthkarMessagesAr else shortAthkarMessagesEn
            triggers.forEachIndexed { slot, trigger ->
                val rawIdx = (trigger.toLocalDate().toEpochDay() * 7L + slot).toInt()
                val idx = ((rawIdx % msgs.size) + msgs.size) % msgs.size
                scheduleAlarm(
                    alarmManager,
                    trigger.toInstant().toEpochMilli(),
                    createPendingIntent(context, ID_BASE_SHORT_ATHKAR + slot, strings.shortAthkarTitle, msgs[idx], silent)
                )
            }
        }

        // 4. Worship reminders (Qiyam, Shuruq legacy fallback, Duha, Witr, Last Hour of Friday, Jumu'ah)
        if (alarms.qiyamEnabled) {
            val trigger = nextFuture(now, today.lastThirdOfNight, tomorrow.lastThirdOfNight)
            scheduleAlarm(
                alarmManager,
                trigger.toInstant().toEpochMilli(),
                createPendingIntent(
                    context,
                    ID_QIYAM,
                    if (isAr) "قيام الليل" else "Qiyam",
                    if (isAr) "بدأ الثلث الأخير من الليل (${fmt(trigger)})" else "The last third of the night has begun (${fmt(trigger)})",
                    silent
                )
            )
        }

        if (alarms.shuruqEnabled && !alarms.configFor(PrayerName.SUNRISE).atTimeEnabled) {
            val trigger = nextFuture(now, today.sunrise, tomorrow.sunrise)
            scheduleAlarm(
                alarmManager,
                trigger.toInstant().toEpochMilli(),
                createPendingIntent(
                    context,
                    ID_SHURUQ,
                    if (isAr) "الشروق" else "Shuruq",
                    if (isAr) "وقت الشروق في $locName (${fmt(trigger)})" else "Sunrise in $locName (${fmt(trigger)})",
                    silent
                )
            )
        }

        if (alarms.dhuhaEnabled) {
            val trigger = nextDailyTrigger(now, alarms.dhuhaHour, alarms.dhuhaMinute)
            scheduleAlarm(
                alarmManager,
                trigger.toInstant().toEpochMilli(),
                createPendingIntent(
                    context,
                    ID_DHUHA,
                    strings.duhaTitle,
                    if (isAr) "تذكير بصلاة الضحى · صدقة عن كل مفصل." else "Reminder to pray Duha.",
                    silent
                )
            )
        }

        if (alarms.witrEnabled) {
            val trigger = nextDailyTrigger(now, alarms.witrHour, alarms.witrMinute)
            scheduleAlarm(
                alarmManager,
                trigger.toInstant().toEpochMilli(),
                createPendingIntent(
                    context,
                    ID_WITR,
                    strings.witrTitle,
                    if (isAr) "اجعل آخر صلاتك بالليل وتراً." else "Make Witr the final prayer of your night.",
                    silent
                )
            )
        }

        if (alarms.fridayLastHourEnabled) {
            val fridayDate = if (now.dayOfWeek == DayOfWeek.FRIDAY && today.maghrib.minusHours(1).isAfter(now.plusSeconds(5))) {
                now.toLocalDate()
            } else {
                now.toLocalDate().with(TemporalAdjusters.next(DayOfWeek.FRIDAY))
            }
            val fridaySchedule = PrayerTimeCalculator.calculateSchedule(
                date = fridayDate,
                location = settings.selectedLocation,
                method = settings.calculationMethod,
                asrMethod = settings.asrMethod,
                highLatitudeRule = settings.highLatitudeRule,
                minuteOffsets = settings.minuteOffsets,
                daylightSavingEnabled = settings.daylightSavingEnabled
            )
            val trigger = fridaySchedule.maghrib.minusHours(1)
            scheduleAlarm(
                alarmManager,
                trigger.toInstant().toEpochMilli(),
                createPendingIntent(
                    context,
                    ID_FRIDAY_LAST_HOUR,
                    strings.fridayLastHourTitle,
                    if (isAr) "ساعة الاستجابة قبل مغرب يوم الجمعة · أكثر من الدعاء." else "The blessed final hour before Friday Maghrib — make dua.",
                    silent
                )
            )
        }

        // Jumu'ah (Friday) reminder — 1 hour before Friday Prayer
        if (alarms.jumuahEnabled) {
            val fridayDate = if (now.dayOfWeek == DayOfWeek.FRIDAY && today.dhuhr.minusHours(1).isAfter(now.plusSeconds(5))) {
                now.toLocalDate()
            } else {
                now.toLocalDate().with(TemporalAdjusters.next(DayOfWeek.FRIDAY))
            }
            val fridaySchedule = PrayerTimeCalculator.calculateSchedule(
                date = fridayDate,
                location = settings.selectedLocation,
                method = settings.calculationMethod,
                asrMethod = settings.asrMethod,
                highLatitudeRule = settings.highLatitudeRule,
                minuteOffsets = settings.minuteOffsets,
                daylightSavingEnabled = settings.daylightSavingEnabled
            )
            val trigger = fridaySchedule.dhuhr.minusHours(1)
            scheduleAlarm(
                alarmManager,
                trigger.toInstant().toEpochMilli(),
                createPendingIntent(
                    context,
                    ID_JUMUAH,
                    if (isAr) "صلاة الجمعة" else "Friday Prayer",
                    if (isAr) "متبقي ساعة على صلاة الجمعة (${fmt(fridaySchedule.dhuhr)})" else "One hour until Friday Prayer (${fmt(fridaySchedule.dhuhr)})",
                    silent
                )
            )
        }

        // 5. Fasting reminders (Suhoor, Iftar, Arafah, Monday & Thursday, White Days)
        val hijrah = runCatching {
            HijrahDate.from(now.toLocalDate().plusDays(settings.hijriDayOffset.toLong()))
        }.getOrNull()
        val hijriMonth = hijrah?.get(ChronoField.MONTH_OF_YEAR) ?: 0
        val hijriDay = hijrah?.get(ChronoField.DAY_OF_MONTH) ?: 0

        if (alarms.suhoorEnabled) {
            val lead = alarms.suhoorLeadMinutes.coerceIn(15, 120).toLong()
            val trigger = nextFuture(now, today.fajr.minusMinutes(lead), tomorrow.fajr.minusMinutes(lead))
            scheduleAlarm(
                alarmManager,
                trigger.toInstant().toEpochMilli(),
                createPendingIntent(
                    context,
                    ID_SUHOOR,
                    strings.suhoorTitle,
                    if (isAr) dig("متبقي $lead دقيقة على الفجر (${fmt(trigger.plusMinutes(lead))})") else "$lead minutes until Fajr (${fmt(trigger.plusMinutes(lead))})",
                    silent
                )
            )
        }

        if (alarms.monThuFastingEnabled) {
            val trigger = nextMonThuFastingTrigger(now)
            val body = if (isAr) {
                "تذكير بصيام سنة الغد (الاثنين / الخميس)."
            } else {
                "Reminder to fast tomorrow (Monday / Thursday Sunnah)."
            }
            scheduleAlarm(
                alarmManager,
                trigger.toInstant().toEpochMilli(),
                createPendingIntent(context, ID_MON_THU_FASTING, strings.monThuTitle, body, silent)
            )
        }

        if (alarms.whiteDaysFastingEnabled) {
            val trigger = nextWhiteDaysTrigger(now, settings.hijriDayOffset)
            if (trigger != null) {
                val body = if (isAr) {
                    dig("تذكير بصيام الأيام البيض (13 و14 و15 من الشهر الهجري).")
                } else {
                    "Reminder for the White Days fasting (13th, 14th, 15th)."
                }
                scheduleAlarm(
                    alarmManager,
                    trigger.toInstant().toEpochMilli(),
                    createPendingIntent(context, ID_WHITE_DAYS_FASTING, strings.whiteDaysTitle, body, silent)
                )
            }
        }

        if (alarms.iftarEnabled) {
            val trigger = nextFuture(now, today.maghrib.minusMinutes(15), tomorrow.maghrib.minusMinutes(15))
            scheduleAlarm(
                alarmManager,
                trigger.toInstant().toEpochMilli(),
                createPendingIntent(
                    context,
                    ID_IFTAR,
                    if (isAr) "تنبيه الإفطار" else "Iftar",
                    if (isAr) dig("متبقي 15 دقيقة على المغرب (${fmt(trigger.plusMinutes(15))})") else "15 minutes until Maghrib (${fmt(trigger.plusMinutes(15))})",
                    silent
                )
            )
        }

        if (alarms.arafahEnabled && hijriMonth == 12 && hijriDay == 9) {
            val trigger = today.maghrib.minusMinutes(15)
            if (trigger.isAfter(now.plusSeconds(5))) {
                scheduleAlarm(
                    alarmManager,
                    trigger.toInstant().toEpochMilli(),
                    createPendingIntent(
                        context,
                        ID_ARAFAH,
                        if (isAr) "يوم عرفة" else "Day of Arafah",
                        if (isAr) dig("متبقي 15 دقيقة على المغرب — أوقات مباركة للدعاء") else "15 minutes until Maghrib — blessed moments for du'a",
                        silent
                    )
                )
            }
        }
    }

    internal fun nextDailyTrigger(now: ZonedDateTime, hour: Int, minute: Int): ZonedDateTime {
        val h = hour.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        val todayTarget = ZonedDateTime.of(now.toLocalDate(), LocalTime.of(h, m), now.zone)
        return if (todayTarget.isAfter(now.plusSeconds(5))) {
            todayTarget
        } else {
            ZonedDateTime.of(now.toLocalDate().plusDays(1), LocalTime.of(h, m), now.zone)
        }
    }

    internal fun nextFridayTrigger(now: ZonedDateTime, hour: Int, minute: Int): ZonedDateTime {
        val h = hour.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        val todayTarget = ZonedDateTime.of(now.toLocalDate(), LocalTime.of(h, m), now.zone)
        return if (now.dayOfWeek == DayOfWeek.FRIDAY && todayTarget.isAfter(now.plusSeconds(5))) {
            todayTarget
        } else {
            val nextFriday = now.toLocalDate().with(TemporalAdjusters.next(DayOfWeek.FRIDAY))
            ZonedDateTime.of(nextFriday, LocalTime.of(h, m), now.zone)
        }
    }

    internal fun nextMonThuFastingTrigger(now: ZonedDateTime): ZonedDateTime {
        val threshold = now.plusSeconds(5)
        for (offset in 0L..7L) {
            val date = now.toLocalDate().plusDays(offset)
            if (date.dayOfWeek == DayOfWeek.SUNDAY || date.dayOfWeek == DayOfWeek.WEDNESDAY) {
                val candidate = ZonedDateTime.of(date, LocalTime.of(18, 0), now.zone)
                if (candidate.isAfter(threshold)) return candidate
            }
        }
        val nextSun = now.toLocalDate().with(TemporalAdjusters.next(DayOfWeek.SUNDAY))
        return ZonedDateTime.of(nextSun, LocalTime.of(18, 0), now.zone)
    }

    internal fun nextWhiteDaysTrigger(now: ZonedDateTime, hijriDayOffset: Int): ZonedDateTime? {
        val threshold = now.plusSeconds(5)
        for (offset in 0L..35L) {
            val date = now.toLocalDate().plusDays(offset)
            val hijrah = runCatching {
                HijrahDate.from(date.plusDays(hijriDayOffset.toLong()))
            }.getOrNull() ?: continue
            if (hijrah.get(ChronoField.DAY_OF_MONTH) == 12) {
                val candidate = ZonedDateTime.of(date, LocalTime.of(18, 0), now.zone)
                if (candidate.isAfter(threshold)) return candidate
            }
        }
        return null
    }

    internal fun salawatTimeForDate(date: LocalDate, zone: ZoneId): ZonedDateTime {
        val rng = Random(date.toEpochDay() * 31L + 7919L)
        val minuteOfDay = RANDOM_WINDOW_START_MINUTES + rng.nextInt(RANDOM_WINDOW_SPAN_MINUTES)
        return ZonedDateTime.of(date, LocalTime.of(minuteOfDay / 60, minuteOfDay % 60), zone)
    }

    internal fun nextSalawatTrigger(now: ZonedDateTime): ZonedDateTime {
        val todayTime = salawatTimeForDate(now.toLocalDate(), now.zone)
        return if (todayTime.isAfter(now.plusSeconds(5))) {
            todayTime
        } else {
            salawatTimeForDate(now.toLocalDate().plusDays(1), now.zone)
        }
    }

    internal fun shortAthkarTimesForDate(date: LocalDate, zone: ZoneId, count: Int): List<ZonedDateTime> {
        val clampedCount = count.coerceIn(1, MAX_SHORT_ATHKAR_SLOTS)
        val segmentMinutes = (RANDOM_WINDOW_SPAN_MINUTES / clampedCount).coerceAtLeast(1)
        return List(clampedCount) { slot ->
            val rng = Random(date.toEpochDay() * 97L + slot * 31L + 104729L)
            val offsetInSegment = rng.nextInt(segmentMinutes)
            val minuteOfDay = (RANDOM_WINDOW_START_MINUTES + slot * segmentMinutes + offsetInSegment)
                .coerceAtMost(RANDOM_WINDOW_START_MINUTES + RANDOM_WINDOW_SPAN_MINUTES - 1)
            ZonedDateTime.of(date, LocalTime.of(minuteOfDay / 60, minuteOfDay % 60), zone)
        }
    }

    internal fun nextShortAthkarTriggers(now: ZonedDateTime, count: Int): List<ZonedDateTime> {
        val todayTimes = shortAthkarTimesForDate(now.toLocalDate(), now.zone, count)
        val tomorrowTimes = shortAthkarTimesForDate(now.toLocalDate().plusDays(1), now.zone, count)
        val threshold = now.plusSeconds(5)
        return todayTimes.mapIndexed { idx, todayTime ->
            if (todayTime.isAfter(threshold)) todayTime else tomorrowTimes[idx]
        }
    }

    private fun nextFuture(now: ZonedDateTime, todayTime: ZonedDateTime, tomorrowTime: ZonedDateTime): ZonedDateTime =
        if (todayTime.isAfter(now.plusSeconds(5))) todayTime else tomorrowTime

    private fun scheduleAlarm(alarmManager: AlarmManager, triggerMillis: Long, pending: PendingIntent) {
        val canUseExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        runCatching {
            if (canUseExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
            }
        }
    }

    private fun createPendingIntent(
        context: Context,
        alarmId: Int,
        title: String,
        body: String,
        silent: Boolean,
        soundName: String? = null
    ): PendingIntent {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_SILENT, silent)
            if (soundName != null) putExtra(EXTRA_SOUND, soundName)
        }
        return PendingIntent.getBroadcast(
            context,
            alarmId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun scheduleSilentDuringPrayer(
        context: Context,
        alarmManager: AlarmManager,
        settings: UserSettings,
        now: ZonedDateTime,
        today: PrayerSchedule,
        tomorrow: PrayerSchedule
    ) {
        val prefs = settings.alarmPreferences
        if (!prefs.silentDuringPrayerEnabled) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (!manager.isNotificationPolicyAccessGranted) return
        val durationMins = prefs.silentDurationMinutes.coerceIn(5, 60).toLong()

        val obligatory = listOf(
            PrayerName.FAJR,
            PrayerName.DHUHR,
            PrayerName.ASR,
            PrayerName.MAGHRIB,
            PrayerName.ISHA
        )
        obligatory.forEach { prayer ->
            if (!prefs.silentPrayers.contains(prayer)) return@forEach
            // Delay DND briefly after Adhan when prayer alerts are enabled so the Adhan notification & sound play first.
            val dndDelaySecs = if (settings.notificationsEnabled && prefs.configFor(prayer).atTimeEnabled) 20L else 0L
            val todayStart = today.timeOf(prayer).plusSeconds(dndDelaySecs)
            val todayEnd = todayStart.plusMinutes(durationMins)
            val (startTime, endTime) = if (todayEnd.isAfter(now)) {
                todayStart to todayEnd
            } else {
                val tomStart = tomorrow.timeOf(prayer).plusSeconds(dndDelaySecs)
                tomStart to tomStart.plusMinutes(durationMins)
            }
            if (startTime.isAfter(now)) {
                scheduleExactDnd(
                    alarmManager = alarmManager,
                    pending = createDndPendingIntent(context, ID_BASE_DND_START + prayer.ordinal, DND_ACTION_START),
                    triggerMillis = startTime.toInstant().toEpochMilli()
                )
            }
            if (endTime.isAfter(now)) {
                scheduleExactDnd(
                    alarmManager = alarmManager,
                    pending = createDndPendingIntent(context, ID_BASE_DND_END + prayer.ordinal, DND_ACTION_END),
                    triggerMillis = endTime.toInstant().toEpochMilli()
                )
            }
        }
    }

    private fun scheduleExactDnd(
        alarmManager: AlarmManager,
        pending: PendingIntent,
        triggerMillis: Long
    ) {
        if (triggerMillis <= System.currentTimeMillis()) return
        val canUseExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        runCatching {
            if (canUseExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
            }
        }
    }

    /**
     * Maps any scheduled alarm ID to a shared notification slot so alerts never stack above each other:
     * - Prayer alerts (4000..4099) share NOTIF_ID_PRAYER (newer prayers replace older unremoved ones).
     * - All other reminders (Salawat, Short Athkar, Athkar, Quran, Worship, Fasting) share NOTIF_ID_REMINDER
     *   so an unremoved reminder is cleanly replaced by the next one instead of stacking.
     */
    internal fun notificationIdForAlarm(alarmId: Int): Int =
        if (alarmId in 4000..4099) NOTIF_ID_PRAYER else NOTIF_ID_REMINDER

    /**
     * Auto-dismiss duration for scheduled notifications:
     * - Salawat on the Prophet ﷺ and Short Athkar disappear quickly (3 minutes).
     * - Other prayer and reminder notifications auto-dismiss after 30 minutes.
     */
    internal fun timeoutMillisForAlarm(alarmId: Int): Long {
        val isShortAutoDismiss = alarmId == ID_SALAWAT ||
            alarmId in ID_BASE_SHORT_ATHKAR until (ID_BASE_SHORT_ATHKAR + MAX_SHORT_ATHKAR_SLOTS)
        return if (isShortAutoDismiss) TIMEOUT_SHORT_REMINDER_MS else TIMEOUT_DEFAULT_MS
    }

    /**
     * Posts a real Android system notification for the "Preview Notification" test buttons in settings.
     * Returns false if Android 13+ POST_NOTIFICATIONS permission has not been granted yet.
     */
    fun postPreviewNotification(
        context: Context,
        title: String,
        body: String,
        sound: PrayerAlertSound = PrayerAlertSound.SYSTEM_DEFAULT
    ): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false

        ensureNotificationChannels(context)
        val isSilent = sound == PrayerAlertSound.SILENT
        val channelId = when (sound) {
            PrayerAlertSound.SILENT -> CHANNEL_SILENT
            PrayerAlertSound.SYSTEM_DEFAULT -> CHANNEL_AUDIBLE
            else -> ensureChannelForPrayerSound(context, sound)
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            NOTIF_ID_PREVIEW,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(if (isSilent) NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setTimeoutAfter(TIMEOUT_PREVIEW_MS)
            .setContentIntent(contentIntent)
            .build()

        return runCatching {
            manager.notify(NOTIF_ID_PREVIEW, notification)
            true
        }.getOrDefault(false)
    }

    private fun createDndPendingIntent(
        context: Context,
        alarmId: Int,
        dndAction: String
    ): PendingIntent {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_DND_ACTION, dndAction)
        }
        return PendingIntent.getBroadcast(
            context,
            alarmId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val dndAction = intent.getStringExtra(PrayerNotificationScheduler.EXTRA_DND_ACTION)
        if (dndAction != null) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                runCatching {
                    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    if (manager != null && manager.isNotificationPolicyAccessGranted) {
                        val dndPrefs = context.applicationContext.getSharedPreferences("sakinah_dnd_state", Context.MODE_PRIVATE)
                        if (dndAction == PrayerNotificationScheduler.DND_ACTION_START) {
                            if (!dndPrefs.getBoolean("managed", false)) {
                                dndPrefs.edit()
                                    .putInt("prev_filter", manager.currentInterruptionFilter)
                                    .putBoolean("managed", true)
                                    .apply()
                            }
                            manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                        } else if (dndAction == PrayerNotificationScheduler.DND_ACTION_END) {
                            if (dndPrefs.getBoolean("managed", false)) {
                                val prev = dndPrefs.getInt("prev_filter", NotificationManager.INTERRUPTION_FILTER_ALL)
                                dndPrefs.edit().putBoolean("managed", false).apply()
                                manager.setInterruptionFilter(prev)
                            }
                            val settings = SettingsRepository(context).settingsFlow.first()
                            PrayerNotificationScheduler.scheduleForSettings(context, settings)
                        }
                    }
                }
                pendingResult.finish()
            }
            return
        }

        val alarmId = intent.getIntExtra(PrayerNotificationScheduler.EXTRA_ALARM_ID, 4000)
        val title = intent.getStringExtra(PrayerNotificationScheduler.EXTRA_TITLE) ?: return
        val body = intent.getStringExtra(PrayerNotificationScheduler.EXTRA_BODY).orEmpty()
        val silent = intent.getBooleanExtra(PrayerNotificationScheduler.EXTRA_SILENT, false)
        val soundName = intent.getStringExtra(PrayerNotificationScheduler.EXTRA_SOUND)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                PrayerNotificationScheduler.ensureNotificationChannels(context)
                val settings = SettingsRepository(context).settingsFlow.first()

                // Pause Khatmah reminders automatically once today's Wird is already completed
                val skipBecauseKhatmahDone = (alarmId == PrayerNotificationScheduler.ID_KHATMAH_DAILY ||
                    alarmId == PrayerNotificationScheduler.ID_KHATMAH_FOLLOWUP) && runCatching {
                    val progress = QuranPreferencesRepository(context).progressFlow.first()
                    progress.khatmahActive && progress.isTodayWirdGoalReached
                }.getOrDefault(false)

                if (!skipBecauseKhatmahDone) {
                    val openAppIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                    val contentIntent = PendingIntent.getActivity(
                        context,
                        0,
                        openAppIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    val parsedSound = soundName?.let {
                        runCatching { PrayerAlertSound.valueOf(it) }.getOrNull()
                    }
                    val channelId = when {
                        silent -> PrayerNotificationScheduler.CHANNEL_SILENT
                        parsedSound != null -> PrayerNotificationScheduler.ensureChannelForPrayerSound(context, parsedSound)
                        else -> PrayerNotificationScheduler.CHANNEL_AUDIBLE
                    }

                    val notification = NotificationCompat.Builder(context, channelId)
                        .setSmallIcon(R.drawable.ic_launcher_foreground)
                        .setContentTitle(title)
                        .setContentText(body)
                        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                        .setPriority(if (silent) NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_HIGH)
                        .setAutoCancel(true)
                        .setTimeoutAfter(PrayerNotificationScheduler.timeoutMillisForAlarm(alarmId))
                        .setContentIntent(contentIntent)
                        .build()

                    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    if (manager != null) {
                        val notificationId = PrayerNotificationScheduler.notificationIdForAlarm(alarmId)
                        runCatching { manager.notify(notificationId, notification) }
                    }
                }

                PrayerNotificationScheduler.scheduleForSettings(context, settings)
                com.sakinah.app.widget.SakinahWidgetUpdater.updateAllWidgetsAsync(context)
                if (settings.persistentNotificationEnabled) {
                    PersistentPrayerService.sync(context, true)
                }
            }
            pendingResult.finish()
        }
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val settings = SettingsRepository(context).settingsFlow.first()
                PrayerNotificationScheduler.scheduleForSettings(context, settings)
                com.sakinah.app.widget.SakinahWidgetUpdater.updateAllWidgetsAsync(context)
                PersistentPrayerService.sync(context, settings.persistentNotificationEnabled)
            }
            pendingResult.finish()
        }
    }
}
