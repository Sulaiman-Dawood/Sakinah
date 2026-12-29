package com.sakinah.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sakinah.app.data.location.DeviceLocationProvider
import com.sakinah.app.data.network.SkyConditionService
import com.sakinah.app.data.notification.PrayerNotificationScheduler
import com.sakinah.app.data.preferences.SettingsRepository
import com.sakinah.app.data.sensor.QiblaCompassSensor
import com.sakinah.app.domain.model.ActivePrayerInfo
import com.sakinah.app.domain.model.AsrMethod
import com.sakinah.app.domain.model.CalculationMethod
import com.sakinah.app.domain.model.HighLatitudeRule
import com.sakinah.app.domain.model.NotificationTone
import com.sakinah.app.domain.model.PrayerLocation
import com.sakinah.app.domain.model.PrayerName
import com.sakinah.app.domain.model.PrayerSchedule
import com.sakinah.app.domain.model.QiblaInfo
import com.sakinah.app.domain.model.SkyCondition
import com.sakinah.app.domain.model.SkyMomentState
import com.sakinah.app.domain.model.UserSettings
import com.sakinah.app.domain.prayer.DefaultCities
import com.sakinah.app.domain.prayer.HijriDateFormatter
import com.sakinah.app.domain.prayer.PrayerTimeCalculator
import com.sakinah.app.ui.sky.SkyPalette
import com.sakinah.app.ui.sky.SkyPaletteResolver
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

data class SakinahUiState(
    val settingsLoaded: Boolean = false,
    val settings: UserSettings,
    val now: ZonedDateTime,
    val schedule: PrayerSchedule,
    val isnaSchedule: PrayerSchedule?,
    val tomorrowSchedule: PrayerSchedule,
    val tomorrowIsnaSchedule: PrayerSchedule?,
    val activePrayer: ActivePrayerInfo,
    val hijriDate: HijriDateFormatter.HijriDateInfo,
    val tomorrowHijriDate: HijriDateFormatter.HijriDateInfo,
    val qiblaInfo: QiblaInfo,
    val skyMoment: SkyMomentState,
    val palette: SkyPalette,
    val searchResults: List<PrayerLocation>,
    val isSearchingCities: Boolean,
    val isLocatingGps: Boolean,
    val statusMessage: String?
)

class SakinahViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    private val locationProvider = DeviceLocationProvider(application)
    private val compassSensor = QiblaCompassSensor(application)

    private val clockTick = MutableStateFlow(Instant.now())
    private val coarseClockTick = MutableStateFlow(Instant.now().truncatedTo(ChronoUnit.MINUTES))
    private val liveSkyCondition = MutableStateFlow(SkyCondition.CLEAR)
    private val searchResults = MutableStateFlow<List<PrayerLocation>>(emptyList())
    private val isSearchingCities = MutableStateFlow(false)
    private val isLocatingGps = MutableStateFlow(false)
    private val statusMessage = MutableStateFlow<String?>(null)
    private val _settingsLoaded = MutableStateFlow(false)
    val settingsLoaded: StateFlow<Boolean> = _settingsLoaded

    val compassAvailable: Boolean = compassSensor.isAvailable

    val compassAzimuth: StateFlow<Float?> = compassSensor.azimuthDegreesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private var searchJob: kotlinx.coroutines.Job? = null

    private val initialSettings = UserSettings(
        selectedLocation = DefaultCities.fallbackLocation,
        savedLocations = emptyList()
    )

    private val loadedSettingsFlow: StateFlow<UserSettings?> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val settingsFlow: StateFlow<UserSettings> = loadedSettingsFlow
        .map { it ?: initialSettings }
        .stateIn(viewModelScope, SharingStarted.Eagerly, initialSettings)

    private data class AuxiliaryState(
        val searchResults: List<PrayerLocation>,
        val isSearching: Boolean,
        val isLocatingGps: Boolean,
        val statusMessage: String?
    )

    private val auxFlow = combine(
        searchResults,
        isSearchingCities,
        isLocatingGps,
        statusMessage
    ) { results, searching, locating, status ->
        AuxiliaryState(results, searching, locating, status)
    }

    private data class DailyScheduleCacheKey(
        val todayDate: LocalDate,
        val location: PrayerLocation,
        val calculationMethod: CalculationMethod,
        val asrMethod: AsrMethod,
        val highLatitudeRule: HighLatitudeRule,
        val minuteOffsets: com.sakinah.app.domain.model.PrayerMinuteOffsets,
        val daylightSavingEnabled: Boolean,
        val showIsnaComparison: Boolean,
        val hijriDayOffset: Int
    )

    private data class DailyScheduleCacheValue(
        val schedule: PrayerSchedule,
        val tomorrowSchedule: PrayerSchedule,
        val isnaSchedule: PrayerSchedule?,
        val tomorrowIsnaSchedule: PrayerSchedule?,
        val hijriDate: HijriDateFormatter.HijriDateInfo,
        val tomorrowHijriDate: HijriDateFormatter.HijriDateInfo,
        val qiblaInfo: QiblaInfo
    )

    @Volatile
    private var cachedScheduleKey: DailyScheduleCacheKey? = null

    @Volatile
    private var cachedScheduleValue: DailyScheduleCacheValue? = null

    private fun getOrComputeDailySchedules(
        todayDate: LocalDate,
        settings: UserSettings
    ): DailyScheduleCacheValue {
        val key = DailyScheduleCacheKey(
            todayDate = todayDate,
            location = settings.selectedLocation,
            calculationMethod = settings.calculationMethod,
            asrMethod = settings.asrMethod,
            highLatitudeRule = settings.highLatitudeRule,
            minuteOffsets = settings.minuteOffsets,
            daylightSavingEnabled = settings.daylightSavingEnabled,
            showIsnaComparison = settings.showIsnaComparison,
            hijriDayOffset = settings.hijriDayOffset
        )
        val existing = cachedScheduleValue
        if (cachedScheduleKey == key && existing != null) {
            return existing
        }
        val tomorrowDate = todayDate.plusDays(1)
        val schedule = PrayerTimeCalculator.calculateSchedule(
            date = todayDate,
            location = settings.selectedLocation,
            method = settings.calculationMethod,
            asrMethod = settings.asrMethod,
            highLatitudeRule = settings.highLatitudeRule,
            minuteOffsets = settings.minuteOffsets,
            daylightSavingEnabled = settings.daylightSavingEnabled
        )
        val tomorrowSchedule = PrayerTimeCalculator.calculateSchedule(
            date = tomorrowDate,
            location = settings.selectedLocation,
            method = settings.calculationMethod,
            asrMethod = settings.asrMethod,
            highLatitudeRule = settings.highLatitudeRule,
            minuteOffsets = settings.minuteOffsets,
            daylightSavingEnabled = settings.daylightSavingEnabled
        )
        val isnaSchedule = if (settings.showIsnaComparison && settings.calculationMethod != CalculationMethod.ISNA) {
            PrayerTimeCalculator.calculateSchedule(
                date = todayDate,
                location = settings.selectedLocation,
                method = CalculationMethod.ISNA,
                asrMethod = settings.asrMethod,
                highLatitudeRule = settings.highLatitudeRule,
                minuteOffsets = settings.minuteOffsets,
                daylightSavingEnabled = settings.daylightSavingEnabled
            )
        } else null
        val tomorrowIsnaSchedule = if (settings.showIsnaComparison && settings.calculationMethod != CalculationMethod.ISNA) {
            PrayerTimeCalculator.calculateSchedule(
                date = tomorrowDate,
                location = settings.selectedLocation,
                method = CalculationMethod.ISNA,
                asrMethod = settings.asrMethod,
                highLatitudeRule = settings.highLatitudeRule,
                minuteOffsets = settings.minuteOffsets,
                daylightSavingEnabled = settings.daylightSavingEnabled
            )
        } else null
        val computed = DailyScheduleCacheValue(
            schedule = schedule,
            tomorrowSchedule = tomorrowSchedule,
            isnaSchedule = isnaSchedule,
            tomorrowIsnaSchedule = tomorrowIsnaSchedule,
            hijriDate = HijriDateFormatter.format(todayDate, settings.hijriDayOffset),
            tomorrowHijriDate = HijriDateFormatter.format(tomorrowDate, settings.hijriDayOffset),
            qiblaInfo = PrayerTimeCalculator.calculateQibla(
                settings.selectedLocation.latitude,
                settings.selectedLocation.longitude
            )
        )
        cachedScheduleKey = key
        cachedScheduleValue = computed
        return computed
    }

    /**
     * Isolated 1-second active-prayer / countdown stream so only MinimalPrayerHero
     * (and widget preview countdowns) recompose every second, keeping the rest of the UI tree idle.
     */
    val countdownActivePrayer: StateFlow<ActivePrayerInfo> = combine(
        settingsFlow,
        clockTick
    ) { settings, instant ->
        val now = instant.atZone(settings.selectedLocation.zone)
        val cached = getOrComputeDailySchedules(now.toLocalDate(), settings)
        PrayerTimeCalculator.calculateActivePrayer(now, cached.schedule)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = run {
            val now = Instant.now().atZone(initialSettings.selectedLocation.zone)
            val cached = getOrComputeDailySchedules(now.toLocalDate(), initialSettings)
            PrayerTimeCalculator.calculateActivePrayer(now, cached.schedule)
        }
    )

    val uiState: StateFlow<SakinahUiState> = combine(
        loadedSettingsFlow,
        coarseClockTick,
        liveSkyCondition,
        auxFlow
    ) { loadedSettings, instant, liveSky, aux ->
        buildUiState(
            settingsLoaded = loadedSettings != null,
            settings = loadedSettings ?: initialSettings,
            instant = instant,
            liveSky = liveSky,
            aux = aux
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = buildUiState(
            settingsLoaded = false,
            settings = initialSettings,
            instant = Instant.now(),
            liveSky = SkyCondition.CLEAR,
            aux = AuxiliaryState(emptyList(), false, false, null)
        )
    )

    init {
        viewModelScope.launch {
            while (true) {
                val now = Instant.now()
                clockTick.value = now
                val minute = now.truncatedTo(ChronoUnit.MINUTES)
                if (coarseClockTick.value != minute) {
                    coarseClockTick.value = minute
                }
                delay(1000L)
            }
        }

        // Automatically sync local sky condition (clear / cloudy / rain) in the background
        viewModelScope.launch {
            settingsFlow
                .map { it.selectedLocation.latitude to it.selectedLocation.longitude }
                .distinctUntilChanged()
                .collect { (lat, lon) ->
                    val fetched = SkyConditionService.fetchSkyCondition(lat, lon)
                    if (fetched != null) {
                        liveSkyCondition.value = fetched
                    }
                }
        }

        viewModelScope.launch {
            while (true) {
                delay(15 * 60 * 1000L)
                val loc = settingsFlow.value.selectedLocation
                val fetched = SkyConditionService.fetchSkyCondition(loc.latitude, loc.longitude)
                if (fetched != null) {
                    liveSkyCondition.value = fetched
                }
            }
        }

        // Reschedule all prayer & Sunnah alarms, sync persistent notification, and refresh widgets
        viewModelScope.launch {
            var lastLocalizedKey: String? = null
            settingsRepository.settingsFlow.collect { settings ->
                _settingsLoaded.value = true
                PrayerNotificationScheduler.scheduleForSettings(getApplication(), settings)
                com.sakinah.app.data.notification.PersistentPrayerService.sync(
                    getApplication(),
                    settings.persistentNotificationEnabled
                )
                com.sakinah.app.widget.SakinahWidgetUpdater.updateAllWidgetsAsync(getApplication())

                val loc = settings.selectedLocation
                val isRealLocation = !loc.name.equals("Set Location", ignoreCase = true) &&
                    !loc.name.equals("Current Location", ignoreCase = true) &&
                    !(loc.latitude == 0.0 && loc.longitude == 0.0)
                val locKey = "${loc.latitude}:${loc.longitude}:${settings.language.name}"
                if (isRealLocation &&
                    lastLocalizedKey != locKey &&
                    !locationProvider.matchesLanguageScript(loc.name, settings.language)
                ) {
                    lastLocalizedKey = locKey
                    launch {
                        val localized = locationProvider.localizeLocationName(loc, settings.language)
                        if (localized.name != loc.name || localized.country != loc.country) {
                            settingsRepository.selectLocation(localized, autoRecommendMethod = false)
                        }
                    }
                }
            }
        }
    }

    private fun buildUiState(
        settingsLoaded: Boolean,
        settings: UserSettings,
        instant: Instant,
        liveSky: SkyCondition,
        aux: AuxiliaryState
    ): SakinahUiState {
        val zone = settings.selectedLocation.zone
        val now = instant.atZone(zone)
        val todayDate = now.toLocalDate()
        val cached = getOrComputeDailySchedules(todayDate, settings)

        val activePrayer = PrayerTimeCalculator.calculateActivePrayer(now, cached.schedule)
        val skyMoment = PrayerTimeCalculator.calculateSkyMoment(
            now = now,
            schedule = cached.schedule,
            skyCondition = liveSky
        )
        val palette = SkyPaletteResolver.resolve(skyMoment)

        return SakinahUiState(
            settingsLoaded = settingsLoaded,
            settings = settings,
            now = now,
            schedule = cached.schedule,
            isnaSchedule = cached.isnaSchedule,
            tomorrowSchedule = cached.tomorrowSchedule,
            tomorrowIsnaSchedule = cached.tomorrowIsnaSchedule,
            activePrayer = activePrayer,
            hijriDate = cached.hijriDate,
            tomorrowHijriDate = cached.tomorrowHijriDate,
            qiblaInfo = cached.qiblaInfo,
            skyMoment = skyMoment,
            palette = palette,
            searchResults = aux.searchResults,
            isSearchingCities = aux.isSearching,
            isLocatingGps = aux.isLocatingGps,
            statusMessage = aux.statusMessage
        )
    }

    fun selectLocation(location: PrayerLocation) {
        viewModelScope.launch {
            if (!location.isCurrentGps) {
                settingsRepository.setAutoLocationEnabled(false)
            }
            val needsRealTz = location.zoneId.startsWith("UTC") || location.zoneId.isBlank()
            val resolvedLocation = if (needsRealTz) {
                val exactTz = SkyConditionService.resolveTimezone(location.latitude, location.longitude)
                if (exactTz != null) location.copy(zoneId = exactTz) else location
            } else {
                location
            }
            settingsRepository.selectLocation(resolvedLocation, autoRecommendMethod = false)
        }
    }

    fun removeSavedLocation(locationId: String) {
        viewModelScope.launch {
            settingsRepository.removeSavedLocation(locationId)
        }
    }

    fun searchCities(query: String) {
        searchJob?.cancel()
        if (query.trim().length < 2) {
            searchResults.value = emptyList()
            isSearchingCities.value = false
            return
        }
        searchJob = viewModelScope.launch {
            isSearchingCities.value = true
            val lang = settingsFlow.value.language
            val online = SkyConditionService.searchCities(query, lang)
            searchResults.value = online.ifEmpty {
                com.sakinah.app.data.location.OfflineCityDatabase.search(query, lang)
            }
            isSearchingCities.value = false
        }
    }

    fun detectCurrentLocation(silent: Boolean = false) {
        viewModelScope.launch {
            if (silent && !settingsFlow.value.autoLocationEnabled) return@launch
            if (!silent) isLocatingGps.value = true
            val lang = settingsFlow.value.language
            val previousLocation = settingsFlow.value.selectedLocation
            val detected = locationProvider.getCurrentLocation(lang, fallbackLocation = previousLocation)
            if (!silent) isLocatingGps.value = false
            if (detected != null) {
                settingsRepository.selectLocation(detected, autoRecommendMethod = true)
                if (!silent) {
                    val preciseLabel = com.sakinah.app.ui.theme.SakinahLocalization
                        .formatPreciseLocation(detected.name, detected.country, lang)
                    showTransientMessage(preciseLabel)
                }
            } else if (!silent) {
                showTransientMessage("Could not determine GPS location")
            }
        }
    }

    fun setAutoCalculationMethod(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAutoCalculationMethod(enabled, settingsFlow.value.selectedLocation)
        }
    }

    fun setCalculationMethod(method: CalculationMethod) {
        viewModelScope.launch { settingsRepository.setCalculationMethod(method) }
    }

    fun setShowIsnaComparison(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setShowIsnaComparison(enabled) }
    }

    fun setAsrMethod(method: AsrMethod) {
        viewModelScope.launch { settingsRepository.setAsrMethod(method) }
    }

    fun setHighLatitudeRule(rule: HighLatitudeRule) {
        viewModelScope.launch { settingsRepository.setHighLatitudeRule(rule) }
    }

    fun setDaylightSavingEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setDaylightSavingEnabled(enabled) }
    }

    fun resetPrayerAdjustmentDefaults() {
        viewModelScope.launch {
            settingsRepository.resetPrayerAdjustmentDefaults(settingsFlow.value.selectedLocation)
        }
    }

    fun setUse24HourFormat(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setUse24HourFormat(enabled) }
    }

    fun setShowHijriDate(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setShowHijriDate(enabled) }
    }

    fun setHijriDayOffset(offset: Int) {
        viewModelScope.launch { settingsRepository.setHijriDayOffset(offset) }
    }

    fun setUseArabicNumerals(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setUseArabicNumerals(enabled) }
    }

    fun setLanguage(language: com.sakinah.app.domain.model.AppLanguage) {
        viewModelScope.launch {
            settingsRepository.setLanguage(language)
            val currentLoc = uiState.value.settings.selectedLocation
            val isRealLocation = !currentLoc.name.equals("Set Location", ignoreCase = true) &&
                !currentLoc.name.equals("Current Location", ignoreCase = true)
            if (isRealLocation && !locationProvider.matchesLanguageScript(currentLoc.name, language)) {
                val localized = locationProvider.localizeLocationName(currentLoc, language)
                if (localized.name != currentLoc.name || localized.country != currentLoc.country) {
                    settingsRepository.selectLocation(localized, autoRecommendMethod = false)
                }
            }
            com.sakinah.app.widget.SakinahWidgetUpdater.updateAllWidgetsAsync(getApplication())
        }
    }

    fun setShowTomorrowPrayers(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setShowTomorrowPrayers(enabled) }
    }

    fun setShowSupererogatoryPrayers(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setShowSupererogatoryPrayers(enabled) }
    }

    fun setAutoLocationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAutoLocationEnabled(enabled)
            if (enabled) detectCurrentLocation(silent = true)
        }
    }

    fun setNotificationTone(tone: NotificationTone) {
        viewModelScope.launch { settingsRepository.setNotificationTone(tone) }
    }

    fun setSelectedMuezzin(muezzin: com.sakinah.app.domain.model.Muezzin) {
        viewModelScope.launch { settingsRepository.setSelectedMuezzin(muezzin) }
    }

    fun setPrayerMinuteOffset(prayer: PrayerName, minutes: Int) {
        viewModelScope.launch { settingsRepository.setPrayerMinuteOffset(prayer, minutes) }
    }

    fun resetPrayerMinuteOffsets() {
        viewModelScope.launch { settingsRepository.resetPrayerMinuteOffsets() }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setNotificationsEnabled(enabled) }
    }

    fun togglePrayerAlert(prayerName: PrayerName) {
        viewModelScope.launch { settingsRepository.togglePrayerAlert(prayerName) }
    }

    fun setPrayerLeadMinutes(prayer: PrayerName, minutes: Int) {
        viewModelScope.launch {
            settingsRepository.updateAlarmPreferences { current ->
                current.copy(leadMinutes = current.leadMinutes + (prayer to minutes.coerceIn(0, 45)))
            }
        }
    }

    fun setQiyamAlarm(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateAlarmPreferences { it.copy(qiyamEnabled = enabled) } }
    }

    fun setShuruqAlarm(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateAlarmPreferences { it.copy(shuruqEnabled = enabled) } }
    }

    fun setDhuhaAlarm(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateAlarmPreferences { it.copy(dhuhaEnabled = enabled) } }
    }

    fun setJumuahAlarm(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateAlarmPreferences { it.copy(jumuahEnabled = enabled) } }
    }

    fun setSuhoorAlarm(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateAlarmPreferences { it.copy(suhoorEnabled = enabled) } }
    }

    fun setIftarAlarm(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateAlarmPreferences { it.copy(iftarEnabled = enabled) } }
    }

    fun setArafahAlarm(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateAlarmPreferences { it.copy(arafahEnabled = enabled) } }
    }

    fun setKhatmahReminder(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateAlarmPreferences { it.copy(khatmahReminderEnabled = enabled) } }
    }

    fun setKhatmahReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            settingsRepository.updateAlarmPreferences {
                it.copy(
                    khatmahReminderEnabled = true,
                    khatmahReminderHour = hour.coerceIn(0, 23),
                    khatmahReminderMinute = minute.coerceIn(0, 59)
                )
            }
        }
    }

    fun updateAlarmPreferences(transform: (com.sakinah.app.domain.model.AlarmPreferences) -> com.sakinah.app.domain.model.AlarmPreferences) {
        viewModelScope.launch {
            settingsRepository.updateAlarmPreferences(transform)
        }
    }

    fun setWidgetStyle(style: com.sakinah.app.domain.model.WidgetStyle) {
        viewModelScope.launch {
            com.sakinah.app.widget.SakinahWidgetUpdater.clearPerWidgetOverrides(getApplication())
            settingsRepository.setWidgetStyle(style)
            com.sakinah.app.widget.SakinahWidgetUpdater.updateAllWidgetsAsync(getApplication())
        }
    }

    fun setTimeFormatPreference(preference: com.sakinah.app.domain.model.TimeFormatPreference) {
        viewModelScope.launch {
            settingsRepository.setTimeFormatPreference(preference)
            com.sakinah.app.widget.SakinahWidgetUpdater.updateAllWidgetsAsync(getApplication())
        }
    }

    fun setIqamahTimerEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setIqamahTimerEnabled(enabled)
            com.sakinah.app.widget.SakinahWidgetUpdater.updateAllWidgetsAsync(getApplication())
        }
    }

    fun updateIqamahDuration(prayer: PrayerName, minutes: Int) {
        viewModelScope.launch {
            settingsRepository.updateIqamahDuration(prayer, minutes)
            com.sakinah.app.widget.SakinahWidgetUpdater.updateAllWidgetsAsync(getApplication())
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            settingsRepository.setOnboardingCompleted(true)
        }
    }

    fun setPersistentNotificationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setPersistentNotificationEnabled(enabled)
            com.sakinah.app.data.notification.PersistentPrayerService.sync(getApplication(), enabled)
        }
    }

    fun syncPersistentNotificationDefault() {
        viewModelScope.launch {
            settingsRepository.enablePersistentNotificationByDefaultIfUnrestricted()
        }
    }

    private fun showTransientMessage(message: String) {
        viewModelScope.launch {
            statusMessage.value = message
            delay(2800L)
            if (statusMessage.value == message) {
                statusMessage.value = null
            }
        }
    }
}
