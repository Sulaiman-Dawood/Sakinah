package com.sakinah.app.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.DrawableRes
import com.sakinah.app.MainActivity
import com.sakinah.app.R
import com.sakinah.app.data.preferences.QuranPreferencesRepository
import com.sakinah.app.data.preferences.SettingsRepository
import com.sakinah.app.domain.model.ActiveIqamahInfo
import com.sakinah.app.domain.model.AppLanguage
import com.sakinah.app.domain.model.DuaRuqyahCatalog
import com.sakinah.app.domain.model.IqamahDurations
import com.sakinah.app.domain.model.PrayerName
import com.sakinah.app.domain.model.PrayerSchedule
import com.sakinah.app.domain.model.QuranProgressState
import com.sakinah.app.domain.model.SkyCondition
import com.sakinah.app.domain.model.SkyPhase
import com.sakinah.app.domain.model.UserSettings
import com.sakinah.app.domain.model.WidgetStyle
import com.sakinah.app.domain.prayer.HijriDateFormatter
import com.sakinah.app.domain.prayer.PrayerTimeCalculator
import com.sakinah.app.ui.theme.QuranLocalization
import com.sakinah.app.ui.theme.SakinahLocalization
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Duration
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Central renderer, style resolver, Tasbeeh state manager, and zero-battery alarm scheduler
 * for all 6 Sakinah Home Screen Widgets.
 */
object SakinahWidgetUpdater {

    const val EXTRA_WIDGET_DESTINATION = "extra_widget_destination"
    const val DEST_HOME = "home"
    const val DEST_DUA = "dua"
    const val DEST_QURAN_MUSHAF = "quran_mushaf"
    const val DEST_KHATMAH = "khatmah"
    const val DEST_TASBEEH = "tasbeeh"

    const val ACTION_TASBEEH_INCREMENT = "com.sakinah.app.widget.ACTION_TASBEEH_INCREMENT"
    const val ACTION_TASBEEH_RESET = "com.sakinah.app.widget.ACTION_TASBEEH_RESET"
    const val ACTION_REFRESH_WIDGETS = "com.sakinah.app.widget.ACTION_REFRESH_WIDGETS"

    private const val PREFS_WIDGET_STYLES = "sakinah_widget_styles"
    private const val PREFS_TASBEEH_WIDGET = "sakinah_tasbeeh_widget"
    private const val KEY_TASBEEH_COUNT = "count"
    private const val KEY_TASBEEH_PHRASE_IDX = "phrase_idx"
    private const val REQUEST_REFRESH_ALARM = 9401

    private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val tasbeehPhrases = listOf(
        "سُبْحَانَ اللَّهِ",
        "الْحَمْدُ لِلَّهِ",
        "اللَّهُ أَكْبَرُ",
        "لَا إِلَٰهَ إِلَّا اللَّهُ"
    )

