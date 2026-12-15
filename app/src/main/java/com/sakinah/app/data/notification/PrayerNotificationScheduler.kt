package com.sakinah.app.data.notification

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.sakinah.app.MainActivity
import com.sakinah.app.R
import com.sakinah.app.data.audio.AthanAudioPreviewPlayer
import com.sakinah.app.data.preferences.SettingsRepository
import com.sakinah.app.domain.model.Muezzin
import com.sakinah.app.domain.model.NotificationTone
import com.sakinah.app.domain.model.PrayerName
import com.sakinah.app.domain.model.PrayerSchedule
import com.sakinah.app.domain.model.UserSettings
import com.sakinah.app.domain.prayer.PrayerTimeCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.ZonedDateTime
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField
import java.time.temporal.TemporalAdjusters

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
        listOf(ID_QIYAM, ID_SHURUQ, ID_DHUHA, ID_JUMUAH, ID_SUHOOR, ID_IFTAR, ID_ARAFAH).forEach { id ->
            alarmManager.cancel(createPendingIntent(context, id, "", "", false))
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
        val isAr = lang == com.sakinah.app.domain.model.AppLanguage.ARABIC
        val arNums = settings.useArabicNumerals
        val locName = com.sakinah.app.ui.theme.SakinahLocalization.localizeCityName(settings.selectedLocation.name, lang)
        fun fmt(t: ZonedDateTime): String = com.sakinah.app.ui.theme.SakinahLocalization.formatTime(t, settings.use24HourFormat, lang, arNums)
        fun dig(s: String): String = com.sakinah.app.ui.theme.SakinahLocalization.digits(s, lang, arNums)
        val alarms = settings.alarmPreferences

        // 1. Obligatory prayer reminders (per-prayer at-time alert + optional pre-prayer reminder)
        PrayerName.entries.filter { it.isObligatory }.forEach { prayer ->
            val cfg = alarms.configFor(prayer)
            val prayerTitle = prayer.localizedName(lang)
            val prayerSound = cfg.sound
            val isPrayerSilent = prayerSound == com.sakinah.app.domain.model.PrayerAlertSound.SILENT

            if (cfg.atTimeEnabled) {
                val targetTime = nextFuture(now, today.timeOf(prayer), tomorrow.timeOf(prayer))
                val body = if (isAr) {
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

        // 2. Qiyam / Last Third of Night reminder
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

        // 3. Shuruq (Sunrise) reminder
        if (alarms.shuruqEnabled) {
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

        // 4. Dhuha reminder
        if (alarms.dhuhaEnabled) {
            val trigger = nextFuture(now, today.dhuha, tomorrow.dhuha)
            scheduleAlarm(
                alarmManager,
                trigger.toInstant().toEpochMilli(),
                createPendingIntent(
                    context,
                    ID_DHUHA,
                    if (isAr) "صلاة الضحى" else "Dhuha",
                    if (isAr) "تذكير بصلاة الضحى (${fmt(trigger)})" else "Mid-morning Dhuha prayer reminder (${fmt(trigger)})",
                    silent
                )
            )
        }

        // 5. Jumu'ah (Friday) reminder — 1 hour before Friday Dhuhr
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
                    if (isAr) "صلاة الجمعة" else "Jumu'ah",
                    if (isAr) "متبقي ساعة على صلاة الجمعة (${fmt(fridaySchedule.dhuhr)})" else "One hour until Jumu'ah prayer (${fmt(fridaySchedule.dhuhr)})",
                    silent
                )
            )
        }

        // 6. Seasonal Suhoor & Iftar reminders
        val hijrah = runCatching {
            HijrahDate.from(now.toLocalDate().plusDays(settings.hijriDayOffset.toLong()))
        }.getOrNull()
        val hijriMonth = hijrah?.get(ChronoField.MONTH_OF_YEAR) ?: 0
        val hijriDay = hijrah?.get(ChronoField.DAY_OF_MONTH) ?: 0

        if (alarms.suhoorEnabled) {
            val trigger = nextFuture(now, today.fajr.minusMinutes(45), tomorrow.fajr.minusMinutes(45))
            scheduleAlarm(
                alarmManager,
                trigger.toInstant().toEpochMilli(),
                createPendingIntent(
                    context,
                    ID_SUHOOR,
                    if (isAr) "تنبيه السحور" else "Suhoor",
                    if (isAr) dig("متبقي 45 دقيقة على الفجر (${fmt(trigger.plusMinutes(45))})") else "45 minutes until Fajr (${fmt(trigger.plusMinutes(45))})",
                    silent
                )
            )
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
                    runCatching { com.sakinah.app.domain.model.PrayerAlertSound.valueOf(it) }.getOrNull()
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
                    .setPriority(if (silent) NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true)
                    .setTimeoutAfter(30L * 60L * 1000L) // Auto-dismiss after 30 minutes so alerts never stack
                    .setContentIntent(contentIntent)
                    .build()

                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                if (manager != null) {
                    // Use a single shared slot for obligatory prayer alerts so newer prayers replace older ones
                    val isPrayerSlot = alarmId in 4100..4299
                    val notificationId = if (isPrayerSlot) 5100 else (alarmId + 1000)
                    runCatching { manager.notify(notificationId, notification) }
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
