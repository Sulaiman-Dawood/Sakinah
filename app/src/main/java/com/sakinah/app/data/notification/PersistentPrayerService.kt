package com.sakinah.app.data.notification

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.sakinah.app.MainActivity
import com.sakinah.app.R
import com.sakinah.app.data.preferences.SettingsRepository
import com.sakinah.app.domain.model.AppLanguage
import com.sakinah.app.domain.model.PrayerName
import com.sakinah.app.domain.model.UserSettings
import com.sakinah.app.domain.prayer.HijriDateFormatter
import com.sakinah.app.domain.prayer.PrayerTimeCalculator
import com.sakinah.app.ui.theme.SakinahLocalization
import com.sakinah.app.widget.SakinahWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Always-on foreground service that displays a calm, silent, live-updating notification
 * showing the next prayer name & exact time, remaining time, and today's Hijri & Gregorian date.
 */
class PersistentPrayerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var latestSettings: UserSettings? = null
    private var receiverRegistered = false

    private val tickReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            serviceScope.launch {
                runCatching {
                    val settings = latestSettings ?: SettingsRepository(this@PersistentPrayerService).settingsFlow.first()
                    if (!settings.persistentNotificationEnabled) {
                        stopSelf()
                        return@launch
                    }
                    publishNotification(settings)
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        ensureChannel(this)

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
        }
        runCatching {
            ContextCompat.registerReceiver(this, tickReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            receiverRegistered = true
        }

        // Observe settings changes so language, city, 12h/24h, or Hijri offset update immediately
        serviceScope.launch {
            runCatching {
                SettingsRepository(this@PersistentPrayerService).settingsFlow.collect { settings ->
                    latestSettings = settings
                    if (!settings.persistentNotificationEnabled) {
                        stopSelf()
                    } else {
                        publishNotification(settings)
                    }
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        // Immediately promote to foreground within Android's 5-second window
        val cached = latestSettings
        val initialNotification = if (cached != null) {
            buildNotification(this, cached)
        } else {
            buildFallbackNotification(this)
        }
        val promoted = startInForegroundSafely(initialNotification)
        if (!promoted) {
            stopSelf()
            return START_NOT_STICKY
        }

        serviceScope.launch {
            val settings = runCatching {
                SettingsRepository(this@PersistentPrayerService).settingsFlow.first()
            }.getOrNull() ?: return@launch
            latestSettings = settings
            if (!settings.persistentNotificationEnabled) {
                stopSelf()
            } else {
                publishNotification(settings)
            }
        }
        return START_STICKY
    }

    private fun startInForegroundSafely(notification: Notification): Boolean {
        return runCatching {
            val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                0
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
            true
        }.getOrDefault(false)
    }

    private fun publishNotification(settings: UserSettings) {
        if (!hasNotificationPermission(this)) return
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        runCatching {
            manager.notify(NOTIFICATION_ID, buildNotification(this, settings))
        }
    }

    override fun onDestroy() {
        if (receiverRegistered) {
            runCatching { unregisterReceiver(tickReceiver) }
            receiverRegistered = false
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_PERSISTENT_PRAYER = "sakinah_live_prayer_bar"
        const val NOTIFICATION_ID = 4901
        private const val ACTION_STOP = "com.sakinah.app.action.STOP_PERSISTENT_PRAYER"

        fun hasNotificationPermission(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        }

        fun ensureChannel(context: Context) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_PERSISTENT_PRAYER,
                "Live Prayer Countdown",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Permanent silent notification showing the next prayer time, remaining time, and today's date."
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)
        }

        fun sync(context: Context, enabled: Boolean) {
            val appCtx = context.applicationContext
            if (!enabled) {
                runCatching { appCtx.stopService(Intent(appCtx, PersistentPrayerService::class.java)) }
                val manager = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                runCatching { manager?.cancel(NOTIFICATION_ID) }
                return
            }
            if (!hasNotificationPermission(appCtx)) return
            ensureChannel(appCtx)
            val intent = Intent(appCtx, PersistentPrayerService::class.java)
            runCatching {
                ContextCompat.startForegroundService(appCtx, intent)
            }
        }

        fun isIgnoringBatteryOptimizations(context: Context): Boolean {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
            return pm.isIgnoringBatteryOptimizations(context.packageName)
        }

        @SuppressLint("BatteryLife")
        fun requestIgnoreBatteryOptimizations(context: Context) {
            val directIntent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val openedDirect = runCatching {
                context.startActivity(directIntent)
                true
            }.getOrDefault(false)
            if (!openedDirect) {
                runCatching {
                    val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(fallback)
                }
            }
        }

        private fun createOpenAppPendingIntent(context: Context): PendingIntent {
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            return PendingIntent.getActivity(
                context,
                NOTIFICATION_ID,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun buildFallbackNotification(context: Context): Notification {
            ensureChannel(context)
            return NotificationCompat.Builder(context, CHANNEL_PERSISTENT_PRAYER)
                .setSmallIcon(R.drawable.ic_lucide_moon_star)
                .setContentTitle("Sakinah")
                .setContentText("Updating prayer times…")
                .setOngoing(true)
                .setSilent(true)
                .setOnlyAlertOnce(true)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(createOpenAppPendingIntent(context))
                .build()
        }

        fun buildNotification(context: Context, settings: UserSettings): Notification {
            ensureChannel(context)
            val lang = settings.language
            val isAr = lang == AppLanguage.ARABIC
            val arNums = settings.useArabicNumerals
            fun dig(s: String): String = SakinahLocalization.digits(s, lang, arNums)

            val zone = settings.selectedLocation.zone
            val now = ZonedDateTime.now(zone)
            val today = now.toLocalDate()
            val schedule = PrayerTimeCalculator.calculateSchedule(
                date = today,
                location = settings.selectedLocation,
                method = settings.calculationMethod,
                asrMethod = settings.asrMethod,
                highLatitudeRule = settings.highLatitudeRule,
                minuteOffsets = settings.minuteOffsets,
                daylightSavingEnabled = settings.daylightSavingEnabled
            )
            val active = PrayerTimeCalculator.calculateActivePrayer(now, schedule)
            val iqamah = SakinahWidgetUpdater.resolveActiveIqamah(
                now = now,
                schedule = schedule,
                durations = settings.iqamahDurations,
                enabled = settings.iqamahTimerEnabled
            )
            val targetTime = iqamah?.iqamahTime ?: active.nextPrayerTime
            val highlightedPrayer = iqamah?.prayerName ?: active.nextPrayerName

            val primaryTitle = if (iqamah != null) {
                val iqamahTimeStr = SakinahLocalization.formatTime(iqamah.iqamahTime, settings.use24HourFormat, lang, arNums)
                val pName = iqamah.prayerName.localizedName(lang)
                if (isAr) "الإقامة · $pName · $iqamahTimeStr" else "Iqamah · $pName · $iqamahTimeStr"
            } else {
                val nextPrayerLabel = active.nextPrayerName.localizedName(lang)
                val nextTimeStr = SakinahLocalization.formatTime(active.nextPrayerTime, settings.use24HourFormat, lang, arNums)
                "$nextPrayerLabel · $nextTimeStr"
            }

            // Today's Hijri + Gregorian date + City
            val hijri = HijriDateFormatter.format(today, settings.hijriDayOffset)
            val hijriText = dig(if (isAr) "${hijri.day} ${hijri.arabicMonthName}" else "${hijri.day} ${hijri.monthName}")
            val gregPattern = if (isAr) "d MMM" else "EEE, MMM d"
            val gregLocale = if (isAr) Locale("ar") else Locale.ENGLISH
            val gregText = dig(now.format(DateTimeFormatter.ofPattern(gregPattern, gregLocale)))
            val cityLabel = SakinahLocalization.localizeCityName(settings.selectedLocation.name, lang)

            val collapsedSub = if (cityLabel.isNotBlank()) "$cityLabel · $hijriText" else "$hijriText · $gregText"
            val expandedSub = if (cityLabel.isNotBlank()) "$cityLabel · $hijriText · $gregText" else "$hijriText · $gregText"

            val remainingMs = Duration.between(now, targetTime).toMillis().coerceAtLeast(1_000L)
            val chronoBase = SystemClock.elapsedRealtime() + remainingMs

            // Collapsed custom RemoteViews
            val collapsedViews = RemoteViews(context.packageName, R.layout.notification_prayer_collapsed).apply {
                if (isAr) {
                    setViewVisibility(R.id.notif_collapsed_rtl, View.VISIBLE)
                    setViewVisibility(R.id.notif_collapsed_ltr, View.GONE)
                    setTextViewText(R.id.notif_title_rtl, primaryTitle)
                    setTextViewText(R.id.notif_sub_rtl, collapsedSub)
                    setChronometerCountDown(R.id.notif_chrono_rtl, true)
                    setChronometer(R.id.notif_chrono_rtl, chronoBase, null, true)
                } else {
                    setViewVisibility(R.id.notif_collapsed_ltr, View.VISIBLE)
                    setViewVisibility(R.id.notif_collapsed_rtl, View.GONE)
                    setTextViewText(R.id.notif_title_ltr, primaryTitle)
                    setTextViewText(R.id.notif_sub_ltr, collapsedSub)
                    setChronometerCountDown(R.id.notif_chrono_ltr, true)
                    setChronometer(R.id.notif_chrono_ltr, chronoBase, null, true)
                }
            }

            // Expanded custom RemoteViews with 6-column prayer strip
            val expandedViews = RemoteViews(context.packageName, R.layout.notification_prayer_expanded).apply {
                if (isAr) {
                    setViewVisibility(R.id.notif_exp_header_rtl, View.VISIBLE)
                    setViewVisibility(R.id.notif_exp_header_ltr, View.GONE)
                    setTextViewText(R.id.notif_exp_title_rtl, primaryTitle)
                    setTextViewText(R.id.notif_exp_sub_rtl, expandedSub)
                    setChronometerCountDown(R.id.notif_exp_chrono_rtl, true)
                    setChronometer(R.id.notif_exp_chrono_rtl, chronoBase, null, true)
                } else {
                    setViewVisibility(R.id.notif_exp_header_ltr, View.VISIBLE)
                    setViewVisibility(R.id.notif_exp_header_rtl, View.GONE)
                    setTextViewText(R.id.notif_exp_title_ltr, primaryTitle)
                    setTextViewText(R.id.notif_exp_sub_ltr, expandedSub)
                    setChronometerCountDown(R.id.notif_exp_chrono_ltr, true)
                    setChronometer(R.id.notif_exp_chrono_ltr, chronoBase, null, true)
                }

                val slots = listOf(
                    PrayerName.FAJR to schedule.fajr,
                    PrayerName.SUNRISE to schedule.sunrise,
                    PrayerName.DHUHR to schedule.dhuhr,
                    PrayerName.ASR to schedule.asr,
                    PrayerName.MAGHRIB to schedule.maghrib,
                    PrayerName.ISHA to schedule.isha
                )
                val orderedSlots = if (isAr) slots.reversed() else slots
                val compactPattern = if (settings.use24HourFormat) "HH:mm" else "h:mm"
                val timeFmt = DateTimeFormatter.ofPattern(compactPattern, Locale.US)

                val slotContainerIds = intArrayOf(
                    R.id.notif_slot_0, R.id.notif_slot_1, R.id.notif_slot_2,
                    R.id.notif_slot_3, R.id.notif_slot_4, R.id.notif_slot_5
                )
                val slotNameIds = intArrayOf(
                    R.id.notif_slot_0_name, R.id.notif_slot_1_name, R.id.notif_slot_2_name,
                    R.id.notif_slot_3_name, R.id.notif_slot_4_name, R.id.notif_slot_5_name
                )
                val slotTimeIds = intArrayOf(
                    R.id.notif_slot_0_time, R.id.notif_slot_1_time, R.id.notif_slot_2_time,
                    R.id.notif_slot_3_time, R.id.notif_slot_4_time, R.id.notif_slot_5_time
                )

                orderedSlots.forEachIndexed { idx, (prayer, time) ->
                    val isHighlighted = prayer == highlightedPrayer
                    setInt(
                        slotContainerIds[idx],
                        "setBackgroundResource",
                        if (isHighlighted) R.drawable.notif_active_cell_bg else 0
                    )
                    setTextViewText(slotNameIds[idx], prayer.localizedName(lang))
                    setTextViewText(slotTimeIds[idx], dig(time.format(timeFmt)))
                }
            }

            return NotificationCompat.Builder(context, CHANNEL_PERSISTENT_PRAYER)
                .setSmallIcon(R.drawable.ic_lucide_moon_star)
                .setContentTitle(primaryTitle)
                .setContentText(collapsedSub)
                .setStyle(NotificationCompat.DecoratedCustomViewStyle())
                .setCustomContentView(collapsedViews)
                .setCustomBigContentView(expandedViews)
                .setShowWhen(false)
                .setOngoing(true)
                .setSilent(true)
                .setOnlyAlertOnce(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(createOpenAppPendingIntent(context))
                .build()
        }
    }
}