    fun setPerWidgetStyleOverride(context: Context, appWidgetId: Int, style: WidgetStyle?) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_WIDGET_STYLES, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        if (style == null) editor.remove("style_$appWidgetId")
        else editor.putString("style_$appWidgetId", style.name)
        editor.apply()
    }

    fun getEffectiveStyleForWidget(context: Context, appWidgetId: Int, globalDefault: WidgetStyle): WidgetStyle {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_WIDGET_STYLES, Context.MODE_PRIVATE)
        val raw = prefs.getString("style_$appWidgetId", null) ?: return globalDefault
        return runCatching { WidgetStyle.valueOf(raw) }.getOrDefault(globalDefault)
    }

    fun clearPerWidgetOverrides(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_WIDGET_STYLES, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }

    fun incrementTasbeeh(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_TASBEEH_WIDGET, Context.MODE_PRIVATE)
        var count = prefs.getInt(KEY_TASBEEH_COUNT, 0) + 1
        var phraseIdx = prefs.getInt(KEY_TASBEEH_PHRASE_IDX, 0) % tasbeehPhrases.size
        if (count > 33) {
            count = 1
            phraseIdx = (phraseIdx + 1) % tasbeehPhrases.size
        }
        prefs.edit()
            .putInt(KEY_TASBEEH_COUNT, count)
            .putInt(KEY_TASBEEH_PHRASE_IDX, phraseIdx)
            .apply()
    }

    fun resetTasbeeh(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_TASBEEH_WIDGET, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_TASBEEH_COUNT, 0)
            .putInt(KEY_TASBEEH_PHRASE_IDX, 0)
            .apply()
    }

    @DrawableRes
    fun backgroundDrawableFor(style: WidgetStyle, phase: SkyPhase): Int = when (style) {
        WidgetStyle.FROSTED_GLASS -> R.drawable.widget_bg_frosted
        WidgetStyle.PURE_MONOCHROME -> R.drawable.widget_bg_monochrome
        WidgetStyle.DYNAMIC_SKY -> when (phase) {
            SkyPhase.DEEP_NIGHT -> R.drawable.widget_bg_sky_night
            SkyPhase.FAJR_DAWN -> R.drawable.widget_bg_sky_fajr
            SkyPhase.SUNRISE -> R.drawable.widget_bg_sky_sunrise
            SkyPhase.DAYLIGHT -> R.drawable.widget_bg_sky_day
            SkyPhase.ASR_GOLDEN -> R.drawable.widget_bg_sky_asr
            SkyPhase.MAGHRIB_SUNSET -> R.drawable.widget_bg_sky_maghrib
            SkyPhase.ISHA_DUSK -> R.drawable.widget_bg_sky_isha
        }
    }

    fun requestPinWidget(context: Context, providerClass: Class<*>): Boolean {
        val manager = AppWidgetManager.getInstance(context) ?: return false
        if (!manager.isRequestPinAppWidgetSupported) return false
        val provider = ComponentName(context, providerClass)
        return runCatching {
            manager.requestPinAppWidget(provider, null, null)
        }.getOrDefault(false)
    }

    fun updateAllWidgetsAsync(context: Context) {
        val appContext = context.applicationContext
        widgetScope.launch {
            runCatching { updateAllWidgetsSuspend(appContext) }
        }
    }

    fun updateQuranWidgetsAsync(context: Context) {
        val appContext = context.applicationContext
        widgetScope.launch {
            runCatching {
                val manager = AppWidgetManager.getInstance(appContext) ?: return@launch
                val ids = manager.getAppWidgetIds(ComponentName(appContext, QuranProgressWidgetProvider::class.java))
                if (ids.isEmpty()) return@launch
                val settings = SettingsRepository(appContext).settingsFlow.first()
                val progress = QuranPreferencesRepository(appContext).progressFlow.first()
                val phase = resolveCurrentSkyPhase(settings)
                for (id in ids) {
                    renderQuranProgressWidget(appContext, manager, id, settings, progress, phase)
                }
            }
        }
    }

    suspend fun updateAllWidgetsSuspend(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext) ?: return
        val settings = SettingsRepository(appContext).settingsFlow.first()
        val phase = resolveCurrentSkyPhase(settings)

        val npIds = manager.getAppWidgetIds(ComponentName(appContext, NextPrayerWidgetProvider::class.java))
        for (id in npIds) {
            renderNextPrayerWidget(appContext, manager, id, settings, phase)
        }

        val psIds = manager.getAppWidgetIds(ComponentName(appContext, PrayerScheduleWidgetProvider::class.java))
        for (id in psIds) {
            renderPrayerScheduleWidget(appContext, manager, id, settings, phase)
        }

        val fullPsIds = manager.getAppWidgetIds(ComponentName(appContext, FullPrayerScheduleWidgetProvider::class.java))
        for (id in fullPsIds) {
            renderAllPrayersExtendedWidget(appContext, manager, id, settings, phase)
        }

        val duaIds = manager.getAppWidgetIds(ComponentName(appContext, DailyDuaWidgetProvider::class.java))
        for (id in duaIds) {
            renderDailyDuaWidget(appContext, manager, id, settings, phase)
        }

        val qrIds = manager.getAppWidgetIds(ComponentName(appContext, QuranProgressWidgetProvider::class.java))
        if (qrIds.isNotEmpty()) {
            val progress = QuranPreferencesRepository(appContext).progressFlow.first()
            for (id in qrIds) {
                renderQuranProgressWidget(appContext, manager, id, settings, progress, phase)
            }
        }

        val tsIds = manager.getAppWidgetIds(ComponentName(appContext, TasbeehWidgetProvider::class.java))
        for (id in tsIds) {
            renderTasbeehWidget(appContext, manager, id, settings, phase)
        }

        val hasTimeSensitiveWidgets = npIds.isNotEmpty() || psIds.isNotEmpty() || fullPsIds.isNotEmpty() || duaIds.isNotEmpty() ||
            (settings.widgetStyle == WidgetStyle.DYNAMIC_SKY && (qrIds.isNotEmpty() || tsIds.isNotEmpty()))
        if (hasTimeSensitiveWidgets) {
            scheduleNextWidgetRefresh(appContext, settings)
        }
    }

    suspend fun updateSingleWidget(context: Context, appWidgetId: Int) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext) ?: return
        val info = manager.getAppWidgetInfo(appWidgetId) ?: return
        val settings = SettingsRepository(appContext).settingsFlow.first()
        val phase = resolveCurrentSkyPhase(settings)

        when (info.provider.className) {
            NextPrayerWidgetProvider::class.java.name ->
                renderNextPrayerWidget(appContext, manager, appWidgetId, settings, phase)
            PrayerScheduleWidgetProvider::class.java.name ->
                renderPrayerScheduleWidget(appContext, manager, appWidgetId, settings, phase)
            FullPrayerScheduleWidgetProvider::class.java.name ->
                renderAllPrayersExtendedWidget(appContext, manager, appWidgetId, settings, phase)
            DailyDuaWidgetProvider::class.java.name ->
                renderDailyDuaWidget(appContext, manager, appWidgetId, settings, phase)
            QuranProgressWidgetProvider::class.java.name -> {
                val progress = QuranPreferencesRepository(appContext).progressFlow.first()
                renderQuranProgressWidget(appContext, manager, appWidgetId, settings, progress, phase)
            }
            TasbeehWidgetProvider::class.java.name ->
                renderTasbeehWidget(appContext, manager, appWidgetId, settings, phase)
        }
    }

    fun resolveActiveIqamah(
        now: ZonedDateTime,
        schedule: PrayerSchedule,
        durations: IqamahDurations,
        enabled: Boolean = true
    ): ActiveIqamahInfo? {
        if (!enabled) return null
        val isFriday = schedule.date.dayOfWeek == DayOfWeek.FRIDAY
        val obligatory = listOf(
            PrayerName.FAJR to schedule.fajr,
            PrayerName.DHUHR to schedule.dhuhr,
            PrayerName.ASR to schedule.asr,
            PrayerName.MAGHRIB to schedule.maghrib,
            PrayerName.ISHA to schedule.isha
        )
        for ((prayer, adhanTime) in obligatory) {
            if (isFriday && prayer == PrayerName.DHUHR) continue
            val mins = durations.minutesFor(prayer)
            if (mins <= 0) continue
            val iqamahTime = adhanTime.plusMinutes(mins.toLong())
            if (!now.isBefore(adhanTime) && now.isBefore(iqamahTime)) {
                return ActiveIqamahInfo(prayer, adhanTime, iqamahTime, mins)
            }
        }
        return null
    }

    private fun localizedWidgetCity(settings: UserSettings): String {
        val raw = settings.selectedLocation.name
        return if (raw == "Set Location") {
            if (settings.language == AppLanguage.ARABIC) "تحديد الموقع" else "Set Location"
        } else {
            raw
        }
    }

    fun renderNextPrayerWidget(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        settings: UserSettings,
        phase: SkyPhase
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_next_prayer)
        val style = getEffectiveStyleForWidget(context, appWidgetId, settings.widgetStyle)
        views.setInt(R.id.widget_root, "setBackgroundResource", backgroundDrawableFor(style, phase))

        val now = ZonedDateTime.now(settings.selectedLocation.zone)
        val schedule = calculateTodaySchedule(now, settings)
        val active = PrayerTimeCalculator.calculateActivePrayer(now, schedule)
        val iqamah = resolveActiveIqamah(now, schedule, settings.iqamahDurations, settings.iqamahTimerEnabled)
        val lang = settings.language
        val arNums = settings.useArabicNumerals
        val isAr = lang == AppLanguage.ARABIC

        val hijri = HijriDateFormatter.format(now.toLocalDate(), settings.hijriDayOffset)
        val hijriShort = if (settings.showHijriDate) SakinahLocalization.formatHijriShort(hijri, lang, arNums) else ""
        val sizeDp = SakinahWidgetCanvasRenderer.resolveWidgetSizeDp(context, manager, appWidgetId, 160f, 150f)
        val bmp = SakinahWidgetCanvasRenderer.renderNextPrayer(
            context = context,
            sizeDp = sizeDp,
            cityName = localizedWidgetCity(settings),
            eyebrow = if (iqamah != null) {
                if (isAr) "متبقي على الإقامة" else "Until Iqamah"
            } else {
                if (isAr) "الصلاة القادمة" else "Next Prayer"
            },
            prayerName = if (iqamah != null) {
                iqamah.prayerName.localizedName(lang, iqamah.adhanTime.dayOfWeek == DayOfWeek.FRIDAY)
            } else {
                active.nextPrayerName.localizedName(lang, active.nextPrayerTime.dayOfWeek == DayOfWeek.FRIDAY)
            },
            prayerTime = if (iqamah != null) {
                val iqamahClock = SakinahLocalization.formatTime(iqamah.iqamahTime, settings.use24HourFormat, lang, arNums)
                if (isAr) "الإقامة $iqamahClock" else "Iqamah $iqamahClock"
            } else {
                SakinahLocalization.formatTime(active.nextPrayerTime, settings.use24HourFormat, lang, arNums)
            },
            hijriShort = hijriShort,
            isAr = isAr
        )
        views.setImageViewBitmap(R.id.widget_canvas_image, bmp)

        val targetTime = iqamah?.iqamahTime ?: active.nextPrayerTime
        val remainingMs = Duration.between(now, targetTime).toMillis().coerceAtLeast(1_000L)
        val targetBase = SystemClock.elapsedRealtime() + remainingMs
        val activeChronoId = if (isAr) R.id.np_countdown_rtl else R.id.np_countdown_ltr
        val hiddenChronoId = if (isAr) R.id.np_countdown_ltr else R.id.np_countdown_rtl
        views.setViewVisibility(activeChronoId, View.VISIBLE)
        views.setViewVisibility(hiddenChronoId, View.GONE)
        views.setChronometerCountDown(activeChronoId, true)
        views.setChronometer(activeChronoId, targetBase, null, true)

        views.setOnClickPendingIntent(R.id.widget_root, launchAppPendingIntent(context, DEST_HOME, 8100 + appWidgetId))
        manager.updateAppWidget(appWidgetId, views)
    }

    fun renderPrayerScheduleWidget(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        settings: UserSettings,
        phase: SkyPhase
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_prayer_schedule)
        val style = getEffectiveStyleForWidget(context, appWidgetId, settings.widgetStyle)
        views.setInt(R.id.widget_root, "setBackgroundResource", backgroundDrawableFor(style, phase))

        val now = ZonedDateTime.now(settings.selectedLocation.zone)
        val schedule = calculateTodaySchedule(now, settings)
        val active = PrayerTimeCalculator.calculateActivePrayer(now, schedule)
        val iqamah = resolveActiveIqamah(now, schedule, settings.iqamahDurations, settings.iqamahTimerEnabled)
        val lang = settings.language
        val arNums = settings.useArabicNumerals
        val isAr = lang == AppLanguage.ARABIC

        val hijri = HijriDateFormatter.format(now.toLocalDate(), settings.hijriDayOffset)
        val sizeDp = SakinahWidgetCanvasRenderer.resolveWidgetSizeDp(context, manager, appWidgetId, 330f, 150f)
        val bmp = SakinahWidgetCanvasRenderer.renderPrayerSchedule(
            context = context,
            sizeDp = sizeDp,
            cityName = localizedWidgetCity(settings),
            hijriFull = SakinahLocalization.formatHijriFull(hijri, lang, arNums),
            schedule = schedule,
            activePrayer = active,
            settings = settings,
            highlightedPrayer = iqamah?.prayerName ?: active.nextPrayerName
        )
        views.setImageViewBitmap(R.id.widget_canvas_image, bmp)

        val targetTime = iqamah?.iqamahTime ?: active.nextPrayerTime
        val pillLabel = if (iqamah != null) {
            if (isAr) "الإقامة" else "Iqamah"
        } else {
            active.nextPrayerName.localizedName(lang, active.nextPrayerTime.dayOfWeek == DayOfWeek.FRIDAY)
        }
        val remainingMs = Duration.between(now, targetTime).toMillis().coerceAtLeast(1_000L)
        val targetBase = SystemClock.elapsedRealtime() + remainingMs
        val activePillId = if (isAr) R.id.ps_pill_rtl else R.id.ps_pill_ltr
        val hiddenPillId = if (isAr) R.id.ps_pill_ltr else R.id.ps_pill_rtl
        val activeLblId = if (isAr) R.id.ps_next_label_rtl else R.id.ps_next_label_ltr
        val activeChronoId = if (isAr) R.id.ps_countdown_rtl else R.id.ps_countdown_ltr
        views.setViewVisibility(activePillId, View.VISIBLE)
        views.setViewVisibility(hiddenPillId, View.GONE)
        views.setTextViewText(activeLblId, pillLabel)
        views.setChronometerCountDown(activeChronoId, true)
        views.setChronometer(activeChronoId, targetBase, null, true)

        views.setOnClickPendingIntent(R.id.widget_root, launchAppPendingIntent(context, DEST_HOME, 8200 + appWidgetId))
        manager.updateAppWidget(appWidgetId, views)
    }

    fun renderAllPrayersExtendedWidget(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        settings: UserSettings,
        phase: SkyPhase
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_all_prayers_extended)
        val style = getEffectiveStyleForWidget(context, appWidgetId, settings.widgetStyle)
        views.setInt(R.id.widget_root, "setBackgroundResource", backgroundDrawableFor(style, phase))

        val now = ZonedDateTime.now(settings.selectedLocation.zone)
        val schedule = calculateTodaySchedule(now, settings)
        val active = PrayerTimeCalculator.calculateActivePrayer(now, schedule)
        val iqamah = resolveActiveIqamah(now, schedule, settings.iqamahDurations, settings.iqamahTimerEnabled)
        val lang = settings.language
        val arNums = settings.useArabicNumerals
        val isAr = lang == AppLanguage.ARABIC

        val hijri = HijriDateFormatter.format(now.toLocalDate(), settings.hijriDayOffset)
        val sizeDp = SakinahWidgetCanvasRenderer.resolveWidgetSizeDp(context, manager, appWidgetId, 330f, 240f)
        val bmp = SakinahWidgetCanvasRenderer.renderAllPrayersExtended(
            context = context,
            sizeDp = sizeDp,
            cityName = localizedWidgetCity(settings),
            hijriFull = SakinahLocalization.formatHijriFull(hijri, lang, arNums),
            now = now,
            schedule = schedule,
            activePrayer = active,
            settings = settings,
            highlightedPrayer = iqamah?.prayerName ?: active.nextPrayerName
        )
        views.setImageViewBitmap(R.id.widget_canvas_image, bmp)

        val targetTime = iqamah?.iqamahTime ?: active.nextPrayerTime
        val pillLabel = if (iqamah != null) {
            if (isAr) "الإقامة" else "Iqamah"
        } else {
            active.nextPrayerName.localizedName(lang, active.nextPrayerTime.dayOfWeek == DayOfWeek.FRIDAY)
        }
        val remainingMs = Duration.between(now, targetTime).toMillis().coerceAtLeast(1_000L)
        val targetBase = SystemClock.elapsedRealtime() + remainingMs
        val activePillId = if (isAr) R.id.ap_pill_rtl else R.id.ap_pill_ltr
        val hiddenPillId = if (isAr) R.id.ap_pill_ltr else R.id.ap_pill_rtl
        val activeLblId = if (isAr) R.id.ap_next_label_rtl else R.id.ap_next_label_ltr
        val activeChronoId = if (isAr) R.id.ap_countdown_rtl else R.id.ap_countdown_ltr
        views.setViewVisibility(activePillId, View.VISIBLE)
        views.setViewVisibility(hiddenPillId, View.GONE)
        views.setTextViewText(activeLblId, pillLabel)
        views.setChronometerCountDown(activeChronoId, true)
        views.setChronometer(activeChronoId, targetBase, null, true)

        views.setOnClickPendingIntent(R.id.widget_root, launchAppPendingIntent(context, DEST_HOME, 8250 + appWidgetId))
        manager.updateAppWidget(appWidgetId, views)
    }

    fun renderDailyDuaWidget(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        settings: UserSettings,
        phase: SkyPhase
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_daily_dua)
        val style = getEffectiveStyleForWidget(context, appWidgetId, settings.widgetStyle)
        views.setInt(R.id.widget_root, "setBackgroundResource", backgroundDrawableFor(style, phase))

        val now = ZonedDateTime.now(settings.selectedLocation.zone)
        val dua = DuaRuqyahCatalog.dailyDuaFor(now.toLocalDate())
        val sizeDp = SakinahWidgetCanvasRenderer.resolveWidgetSizeDp(context, manager, appWidgetId, 330f, 145f)
        val bmp = SakinahWidgetCanvasRenderer.renderDailyDua(
            context = context,
            sizeDp = sizeDp,
            duaArabicText = dua.arabicText,
            duaSource = dua.localizedSource(settings.language),
            lang = settings.language
        )
        views.setImageViewBitmap(R.id.widget_canvas_image, bmp)

        views.setOnClickPendingIntent(R.id.widget_root, launchAppPendingIntent(context, DEST_DUA, 8300 + appWidgetId))
        manager.updateAppWidget(appWidgetId, views)
    }

    fun renderQuranProgressWidget(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        settings: UserSettings,
        progress: QuranProgressState,
        phase: SkyPhase
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_quran_progress)
        val style = getEffectiveStyleForWidget(context, appWidgetId, settings.widgetStyle)
        views.setInt(R.id.widget_root, "setBackgroundResource", backgroundDrawableFor(style, phase))

        val sizeDp = SakinahWidgetCanvasRenderer.resolveWidgetSizeDp(context, manager, appWidgetId, 330f, 150f)
        val bmp = SakinahWidgetCanvasRenderer.renderQuranProgress(
            context = context,
            sizeDp = sizeDp,
            progress = progress,
            settings = settings
        )
        views.setImageViewBitmap(R.id.widget_canvas_image, bmp)

        views.setOnClickPendingIntent(R.id.widget_root, launchAppPendingIntent(context, DEST_KHATMAH, 8400 + appWidgetId))
        manager.updateAppWidget(appWidgetId, views)
    }

    fun renderTasbeehWidget(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        settings: UserSettings,
        phase: SkyPhase
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_tasbeeh)
        val style = getEffectiveStyleForWidget(context, appWidgetId, settings.widgetStyle)
        views.setInt(R.id.widget_root, "setBackgroundResource", backgroundDrawableFor(style, phase))

        val prefs = context.applicationContext.getSharedPreferences(PREFS_TASBEEH_WIDGET, Context.MODE_PRIVATE)
        val count = prefs.getInt(KEY_TASBEEH_COUNT, 0)
        val phraseIdx = prefs.getInt(KEY_TASBEEH_PHRASE_IDX, 0) % tasbeehPhrases.size
        val lang = settings.language
        val arNums = settings.useArabicNumerals
        val isAr = lang == AppLanguage.ARABIC
        fun dig(s: String): String = SakinahLocalization.digits(s, lang, arNums)

        val sizeDp = SakinahWidgetCanvasRenderer.resolveWidgetSizeDp(context, manager, appWidgetId, 160f, 150f)
        val bmp = SakinahWidgetCanvasRenderer.renderTasbeeh(
            context = context,
            sizeDp = sizeDp,
            title = if (isAr) "التسبيح" else "Tasbeeh",
            phrase = tasbeehPhrases[phraseIdx],
            countText = dig(count.toString()),
            targetText = dig("$count / 33"),
            isAr = isAr
        )
        views.setImageViewBitmap(R.id.widget_canvas_image, bmp)

        val activeResetId = if (isAr) R.id.ts_reset_btn_rtl else R.id.ts_reset_btn_ltr
        val hiddenResetId = if (isAr) R.id.ts_reset_btn_ltr else R.id.ts_reset_btn_rtl
        views.setViewVisibility(activeResetId, View.VISIBLE)
        views.setViewVisibility(hiddenResetId, View.GONE)

        views.setOnClickPendingIntent(R.id.ts_tap_area, tasbeehActionPendingIntent(context, ACTION_TASBEEH_INCREMENT, 8600 + appWidgetId))
        views.setOnClickPendingIntent(activeResetId, tasbeehActionPendingIntent(context, ACTION_TASBEEH_RESET, 8700 + appWidgetId))

        manager.updateAppWidget(appWidgetId, views)
    }

    fun scheduleNextWidgetRefresh(context: Context, settings: UserSettings) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val now = ZonedDateTime.now(settings.selectedLocation.zone)
        val schedule = calculateTodaySchedule(now, settings)
        val active = PrayerTimeCalculator.calculateActivePrayer(now, schedule)
        val iqamah = resolveActiveIqamah(now, schedule, settings.iqamahDurations, settings.iqamahTimerEnabled)

        val nextPrayerTrigger = active.nextPrayerTime.plusSeconds(2).toInstant().toEpochMilli()
        val iqamahEndTrigger = iqamah?.iqamahTime?.plusSeconds(2)?.toInstant()?.toEpochMilli() ?: Long.MAX_VALUE
        val nextMidnightTrigger = now.toLocalDate().plusDays(1)
            .atStartOfDay(settings.selectedLocation.zone)
            .plusSeconds(5)
            .toInstant()
            .toEpochMilli()

        val triggerAt = minOf(nextPrayerTrigger, iqamahEndTrigger, nextMidnightTrigger)
            .coerceAtLeast(System.currentTimeMillis() + 5_000L)

        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_REFRESH_ALARM,
            Intent(context, WidgetRefreshReceiver::class.java).setAction(ACTION_REFRESH_WIDGETS),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC, triggerAt, pi)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC, triggerAt, pi)
            }
        }
    }

    private fun resolveCurrentSkyPhase(settings: UserSettings): SkyPhase {
        val now = ZonedDateTime.now(settings.selectedLocation.zone)
        val schedule = calculateTodaySchedule(now, settings)
        return PrayerTimeCalculator.calculateSkyMoment(now, schedule, SkyCondition.CLEAR).phase
    }

    private fun calculateTodaySchedule(now: ZonedDateTime, settings: UserSettings) =
        PrayerTimeCalculator.calculateSchedule(
            date = now.toLocalDate(),
            location = settings.selectedLocation,
            method = settings.calculationMethod,
            asrMethod = settings.asrMethod,
            highLatitudeRule = settings.highLatitudeRule,
            minuteOffsets = settings.minuteOffsets,
            daylightSavingEnabled = settings.daylightSavingEnabled
        )

    private fun launchAppPendingIntent(context: Context, destination: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_WIDGET_DESTINATION, destination)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun tasbeehActionPendingIntent(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, TasbeehWidgetProvider::class.java).setAction(action)
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
