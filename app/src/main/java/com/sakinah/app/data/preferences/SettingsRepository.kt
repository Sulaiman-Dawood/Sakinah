package com.sakinah.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sakinah.app.domain.model.AlarmPreferences
import com.sakinah.app.domain.model.AsrMethod
import com.sakinah.app.domain.model.CalculationMethod
import com.sakinah.app.domain.model.HighLatitudeRule
import com.sakinah.app.domain.model.IqamahDurations
import com.sakinah.app.domain.model.NotificationTone
import com.sakinah.app.domain.model.PrayerLocation
import com.sakinah.app.domain.model.PrayerMinuteOffsets
import com.sakinah.app.domain.model.PrayerName
import com.sakinah.app.domain.model.TimeFormatPreference
import com.sakinah.app.domain.model.UserSettings
import com.sakinah.app.domain.model.WidgetStyle
import com.sakinah.app.domain.prayer.DefaultCities
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.sakinahDataStore: DataStore<Preferences> by preferencesDataStore(name = "sakinah_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val SELECTED_LOCATION = stringPreferencesKey("selected_location_json")
        val SAVED_LOCATIONS = stringPreferencesKey("saved_locations_json")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val AUTO_CALC_METHOD = booleanPreferencesKey("auto_calc_method")
        val CALCULATION_METHOD = stringPreferencesKey("calculation_method")
        val SHOW_ISNA_COMPARISON = booleanPreferencesKey("show_isna_comparison")
        val ASR_METHOD = stringPreferencesKey("asr_method")
        val HIGH_LATITUDE_RULE = stringPreferencesKey("high_latitude_rule")
        val DAYLIGHT_SAVING = booleanPreferencesKey("daylight_saving")
        val USE_24_HOUR = booleanPreferencesKey("use_24_hour")
        val TIME_FORMAT_PREF = stringPreferencesKey("time_format_preference")
        val SHOW_HIJRI_DATE = booleanPreferencesKey("show_hijri_date")
        val HIJRI_DAY_OFFSET = intPreferencesKey("hijri_day_offset")
        val USE_ARABIC_NUMERALS = booleanPreferencesKey("use_arabic_numerals")
        val SHOW_TOMORROW_PRAYERS = booleanPreferencesKey("show_tomorrow_prayers")
        val SHOW_SUPEREROGATORY = booleanPreferencesKey("show_supererogatory")
        val AUTO_LOCATION = booleanPreferencesKey("auto_location")
        val NOTIFICATION_TONE = stringPreferencesKey("notification_tone")
        val SELECTED_MUEZZIN = stringPreferencesKey("selected_muezzin")
        val MINUTE_OFFSETS_JSON = stringPreferencesKey("minute_offsets_json")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val ENABLED_PRAYER_ALERTS = stringSetPreferencesKey("enabled_prayer_alerts")
        val ALARM_PREFS_JSON = stringPreferencesKey("alarm_prefs_json")
        val WIDGET_STYLE = stringPreferencesKey("widget_style")
        val IQAMAH_TIMER_ENABLED = booleanPreferencesKey("iqamah_timer_enabled")
        val IQAMAH_DURATIONS_JSON = stringPreferencesKey("iqamah_durations_json")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val PERSISTENT_NOTIFICATION_ENABLED = booleanPreferencesKey("persistent_notification_enabled")
    }

    val settingsFlow: Flow<UserSettings> = context.sakinahDataStore.data
        .catch { e -> if (e is java.io.IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw e }
        .map { prefs ->
        val savedLocations = prefs[Keys.SAVED_LOCATIONS]
            ?.let(::decodeLocations)
            ?: emptyList()

        val selectedLocation = prefs[Keys.SELECTED_LOCATION]
            ?.let(::decodeLocation)
            ?: savedLocations.firstOrNull()
            ?: DefaultCities.fallbackLocation

        val language = prefs[Keys.APP_LANGUAGE]
            ?.let { runCatching { com.sakinah.app.domain.model.AppLanguage.valueOf(it) }.getOrNull() }
            ?: com.sakinah.app.domain.model.AppLanguage.ENGLISH

        val autoCalcMethod = prefs[Keys.AUTO_CALC_METHOD] ?: true

        val calcMethod = prefs[Keys.CALCULATION_METHOD]
            ?.let { runCatching { CalculationMethod.valueOf(it) }.getOrNull() }
            ?: DefaultCities.recommendedMethodFor(selectedLocation)

        val asrMethod = prefs[Keys.ASR_METHOD]
            ?.let { runCatching { AsrMethod.valueOf(it) }.getOrNull() }
            ?: AsrMethod.STANDARD

        val highLatRule = prefs[Keys.HIGH_LATITUDE_RULE]
            ?.let { runCatching { HighLatitudeRule.valueOf(it) }.getOrNull() }
            ?: HighLatitudeRule.ANGLE_BASED

        val tone = prefs[Keys.NOTIFICATION_TONE]
            ?.let { runCatching { NotificationTone.valueOf(it) }.getOrNull() }
            ?: NotificationTone.SAKINAH_CHIME

        val muezzin = prefs[Keys.SELECTED_MUEZZIN]
            ?.let { runCatching { com.sakinah.app.domain.model.Muezzin.valueOf(it) }.getOrNull() }
            ?: com.sakinah.app.domain.model.Muezzin.MAKKAH_ALI_MULLA

        val minuteOffsets = prefs[Keys.MINUTE_OFFSETS_JSON]
            ?.let(::decodeMinuteOffsets)
            ?: PrayerMinuteOffsets()

        val enabledAlerts = prefs[Keys.ENABLED_PRAYER_ALERTS]
            ?.mapNotNull { runCatching { PrayerName.valueOf(it) }.getOrNull() }
            ?.toSet()
            ?: setOf(
                PrayerName.FAJR,
                PrayerName.DHUHR,
                PrayerName.ASR,
                PrayerName.MAGHRIB,
                PrayerName.ISHA
            )

        val alarmPrefs = prefs[Keys.ALARM_PREFS_JSON]
            ?.let(::decodeAlarmPreferences)
            ?: AlarmPreferences()

        val widgetStyle = prefs[Keys.WIDGET_STYLE]
            ?.let { runCatching { WidgetStyle.valueOf(it) }.getOrNull() }
            ?: WidgetStyle.FROSTED_GLASS

        val iqamahDurations = prefs[Keys.IQAMAH_DURATIONS_JSON]
            ?.let(::decodeIqamahDurations)
            ?: IqamahDurations()

        val timeFormatPref = prefs[Keys.TIME_FORMAT_PREF]
            ?.let { runCatching { TimeFormatPreference.valueOf(it) }.getOrNull() }
            ?: prefs[Keys.USE_24_HOUR]?.let { is24 ->
                if (is24) TimeFormatPreference.TWENTY_FOUR_HOUR else TimeFormatPreference.TWELVE_HOUR
            }
            ?: TimeFormatPreference.SYSTEM_DEFAULT

        val resolvedUse24Hour = when (timeFormatPref) {
            TimeFormatPreference.SYSTEM_DEFAULT -> android.text.format.DateFormat.is24HourFormat(context)
            TimeFormatPreference.TWELVE_HOUR -> false
            TimeFormatPreference.TWENTY_FOUR_HOUR -> true
        }

        UserSettings(
            selectedLocation = selectedLocation,
            savedLocations = savedLocations,
            language = language,
            autoCalculationMethod = autoCalcMethod,
            calculationMethod = if (autoCalcMethod) DefaultCities.recommendedMethodFor(selectedLocation) else calcMethod,
            showIsnaComparison = prefs[Keys.SHOW_ISNA_COMPARISON] ?: false,
            asrMethod = asrMethod,
            highLatitudeRule = highLatRule,
            daylightSavingEnabled = prefs[Keys.DAYLIGHT_SAVING] ?: false,
            timeFormatPreference = timeFormatPref,
            use24HourFormat = resolvedUse24Hour,
            showHijriDate = true,
            hijriDayOffset = (prefs[Keys.HIJRI_DAY_OFFSET] ?: 0).coerceIn(-2, 2),
            useArabicNumerals = prefs[Keys.USE_ARABIC_NUMERALS] ?: false,
            showTomorrowPrayers = prefs[Keys.SHOW_TOMORROW_PRAYERS] ?: true,
            showSupererogatoryPrayers = prefs[Keys.SHOW_SUPEREROGATORY] ?: false,
            autoLocationEnabled = prefs[Keys.AUTO_LOCATION] ?: true,
            notificationTone = tone,
            selectedMuezzin = muezzin,
            minuteOffsets = minuteOffsets,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            enabledPrayerAlerts = enabledAlerts,
            alarmPreferences = alarmPrefs,
            widgetStyle = widgetStyle,
            iqamahTimerEnabled = prefs[Keys.IQAMAH_TIMER_ENABLED] ?: false,
            iqamahDurations = iqamahDurations,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            persistentNotificationEnabled = prefs[Keys.PERSISTENT_NOTIFICATION_ENABLED]
                ?: com.sakinah.app.data.notification.PersistentPrayerService.isIgnoringBatteryOptimizations(context)
        )
    }

    suspend fun selectLocation(location: PrayerLocation, autoRecommendMethod: Boolean = false) {
        context.sakinahDataStore.edit { prefs ->
            prefs[Keys.SELECTED_LOCATION] = encodeLocation(location).toString()
            prefs.remove(Keys.SAVED_LOCATIONS)

            val isAuto = prefs[Keys.AUTO_CALC_METHOD] ?: true
            if (autoRecommendMethod || isAuto) {
                prefs[Keys.CALCULATION_METHOD] = DefaultCities.recommendedMethodFor(location).name
            }
        }
    }

    suspend fun removeSavedLocation(locationId: String) {
        context.sakinahDataStore.edit { prefs ->
            val currentSaved = prefs[Keys.SAVED_LOCATIONS]
                ?.let(::decodeLocations)
                ?.filterNot { it.id == locationId }
                ?: return@edit

            prefs[Keys.SAVED_LOCATIONS] = encodeLocations(currentSaved).toString()

            val selected = prefs[Keys.SELECTED_LOCATION]?.let(::decodeLocation)
            if (selected?.id == locationId) {
                val next = currentSaved.firstOrNull() ?: DefaultCities.fallbackLocation
                prefs[Keys.SELECTED_LOCATION] = encodeLocation(next).toString()
            }
        }
    }

    suspend fun setAutoCalculationMethod(enabled: Boolean, currentLocation: PrayerLocation) {
        context.sakinahDataStore.edit { prefs ->
            prefs[Keys.AUTO_CALC_METHOD] = enabled
            if (enabled) {
                prefs[Keys.CALCULATION_METHOD] = DefaultCities.recommendedMethodFor(currentLocation).name
            }
        }
    }

    suspend fun setCalculationMethod(method: CalculationMethod) {
        context.sakinahDataStore.edit { prefs ->
            prefs[Keys.AUTO_CALC_METHOD] = false
            prefs[Keys.CALCULATION_METHOD] = method.name
        }
    }

    suspend fun setShowIsnaComparison(enabled: Boolean) {
        context.sakinahDataStore.edit { it[Keys.SHOW_ISNA_COMPARISON] = enabled }
    }

    suspend fun setAsrMethod(method: AsrMethod) {
        context.sakinahDataStore.edit { it[Keys.ASR_METHOD] = method.name }
    }

    suspend fun setHighLatitudeRule(rule: HighLatitudeRule) {
        context.sakinahDataStore.edit { it[Keys.HIGH_LATITUDE_RULE] = rule.name }
    }

    suspend fun setDaylightSavingEnabled(enabled: Boolean) {
        context.sakinahDataStore.edit { it[Keys.DAYLIGHT_SAVING] = enabled }
    }

    suspend fun resetPrayerAdjustmentDefaults(currentLocation: PrayerLocation) {
        context.sakinahDataStore.edit { prefs ->
            prefs[Keys.AUTO_CALC_METHOD] = true
            prefs[Keys.CALCULATION_METHOD] = DefaultCities.recommendedMethodFor(currentLocation).name
            prefs[Keys.SHOW_ISNA_COMPARISON] = false
            prefs[Keys.ASR_METHOD] = AsrMethod.STANDARD.name
            prefs[Keys.HIGH_LATITUDE_RULE] = HighLatitudeRule.ANGLE_BASED.name
            prefs[Keys.DAYLIGHT_SAVING] = false
            prefs[Keys.MINUTE_OFFSETS_JSON] = encodeMinuteOffsets(PrayerMinuteOffsets()).toString()
        }
    }

    suspend fun setUse24HourFormat(enabled: Boolean) {
        context.sakinahDataStore.edit { it[Keys.USE_24_HOUR] = enabled }
    }

    suspend fun setShowHijriDate(enabled: Boolean) {
        context.sakinahDataStore.edit { it[Keys.SHOW_HIJRI_DATE] = enabled }
    }

    suspend fun setHijriDayOffset(offset: Int) {
        context.sakinahDataStore.edit { it[Keys.HIJRI_DAY_OFFSET] = offset.coerceIn(-2, 2) }
    }

    suspend fun setUseArabicNumerals(enabled: Boolean) {
        context.sakinahDataStore.edit { it[Keys.USE_ARABIC_NUMERALS] = enabled }
    }

    suspend fun setLanguage(language: com.sakinah.app.domain.model.AppLanguage) {
        context.sakinahDataStore.edit { it[Keys.APP_LANGUAGE] = language.name }
    }

    suspend fun setShowTomorrowPrayers(enabled: Boolean) {
        context.sakinahDataStore.edit { it[Keys.SHOW_TOMORROW_PRAYERS] = enabled }
    }

    suspend fun setShowSupererogatoryPrayers(enabled: Boolean) {
        context.sakinahDataStore.edit { it[Keys.SHOW_SUPEREROGATORY] = enabled }
    }

    suspend fun setAutoLocationEnabled(enabled: Boolean) {
        context.sakinahDataStore.edit { it[Keys.AUTO_LOCATION] = enabled }
    }

    suspend fun setNotificationTone(tone: NotificationTone) {
        context.sakinahDataStore.edit { it[Keys.NOTIFICATION_TONE] = tone.name }
    }

    suspend fun setSelectedMuezzin(muezzin: com.sakinah.app.domain.model.Muezzin) {
        context.sakinahDataStore.edit { it[Keys.SELECTED_MUEZZIN] = muezzin.name }
    }

    suspend fun setPrayerMinuteOffset(prayer: PrayerName, minutes: Int) {
        context.sakinahDataStore.edit { prefs ->
            val current = prefs[Keys.MINUTE_OFFSETS_JSON]?.let(::decodeMinuteOffsets) ?: PrayerMinuteOffsets()
            val updated = current.withOffset(prayer, minutes)
            prefs[Keys.MINUTE_OFFSETS_JSON] = encodeMinuteOffsets(updated).toString()
        }
    }

    suspend fun resetPrayerMinuteOffsets() {
        context.sakinahDataStore.edit { prefs ->
            prefs[Keys.MINUTE_OFFSETS_JSON] = encodeMinuteOffsets(PrayerMinuteOffsets()).toString()
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.sakinahDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun togglePrayerAlert(prayerName: PrayerName) {
        context.sakinahDataStore.edit { prefs ->
            val current = prefs[Keys.ENABLED_PRAYER_ALERTS]
                ?.toMutableSet()
                ?: mutableSetOf(
                    PrayerName.FAJR.name,
                    PrayerName.DHUHR.name,
                    PrayerName.ASR.name,
                    PrayerName.MAGHRIB.name,
                    PrayerName.ISHA.name
                )
            if (prayerName.name in current) {
                current.remove(prayerName.name)
            } else {
                current.add(prayerName.name)
            }
            prefs[Keys.ENABLED_PRAYER_ALERTS] = current
        }
    }

    suspend fun updateAlarmPreferences(transform: (AlarmPreferences) -> AlarmPreferences) {
        context.sakinahDataStore.edit { prefs ->
            val current = prefs[Keys.ALARM_PREFS_JSON]?.let(::decodeAlarmPreferences) ?: AlarmPreferences()
            val updated = transform(current)
            prefs[Keys.ALARM_PREFS_JSON] = encodeAlarmPreferences(updated).toString()
        }
    }

    suspend fun setWidgetStyle(style: WidgetStyle) {
        context.sakinahDataStore.edit { it[Keys.WIDGET_STYLE] = style.name }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.sakinahDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setPersistentNotificationEnabled(enabled: Boolean) {
        context.sakinahDataStore.edit { it[Keys.PERSISTENT_NOTIFICATION_ENABLED] = enabled }
    }

    /**
     * Turns on the persistent notification by default once unrestricted battery usage is active,
     * without overriding an explicit user toggle.
     */
    suspend fun enablePersistentNotificationByDefaultIfUnrestricted() {
        if (!com.sakinah.app.data.notification.PersistentPrayerService.isIgnoringBatteryOptimizations(context)) {
            return
        }
        context.sakinahDataStore.edit { prefs ->
            if (prefs[Keys.PERSISTENT_NOTIFICATION_ENABLED] == null) {
                prefs[Keys.PERSISTENT_NOTIFICATION_ENABLED] = true
            }
        }
    }

    private fun encodeLocation(location: PrayerLocation): JSONObject = JSONObject().apply {
        put("id", location.id)
        put("name", location.name)
        put("country", location.country)
        put("latitude", location.latitude)
        put("longitude", location.longitude)
        put("zoneId", location.zoneId)
        put("isCurrentGps", location.isCurrentGps)
    }

    private fun encodeLocations(locations: List<PrayerLocation>): JSONArray = JSONArray().apply {
        locations.forEach { put(encodeLocation(it)) }
    }

    private fun decodeLocation(raw: String): PrayerLocation? = runCatching {
        val obj = JSONObject(raw)
        PrayerLocation(
            id = obj.getString("id"),
            name = obj.getString("name"),
            country = obj.optString("country", ""),
            latitude = obj.getDouble("latitude"),
            longitude = obj.getDouble("longitude"),
            zoneId = obj.getString("zoneId"),
            isCurrentGps = obj.optBoolean("isCurrentGps", false)
        )
    }.getOrNull()

    private fun decodeLocations(raw: String): List<PrayerLocation> = runCatching {
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                decodeLocation(array.getJSONObject(i).toString())?.let(::add)
            }
        }
    }.getOrDefault(emptyList())

    private fun encodeMinuteOffsets(offsets: PrayerMinuteOffsets): JSONObject = JSONObject().apply {
        put("fajr", offsets.fajr)
        put("sunrise", offsets.sunrise)
        put("dhuhr", offsets.dhuhr)
        put("asr", offsets.asr)
        put("maghrib", offsets.maghrib)
        put("isha", offsets.isha)
    }

    private fun decodeMinuteOffsets(raw: String): PrayerMinuteOffsets = runCatching {
        val obj = JSONObject(raw)
        PrayerMinuteOffsets(
            fajr = obj.optInt("fajr", 0),
            sunrise = obj.optInt("sunrise", 0),
            dhuhr = obj.optInt("dhuhr", 0),
            asr = obj.optInt("asr", 0),
            maghrib = obj.optInt("maghrib", 0),
            isha = obj.optInt("isha", 0)
        )
    }.getOrDefault(PrayerMinuteOffsets())

    suspend fun setTimeFormatPreference(preference: TimeFormatPreference) {
        context.sakinahDataStore.edit { prefs ->
            prefs[Keys.TIME_FORMAT_PREF] = preference.name
        }
    }

    suspend fun setIqamahTimerEnabled(enabled: Boolean) {
        context.sakinahDataStore.edit { prefs ->
            prefs[Keys.IQAMAH_TIMER_ENABLED] = enabled
        }
    }

    suspend fun updateIqamahDuration(prayer: PrayerName, minutes: Int) {
        context.sakinahDataStore.edit { prefs ->
            val current = prefs[Keys.IQAMAH_DURATIONS_JSON]
                ?.let(::decodeIqamahDurations)
                ?: IqamahDurations()
            val updated = current.withMinutes(prayer, minutes)
            prefs[Keys.IQAMAH_DURATIONS_JSON] = encodeIqamahDurations(updated).toString()
        }
    }

    private fun encodeIqamahDurations(durations: IqamahDurations): JSONObject = JSONObject().apply {
        put("fajr", durations.fajr)
        put("dhuhr", durations.dhuhr)
        put("asr", durations.asr)
        put("maghrib", durations.maghrib)
        put("isha", durations.isha)
    }

    private fun decodeIqamahDurations(raw: String): IqamahDurations = runCatching {
        val obj = JSONObject(raw)
        IqamahDurations(
            fajr = obj.optInt("fajr", 20).coerceIn(0, 60),
            dhuhr = obj.optInt("dhuhr", 15).coerceIn(0, 60),
            asr = obj.optInt("asr", 15).coerceIn(0, 60),
            maghrib = obj.optInt("maghrib", 10).coerceIn(0, 60),
            isha = obj.optInt("isha", 15).coerceIn(0, 60)
        )
    }.getOrDefault(IqamahDurations())

    private fun encodeAlarmPreferences(prefs: AlarmPreferences): JSONObject = JSONObject().apply {
        val leads = JSONObject()
        prefs.leadMinutes.forEach { (prayer, mins) -> leads.put(prayer.name, mins) }
        put("leadMinutes", leads)

        val configs = JSONObject()
        PrayerName.entries.forEach { prayer ->
            val cfg = prefs.configFor(prayer)
            configs.put(prayer.name, JSONObject().apply {
                put("atTime", cfg.atTimeEnabled)
                put("before", cfg.beforeEnabled)
                put("beforeMin", cfg.beforeMinutes)
                put("sound", cfg.sound.name)
            })
        }
        put("prayerConfigs", configs)

        put("fajrSunriseScheduleEnabled", prefs.fajrSunriseScheduleEnabled)
        put("qiyamEnabled", prefs.qiyamEnabled)
        put("shuruqEnabled", prefs.shuruqEnabled)
        put("dhuhaEnabled", prefs.dhuhaEnabled)
        put("dhuhaHour", prefs.dhuhaHour)
        put("dhuhaMinute", prefs.dhuhaMinute)
        put("witrEnabled", prefs.witrEnabled)
        put("witrHour", prefs.witrHour)
        put("witrMinute", prefs.witrMinute)
        put("fridayLastHourEnabled", prefs.fridayLastHourEnabled)
        put("jumuahEnabled", prefs.jumuahEnabled)
        put("suhoorEnabled", prefs.suhoorEnabled)
        put("suhoorLeadMinutes", prefs.suhoorLeadMinutes)
        put("iftarEnabled", prefs.iftarEnabled)
        put("arafahEnabled", prefs.arafahEnabled)
        put("monThuFastingEnabled", prefs.monThuFastingEnabled)
        put("whiteDaysFastingEnabled", prefs.whiteDaysFastingEnabled)
        put("khatmahReminderEnabled", prefs.khatmahReminderEnabled)
        put("khatmahReminderHour", prefs.khatmahReminderHour)
        put("khatmahReminderMinute", prefs.khatmahReminderMinute)
        put("khatmahFollowUpEnabled", prefs.khatmahFollowUpEnabled)
        put("khatmahFollowUpHour", prefs.khatmahFollowUpHour)
        put("khatmahFollowUpMinute", prefs.khatmahFollowUpMinute)
        put("kahfEnabled", prefs.kahfEnabled)
        put("kahfHour", prefs.kahfHour)
        put("kahfMinute", prefs.kahfMinute)
        put("mulkEnabled", prefs.mulkEnabled)
        put("mulkHour", prefs.mulkHour)
        put("mulkMinute", prefs.mulkMinute)
        put("baqarahEnabled", prefs.baqarahEnabled)
        put("baqarahHour", prefs.baqarahHour)
        put("baqarahMinute", prefs.baqarahMinute)
        put("morningAthkarEnabled", prefs.morningAthkarEnabled)
        put("morningAthkarHour", prefs.morningAthkarHour)
        put("morningAthkarMinute", prefs.morningAthkarMinute)
        put("eveningAthkarEnabled", prefs.eveningAthkarEnabled)
        put("eveningAthkarHour", prefs.eveningAthkarHour)
        put("eveningAthkarMinute", prefs.eveningAthkarMinute)
        put("sleepAthkarEnabled", prefs.sleepAthkarEnabled)
        put("sleepAthkarHour", prefs.sleepAthkarHour)
        put("sleepAthkarMinute", prefs.sleepAthkarMinute)
        put("salawatEnabled", prefs.salawatEnabled)
        put("shortAthkarEnabled", prefs.shortAthkarEnabled)
        put("shortAthkarDailyCount", prefs.shortAthkarDailyCount)
        put("appUpdatesEnabled", prefs.appUpdatesEnabled)
        put("silentDuringPrayerEnabled", prefs.silentDuringPrayerEnabled)
        put("silentDurationMinutes", prefs.silentDurationMinutes)
        val silentArr = JSONArray()
        prefs.silentPrayers.forEach { silentArr.put(it.name) }
        put("silentPrayers", silentArr)
    }

    private fun decodeAlarmPreferences(raw: String): AlarmPreferences = runCatching {
        val obj = JSONObject(raw)
        val leadsObj = obj.optJSONObject("leadMinutes")
        val leads = mutableMapOf<PrayerName, Int>()
        listOf(PrayerName.FAJR, PrayerName.DHUHR, PrayerName.ASR, PrayerName.MAGHRIB, PrayerName.ISHA).forEach { p ->
            leads[p] = leadsObj?.optInt(p.name, 0) ?: 0
        }
        val configsObj = obj.optJSONObject("prayerConfigs")
        val configs = mutableMapOf<PrayerName, com.sakinah.app.domain.model.PrayerNotificationConfig>()
        PrayerName.entries.forEach { p ->
            val defaultAtTime = p != PrayerName.SUNRISE
            val item = configsObj?.optJSONObject(p.name)
            if (item != null) {
                val sound = runCatching {
                    com.sakinah.app.domain.model.PrayerAlertSound.valueOf(item.optString("sound", "SYSTEM_DEFAULT"))
                }.getOrDefault(com.sakinah.app.domain.model.PrayerAlertSound.SYSTEM_DEFAULT)
                configs[p] = com.sakinah.app.domain.model.PrayerNotificationConfig(
                    atTimeEnabled = item.optBoolean("atTime", defaultAtTime),
                    beforeEnabled = item.optBoolean("before", false),
                    beforeMinutes = item.optInt("beforeMin", 10).coerceIn(5, 60),
                    sound = sound
                )
            } else {
                configs[p] = com.sakinah.app.domain.model.PrayerNotificationConfig(atTimeEnabled = defaultAtTime)
            }
        }
        AlarmPreferences(
            leadMinutes = leads,
            prayerConfigs = configs,
            fajrSunriseScheduleEnabled = obj.optBoolean("fajrSunriseScheduleEnabled", false),
            qiyamEnabled = obj.optBoolean("qiyamEnabled", false),
            shuruqEnabled = obj.optBoolean("shuruqEnabled", false),
            dhuhaEnabled = obj.optBoolean("dhuhaEnabled", false),
            dhuhaHour = obj.optInt("dhuhaHour", 9).coerceIn(0, 23),
            dhuhaMinute = obj.optInt("dhuhaMinute", 0).coerceIn(0, 59),
            witrEnabled = obj.optBoolean("witrEnabled", false),
            witrHour = obj.optInt("witrHour", 23).coerceIn(0, 23),
            witrMinute = obj.optInt("witrMinute", 0).coerceIn(0, 59),
            fridayLastHourEnabled = obj.optBoolean("fridayLastHourEnabled", false),
            jumuahEnabled = obj.optBoolean("jumuahEnabled", true),
            suhoorEnabled = obj.optBoolean("suhoorEnabled", false),
            suhoorLeadMinutes = obj.optInt("suhoorLeadMinutes", 45).coerceIn(15, 120),
            iftarEnabled = obj.optBoolean("iftarEnabled", false),
            arafahEnabled = obj.optBoolean("arafahEnabled", false),
            monThuFastingEnabled = obj.optBoolean("monThuFastingEnabled", false),
            whiteDaysFastingEnabled = obj.optBoolean("whiteDaysFastingEnabled", false),
            khatmahReminderEnabled = obj.optBoolean("khatmahReminderEnabled", false),
            khatmahReminderHour = obj.optInt("khatmahReminderHour", 13).coerceIn(0, 23),
            khatmahReminderMinute = obj.optInt("khatmahReminderMinute", 0).coerceIn(0, 59),
            khatmahFollowUpEnabled = obj.optBoolean("khatmahFollowUpEnabled", false),
            khatmahFollowUpHour = obj.optInt("khatmahFollowUpHour", 22).coerceIn(0, 23),
            khatmahFollowUpMinute = obj.optInt("khatmahFollowUpMinute", 0).coerceIn(0, 59),
            kahfEnabled = obj.optBoolean("kahfEnabled", false),
            kahfHour = obj.optInt("kahfHour", 10).coerceIn(0, 23),
            kahfMinute = obj.optInt("kahfMinute", 0).coerceIn(0, 59),
            mulkEnabled = obj.optBoolean("mulkEnabled", false),
            mulkHour = obj.optInt("mulkHour", 22).coerceIn(0, 23),
            mulkMinute = obj.optInt("mulkMinute", 0).coerceIn(0, 59),
            baqarahEnabled = obj.optBoolean("baqarahEnabled", false),
            baqarahHour = obj.optInt("baqarahHour", 20).coerceIn(0, 23),
            baqarahMinute = obj.optInt("baqarahMinute", 0).coerceIn(0, 59),
            morningAthkarEnabled = obj.optBoolean("morningAthkarEnabled", false),
            morningAthkarHour = obj.optInt("morningAthkarHour", 7).coerceIn(0, 23),
            morningAthkarMinute = obj.optInt("morningAthkarMinute", 0).coerceIn(0, 59),
            eveningAthkarEnabled = obj.optBoolean("eveningAthkarEnabled", false),
            eveningAthkarHour = obj.optInt("eveningAthkarHour", 17).coerceIn(0, 23),
            eveningAthkarMinute = obj.optInt("eveningAthkarMinute", 0).coerceIn(0, 59),
            sleepAthkarEnabled = obj.optBoolean("sleepAthkarEnabled", false),
            sleepAthkarHour = obj.optInt("sleepAthkarHour", 22).coerceIn(0, 23),
            sleepAthkarMinute = obj.optInt("sleepAthkarMinute", 30).coerceIn(0, 59),
            salawatEnabled = obj.optBoolean("salawatEnabled", false),
            shortAthkarEnabled = obj.optBoolean("shortAthkarEnabled", false),
            shortAthkarDailyCount = obj.optInt("shortAthkarDailyCount", 3).coerceIn(1, 10),
            appUpdatesEnabled = obj.optBoolean("appUpdatesEnabled", false),
            silentDuringPrayerEnabled = obj.optBoolean("silentDuringPrayerEnabled", false),
            silentDurationMinutes = obj.optInt("silentDurationMinutes", 20).coerceIn(5, 60),
            silentPrayers = obj.optJSONArray("silentPrayers")?.let { arr ->
                buildSet {
                    for (i in 0 until arr.length()) {
                        runCatching { PrayerName.valueOf(arr.optString(i)) }.getOrNull()?.let(::add)
                    }
                }
            } ?: setOf(
                PrayerName.FAJR,
                PrayerName.DHUHR,
                PrayerName.ASR,
                PrayerName.MAGHRIB,
                PrayerName.ISHA
            )
        )
    }.getOrDefault(AlarmPreferences())
}
