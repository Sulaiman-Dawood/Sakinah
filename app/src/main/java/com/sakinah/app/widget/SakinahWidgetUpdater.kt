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
import com.sakinah.app.domain.model.AppLanguage
import com.sakinah.app.domain.model.DuaRuqyahCatalog
import com.sakinah.app.domain.model.PrayerName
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
        val lang = settings.language
        val arNums = settings.useArabicNumerals
        val isAr = lang == AppLanguage.ARABIC

        views.setTextViewText(R.id.np_city, settings.selectedLocation.name)
        views.setTextViewText(R.id.np_eyebrow, if (isAr) "الصلاة القادمة" else "Next Prayer")
        views.setTextViewText(R.id.np_prayer_name, active.nextPrayerName.localizedName(lang))
        views.setTextViewText(
            R.id.np_prayer_time,
            SakinahLocalization.formatTime(active.nextPrayerTime, settings.use24HourFormat, lang, arNums)
        )

        val remainingMs = Duration.between(now, active.nextPrayerTime).toMillis().coerceAtLeast(1_000L)
        views.setChronometerCountDown(R.id.np_countdown, true)
        views.setChronometer(R.id.np_countdown, SystemClock.elapsedRealtime() + remainingMs, null, true)

        val hijri = HijriDateFormatter.format(now.toLocalDate(), settings.hijriDayOffset)
        views.setTextViewText(
            R.id.np_hijri,
            if (settings.showHijriDate) SakinahLocalization.formatHijriShort(hijri, lang, arNums) else ""
        )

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
        val lang = settings.language
        val arNums = settings.useArabicNumerals

        val hijri = HijriDateFormatter.format(now.toLocalDate(), settings.hijriDayOffset)
        views.setTextViewText(R.id.ps_city, settings.selectedLocation.name)
        views.setTextViewText(R.id.ps_hijri, SakinahLocalization.formatHijriFull(hijri, lang, arNums))
        views.setTextViewText(R.id.ps_next_label, active.nextPrayerName.localizedName(lang))

        val remainingMs = Duration.between(now, active.nextPrayerTime).toMillis().coerceAtLeast(1_000L)
        views.setChronometerCountDown(R.id.ps_countdown, true)
        views.setChronometer(R.id.ps_countdown, SystemClock.elapsedRealtime() + remainingMs, null, true)

        val slots = listOf(
            Triple(PrayerName.FAJR, Triple(R.id.ps_col_fajr, R.id.ps_lbl_fajr, R.id.ps_time_fajr), schedule.fajr),
            Triple(PrayerName.SUNRISE, Triple(R.id.ps_col_sunrise, R.id.ps_lbl_sunrise, R.id.ps_time_sunrise), schedule.sunrise),
            Triple(PrayerName.DHUHR, Triple(R.id.ps_col_dhuhr, R.id.ps_lbl_dhuhr, R.id.ps_time_dhuhr), schedule.dhuhr),
            Triple(PrayerName.ASR, Triple(R.id.ps_col_asr, R.id.ps_lbl_asr, R.id.ps_time_asr), schedule.asr),
            Triple(PrayerName.MAGHRIB, Triple(R.id.ps_col_maghrib, R.id.ps_lbl_maghrib, R.id.ps_time_maghrib), schedule.maghrib),
            Triple(PrayerName.ISHA, Triple(R.id.ps_col_isha, R.id.ps_lbl_isha, R.id.ps_time_isha), schedule.isha)
        )

        val compactPattern = if (settings.use24HourFormat) "HH:mm" else "h:mm"
        val formatter = DateTimeFormatter.ofPattern(compactPattern, Locale.US)

        for ((prayer, ids, time) in slots) {
            val (colId, lblId, timeId) = ids
            val isNext = active.nextPrayerName == prayer
            views.setInt(colId, "setBackgroundResource", if (isNext) R.drawable.widget_pill_active else 0)
            views.setTextViewText(lblId, prayer.localizedName(lang))
            views.setTextColor(lblId, if (isNext) 0xFFFFFFFF.toInt() else 0xFFB8B8B8.toInt())
            val formatted = SakinahLocalization.digits(time.format(formatter), lang, arNums)
            views.setTextViewText(timeId, formatted)
            views.setTextColor(timeId, if (isNext) 0xFFFFFFFF.toInt() else 0xFFEDEDED.toInt())
        }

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
        val lang = settings.language
        val arNums = settings.useArabicNumerals
        val strings = SakinahLocalization.strings(lang)

        val hijri = HijriDateFormatter.format(now.toLocalDate(), settings.hijriDayOffset)
        views.setTextViewText(R.id.ap_city, settings.selectedLocation.name)
        views.setTextViewText(R.id.ap_hijri, SakinahLocalization.formatHijriFull(hijri, lang, arNums))
        views.setTextViewText(R.id.ap_next_label, active.nextPrayerName.localizedName(lang))

        val remainingMs = Duration.between(now, active.nextPrayerTime).toMillis().coerceAtLeast(1_000L)
        views.setChronometerCountDown(R.id.ap_countdown, true)
        views.setChronometer(R.id.ap_countdown, SystemClock.elapsedRealtime() + remainingMs, null, true)

        val primarySlots = listOf(
            Triple(PrayerName.FAJR, Triple(R.id.ap_row_fajr, R.id.ap_lbl_fajr, R.id.ap_time_fajr), schedule.fajr),
            Triple(PrayerName.SUNRISE, Triple(R.id.ap_row_sunrise, R.id.ap_lbl_sunrise, R.id.ap_time_sunrise), schedule.sunrise),
            Triple(PrayerName.DHUHR, Triple(R.id.ap_row_dhuhr, R.id.ap_lbl_dhuhr, R.id.ap_time_dhuhr), schedule.dhuhr),
            Triple(PrayerName.ASR, Triple(R.id.ap_row_asr, R.id.ap_lbl_asr, R.id.ap_time_asr), schedule.asr),
            Triple(PrayerName.MAGHRIB, Triple(R.id.ap_row_maghrib, R.id.ap_lbl_maghrib, R.id.ap_time_maghrib), schedule.maghrib),
            Triple(PrayerName.ISHA, Triple(R.id.ap_row_isha, R.id.ap_lbl_isha, R.id.ap_time_isha), schedule.isha)
        )

        for ((prayer, ids, time) in primarySlots) {
            val (rowId, lblId, timeId) = ids
            val isNext = active.nextPrayerName == prayer
            val isPassed = !isNext && !time.isAfter(now)
            views.setInt(rowId, "setBackgroundResource", if (isNext) R.drawable.widget_pill_active else 0)
            views.setTextViewText(lblId, prayer.localizedName(lang))
            val color = when {
                isNext -> 0xFFFFFFFF.toInt()
                isPassed -> 0x70EDEDED.toInt()
                else -> 0xFFEDEDED.toInt()
            }
            views.setTextColor(lblId, color)
            views.setTextViewText(
                timeId,
                SakinahLocalization.formatTime(time, settings.use24HourFormat, lang, arNums)
            )
            views.setTextColor(timeId, color)
        }

        // Supererogatory column (Sunnah header + Dhuha, First Third, Midnight, Qiyam, Witr)
        views.setTextViewText(R.id.ap_sunnah_header, if (lang == AppLanguage.ARABIC) "النوافل" else "Sunnah")

        views.setTextViewText(R.id.ap_lbl_duha, strings.duhaRowTitle)
        views.setTextViewText(
            R.id.ap_time_duha,
            "≈ ${SakinahLocalization.formatTime(schedule.duhaStart, settings.use24HourFormat, lang, arNums)}"
        )

        views.setTextViewText(R.id.ap_lbl_first_third, strings.firstThirdRowTitle)
        views.setTextViewText(
            R.id.ap_time_first_third,
            "≈ ${SakinahLocalization.formatTime(schedule.firstThirdOfNight, settings.use24HourFormat, lang, arNums)}"
        )

        views.setTextViewText(R.id.ap_lbl_midnight, strings.midnightRowTitle)
        views.setTextViewText(
            R.id.ap_time_midnight,
            "≈ ${SakinahLocalization.formatTime(schedule.islamicMidnight, settings.use24HourFormat, lang, arNums)}"
        )

        views.setTextViewText(R.id.ap_lbl_qiyam, strings.qiyamRowTitle)
        views.setTextViewText(
            R.id.ap_time_qiyam,
            "≈ ${SakinahLocalization.formatTime(schedule.lastThirdOfNight, settings.use24HourFormat, lang, arNums)}"
        )

        val witrStart = SakinahLocalization.formatTime(schedule.isha.plusMinutes(30), settings.use24HourFormat, lang, arNums)
        val witrEnd = SakinahLocalization.formatTime(schedule.nextDayFajr, settings.use24HourFormat, lang, arNums)
        views.setTextViewText(R.id.ap_lbl_witr, strings.witrRowTitle)
        views.setTextViewText(R.id.ap_time_witr, "≈ $witrStart – $witrEnd")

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
        val lang = settings.language
        val isAr = lang == AppLanguage.ARABIC

        views.setTextViewText(R.id.dua_eyebrow, if (isAr) "دعاء اليوم" else "Daily Dua")
        views.setTextViewText(R.id.dua_app_tag, if (isAr) "سكينة" else "Sakinah")
        views.setTextViewText(R.id.dua_arabic_text, dua.arabicText)
        views.setTextViewText(R.id.dua_source, dua.localizedSource(lang))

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

        val lang = settings.language
        val arNums = settings.useArabicNumerals
        val isAr = lang == AppLanguage.ARABIC
        val qStrings = QuranLocalization.strings(lang)
        fun dig(s: String): String = SakinahLocalization.digits(s, lang, arNums)

        views.setTextViewText(R.id.qr_eyebrow, if (isAr) "الختمة" else "Khatmah")

        if (progress.khatmahActive) {
            val goalReached = progress.isTodayWirdGoalReached
            val badgeText = if (goalReached) {
                if (isAr) "اكتمل الورد" else "Goal Complete"
            } else {
                dig("${progress.todayWirdCompletedCount}/${progress.todayWirdTotalPages}")
            }
            views.setViewVisibility(R.id.qr_page_badge, View.VISIBLE)
            views.setTextViewText(R.id.qr_page_badge, badgeText)

            val pagesRange = dig(
                if (isAr) "صفحات ${progress.todayWirdStartPage}–${progress.todayWirdEndPage}"
                else "Pages ${progress.todayWirdStartPage}–${progress.todayWirdEndPage}"
            )
            views.setTextViewText(R.id.qr_surah_name, pagesRange)

            val daysLeft = progress.khatmahDaysLeft
            val daysLeftText = when {
                daysLeft <= 0 -> if (isAr) "اليوم الأخير" else "Final day"
                daysLeft == 1 -> if (isAr) "متبقي يوم واحد" else "1 day left"
                else -> if (isAr) "متبقي $daysLeft يوماً" else "$daysLeft days left"
            }
            val paceText = when {
                progress.khatmahPagesAhead > 0 -> {
                    val n = progress.khatmahPagesAhead
                    if (isAr) "متقدم بـ $n صفحة" else "Ahead by $n ${if (n == 1) "page" else "pages"}"
                }
                progress.khatmahPagesBehindPrior > 0 -> {
                    val behind = progress.khatmahPagesBehindPrior
                    val toTarget = progress.khatmahPagesToDailyTarget
                    if (isAr) "متأخر بـ $behind · متبقي $toTarget للهدف"
                    else "Behind by $behind · $toTarget to target"
                }
                progress.khatmahPagesToDailyTarget == 0 -> {
                    if (isAr) "على المسار اليومي" else "On target"
                }
                else -> {
                    val toTarget = progress.khatmahPagesToDailyTarget
                    if (isAr) "متبقي $toTarget صفحة لورد اليوم"
                    else "$toTarget ${if (toTarget == 1) "page" else "pages"} to target"
                }
            }
            views.setTextViewText(R.id.qr_subtitle, dig("$daysLeftText · $paceText"))

            val done = progress.khatmahCompletedPages.size.coerceIn(0, 604)
            views.setViewVisibility(R.id.qr_progress_section, View.VISIBLE)
            views.setTextViewText(R.id.qr_progress_label, qStrings.quranKhatmahProgressLabel)
            views.setTextViewText(R.id.qr_progress_value, dig("$done / 604"))
            views.setProgressBar(R.id.qr_progress_bar, 604, done, false)
        } else {
            views.setViewVisibility(R.id.qr_page_badge, View.GONE)
            views.setTextViewText(R.id.qr_surah_name, if (isAr) "ابدأ ختمة" else "Start a Khatmah")
            views.setTextViewText(
                R.id.qr_subtitle,
                if (isAr) "اضغط لتحديد خطة الختمة اليومية" else "Tap to set your daily Quran goal"
            )
            views.setViewVisibility(R.id.qr_progress_section, View.GONE)
        }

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

        views.setTextViewText(R.id.ts_title, if (isAr) "التسبيح" else "Tasbeeh")
        views.setTextViewText(R.id.ts_phrase, tasbeehPhrases[phraseIdx])
        views.setTextViewText(R.id.ts_count, dig(count.toString()))
        views.setTextViewText(R.id.ts_target, dig("$count / 33"))

        // Tap title to open full Tasbeeh screen; tap main counter area to increment +1; tap reset icon to zero
        views.setOnClickPendingIntent(R.id.ts_title, launchAppPendingIntent(context, DEST_TASBEEH, 8500 + appWidgetId))
        views.setOnClickPendingIntent(R.id.ts_tap_area, tasbeehActionPendingIntent(context, ACTION_TASBEEH_INCREMENT, 8600 + appWidgetId))
        views.setOnClickPendingIntent(R.id.ts_reset_btn, tasbeehActionPendingIntent(context, ACTION_TASBEEH_RESET, 8700 + appWidgetId))

        manager.updateAppWidget(appWidgetId, views)
    }

    fun scheduleNextWidgetRefresh(context: Context, settings: UserSettings) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val now = ZonedDateTime.now(settings.selectedLocation.zone)
        val schedule = calculateTodaySchedule(now, settings)
        val active = PrayerTimeCalculator.calculateActivePrayer(now, schedule)

        val nextPrayerTrigger = active.nextPrayerTime.plusSeconds(2).toInstant().toEpochMilli()
        val nextMidnightTrigger = now.toLocalDate().plusDays(1)
            .atStartOfDay(settings.selectedLocation.zone)
            .plusSeconds(5)
            .toInstant()
            .toEpochMilli()

        val triggerAt = minOf(nextPrayerTrigger, nextMidnightTrigger)
            .coerceAtLeast(System.currentTimeMillis() + 30_000L)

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
