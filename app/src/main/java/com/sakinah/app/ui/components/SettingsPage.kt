package com.sakinah.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sakinah.app.BuildConfig
import com.sakinah.app.data.preferences.QuranPreferencesRepository
import com.sakinah.app.domain.model.AlarmPreferences
import com.sakinah.app.domain.model.AppLanguage
import com.sakinah.app.domain.model.AsrMethod
import com.sakinah.app.domain.model.CalculationMethod
import com.sakinah.app.domain.model.HighLatitudeRule
import com.sakinah.app.domain.model.MushafControlsMode
import com.sakinah.app.domain.model.MushafFontScale
import com.sakinah.app.domain.model.MushafNavMode
import com.sakinah.app.domain.model.MushafTheme
import com.sakinah.app.domain.model.PrayerName
import com.sakinah.app.domain.model.PrayerSchedule
import com.sakinah.app.domain.model.QuranProgressState
import com.sakinah.app.domain.model.QuranReciterCatalog
import com.sakinah.app.domain.model.TafsirBook
import com.sakinah.app.domain.model.TimeFormatPreference
import com.sakinah.app.domain.model.UserSettings
import com.sakinah.app.domain.prayer.HijriDateFormatter
import com.sakinah.app.ui.theme.AlarmLocalization
import com.sakinah.app.ui.theme.DimensionTokens
import com.sakinah.app.ui.theme.InterDisplayFontFamily
import com.sakinah.app.ui.theme.LocalAdaptiveMetrics
import com.sakinah.app.ui.theme.QuranLocalization
import com.sakinah.app.ui.theme.SakinahLocalization
import com.sakinah.app.ui.theme.adaptiveContentWidth
import kotlinx.coroutines.launch
import java.time.LocalDate

private enum class SettingsSubPage {
    NONE,
    LOCATION,
    PRAYER_TIMES,
    ADVANCED_PRAYER,
    NOTIFICATIONS,
    QURAN_SETTINGS,
    OFFLINE_ASSETS,
    LANGUAGE_DISPLAY,
    ABOUT,
    PRIVACY_POLICY,
    SOURCES_LICENSES
}

/**
 * Unified, pure-achromatic Settings experience built entirely on [SettingsDesignSystem]:
 * - Prayer & Location (Location, Prayer Times, Notifications & Silent Mode)
 * - Quran & Offline (Quran Settings, Offline Assets)
 * - Preferences (Language, Time Format & Calendar)
 * - About & Legal (About, Check for Updates, Privacy Policy, Sources & Licenses)
 */
@Composable
fun SettingsPage(
    settings: UserSettings,
    schedule: PrayerSchedule,
    hijriDate: HijriDateFormatter.HijriDateInfo,
    todayDate: LocalDate,
    isRaining: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleArabicNumerals: (Boolean) -> Unit,
    onToggle24Hour: (Boolean) -> Unit,
    onSelectTimeFormat: (TimeFormatPreference) -> Unit = {},
    onToggleHijriDate: (Boolean) -> Unit,
    onSetHijriOffset: (Int) -> Unit,
    onToggleTomorrowPrayers: (Boolean) -> Unit,
    onToggleSupererogatory: (Boolean) -> Unit,
    onToggleAutoLocation: (Boolean) -> Unit,
    onOpenCities: () -> Unit,
    onToggleMasterNotifications: (Boolean) -> Unit,
    onUpdateAlarmPreferences: ((AlarmPreferences) -> AlarmPreferences) -> Unit,
    onTogglePersistentNotification: (Boolean) -> Unit = {},
    onRequestNotificationPermission: () -> Unit = {},
    permissionRefreshTrigger: Int = 0,
    onToggleAutoCalcMethod: (Boolean) -> Unit,
    onSelectCalculationMethod: (CalculationMethod) -> Unit,
    onToggleIsnaComparison: (Boolean) -> Unit,
    onSelectAsrMethod: (AsrMethod) -> Unit,
    onSelectHighLatRule: (HighLatitudeRule) -> Unit,
    onToggleDaylightSaving: (Boolean) -> Unit,
    onSetMinuteOffset: (PrayerName, Int) -> Unit,
    onToggleIqamahTimer: (Boolean) -> Unit = {},
    onUpdateIqamahDuration: (PrayerName, Int) -> Unit = { _, _ -> },
    onResetAdjustmentDefaults: () -> Unit,
    isCheckingForUpdates: Boolean = false,
    onCheckForUpdates: () -> Unit = {},
    isActive: Boolean = true,
    resetToRootTrigger: Int = 0,
    scrollToLocationTrigger: Int = 0,
    openNotificationsTrigger: Int = 0,
    onSubPageOpenChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val quranRepo = remember(context) { QuranPreferencesRepository(context.applicationContext) }
    val quranProgress by quranRepo.progressFlow.collectAsStateWithLifecycle(initialValue = QuranProgressState())

    var activeSubPage by remember { mutableStateOf(SettingsSubPage.NONE) }

    LaunchedEffect(resetToRootTrigger) {
        if (resetToRootTrigger > 0) {
            activeSubPage = SettingsSubPage.NONE
        }
    }

    LaunchedEffect(scrollToLocationTrigger) {
        if (scrollToLocationTrigger > 0) {
            activeSubPage = SettingsSubPage.LOCATION
        }
    }

    LaunchedEffect(openNotificationsTrigger) {
        if (openNotificationsTrigger > 0) {
            activeSubPage = SettingsSubPage.NOTIFICATIONS
        }
    }

    LaunchedEffect(isActive, activeSubPage) {
        onSubPageOpenChange(isActive && activeSubPage != SettingsSubPage.NONE)
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { onSubPageOpenChange(false) }
    }

    BackHandler(enabled = isActive && activeSubPage != SettingsSubPage.NONE) {
        activeSubPage = when (activeSubPage) {
            SettingsSubPage.ADVANCED_PRAYER -> SettingsSubPage.PRAYER_TIMES
            else -> SettingsSubPage.NONE
        }
    }

    when (activeSubPage) {
        SettingsSubPage.LOCATION -> {
            LocationSettingsSubPage(
                settings = settings,
                isRaining = isRaining,
                onBack = { activeSubPage = SettingsSubPage.NONE },
                onToggleAutoLocation = onToggleAutoLocation,
                onOpenCities = onOpenCities
            )
        }

        SettingsSubPage.PRAYER_TIMES -> {
            PrayerTimesSettingsSubPage(
                settings = settings,
                isRaining = isRaining,
                onBack = { activeSubPage = SettingsSubPage.NONE },
                onOpenAdvanced = { activeSubPage = SettingsSubPage.ADVANCED_PRAYER },
                onToggleAutoCalcMethod = onToggleAutoCalcMethod,
                onSelectCalculationMethod = onSelectCalculationMethod,
                onSelectAsrMethod = onSelectAsrMethod,
                onToggleSupererogatory = onToggleSupererogatory,
                onToggleIqamahTimer = onToggleIqamahTimer,
                onUpdateIqamahDuration = onUpdateIqamahDuration,
                onResetDefaults = onResetAdjustmentDefaults
            )
        }

        SettingsSubPage.ADVANCED_PRAYER -> {
            AdvancedPrayerSubPage(
                settings = settings,
                isRaining = isRaining,
                onBack = { activeSubPage = SettingsSubPage.PRAYER_TIMES },
                onToggleIsnaComparison = onToggleIsnaComparison,
                onSelectHighLatRule = onSelectHighLatRule,
                onToggleDaylightSaving = onToggleDaylightSaving,
                onSetMinuteOffset = onSetMinuteOffset,
                onResetDefaults = onResetAdjustmentDefaults
            )
        }

        SettingsSubPage.NOTIFICATIONS -> {
            AlarmsPage(
                settings = settings,
                schedule = schedule,
                isRaining = isRaining,
                onToggleMasterNotifications = onToggleMasterNotifications,
                onUpdateAlarmPreferences = onUpdateAlarmPreferences,
                onTogglePersistentNotification = onTogglePersistentNotification,
                onRequestNotificationPermission = onRequestNotificationPermission,
                permissionRefreshTrigger = permissionRefreshTrigger,
                openKhatmahSheetTrigger = openNotificationsTrigger,
                onBack = { activeSubPage = SettingsSubPage.NONE }
            )
        }

        SettingsSubPage.QURAN_SETTINGS -> {
            QuranSettingsSubPage(
                settings = settings,
                quranProgress = quranProgress,
                quranRepo = quranRepo,
                isRaining = isRaining,
                onBack = { activeSubPage = SettingsSubPage.NONE }
            )
        }

        SettingsSubPage.OFFLINE_ASSETS -> {
            OfflineAssetsSubPage(
                settings = settings,
                isRaining = isRaining,
                onBack = { activeSubPage = SettingsSubPage.NONE }
            )
        }

        SettingsSubPage.LANGUAGE_DISPLAY -> {
            LanguageDisplaySubPage(
                settings = settings,
                isRaining = isRaining,
                onBack = { activeSubPage = SettingsSubPage.NONE },
                onSelectLanguage = onSelectLanguage,
                onToggleArabicNumerals = onToggleArabicNumerals,
                onSelectTimeFormat = onSelectTimeFormat,
                onToggleHijriDate = onToggleHijriDate,
                onSetHijriOffset = onSetHijriOffset
            )
        }

        SettingsSubPage.ABOUT -> {
            SettingsAboutSubPage(
                language = settings.language,
                useArabicNumerals = settings.useArabicNumerals,
                isRaining = isRaining,
                isCheckingForUpdates = isCheckingForUpdates,
                onCheckForUpdates = onCheckForUpdates,
                onBack = { activeSubPage = SettingsSubPage.NONE }
            )
        }

        SettingsSubPage.PRIVACY_POLICY -> {
            SettingsPrivacySubPage(
                language = settings.language,
                isRaining = isRaining,
                onBack = { activeSubPage = SettingsSubPage.NONE }
            )
        }

        SettingsSubPage.SOURCES_LICENSES -> {
            SettingsSourcesSubPage(
                language = settings.language,
                isRaining = isRaining,
                onBack = { activeSubPage = SettingsSubPage.NONE }
            )
        }

        SettingsSubPage.NONE -> {
            SettingsOverviewPage(
                settings = settings,
                isRaining = isRaining,
                isCheckingForUpdates = isCheckingForUpdates,
                onOpenLocation = { activeSubPage = SettingsSubPage.LOCATION },
                onOpenPrayerTimes = { activeSubPage = SettingsSubPage.PRAYER_TIMES },
                onOpenNotifications = { activeSubPage = SettingsSubPage.NOTIFICATIONS },
                onOpenQuranSettings = { activeSubPage = SettingsSubPage.QURAN_SETTINGS },
                onOpenOfflineAssets = { activeSubPage = SettingsSubPage.OFFLINE_ASSETS },
                onOpenLanguageDisplay = { activeSubPage = SettingsSubPage.LANGUAGE_DISPLAY },
                onOpenAbout = { activeSubPage = SettingsSubPage.ABOUT },
                onCheckForUpdates = onCheckForUpdates,
                onOpenPrivacy = { activeSubPage = SettingsSubPage.PRIVACY_POLICY },
                onOpenSources = { activeSubPage = SettingsSubPage.SOURCES_LICENSES },
                modifier = modifier
            )
        }
    }
}

// =================================================================================================
// ROOT OVERVIEW PAGE
// =================================================================================================

@Composable
private fun SettingsOverviewPage(
    settings: UserSettings,
    isRaining: Boolean,
    isCheckingForUpdates: Boolean,
    onOpenLocation: () -> Unit,
    onOpenPrayerTimes: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenQuranSettings: () -> Unit,
    onOpenOfflineAssets: () -> Unit,
    onOpenLanguageDisplay: () -> Unit,
    onOpenAbout: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenSources: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = settings.language
    val isAr = lang == AppLanguage.ARABIC
    val arNums = settings.useArabicNumerals
    val strings = SakinahLocalization.strings(lang)
    val alarmStrings = AlarmLocalization.strings(lang)
    fun dig(s: String): String = SakinahLocalization.digits(s, lang, arNums)

    val listState = rememberLazyListState()
    val locationLabel = SakinahLocalization.formatPreciseLocation(
        name = settings.selectedLocation.name,
        country = settings.selectedLocation.country,
        language = lang
    )
    val locationModeTag = if (settings.autoLocationEnabled) {
        if (isAr) "تلقائي" else "Auto"
    } else {
        if (isAr) "يدوي" else "Manual"
    }
    val notificationsSummary = when {
        !settings.notificationsEnabled && !settings.alarmPreferences.silentDuringPrayerEnabled ->
            if (isAr) "متوقفة مؤقتاً" else "Paused"
        settings.alarmPreferences.silentDuringPrayerEnabled ->
            if (isAr) "الأذان، التذكيرات والصامت أثناء الصلاة" else "Adhan, reminders & silent mode"
        else ->
            if (isAr) "الأذان، الإشعار الدائم والتذكيرات" else "Adhan, live bar & reminders"
    }
    val langDisplaySummary = buildString {
        append(lang.displayName)
        append(" · ")
        append(dig(settings.timeFormatPreference.localizedLabel(lang)))
    }

    val metrics = LocalAdaptiveMetrics.current
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
    LazyColumn(
        state = listState,
        modifier = Modifier
            .adaptiveContentWidth(metrics.contentMaxWidth)
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(
            top = if (metrics.isCompactHeight) 18.dp else 28.dp,
            bottom = 112.dp,
            start = metrics.horizontalPadding,
            end = metrics.horizontalPadding
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item(key = "settings_root_header") {
            Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                Text(
                    text = strings.appName,
                    color = DimensionTokens.Ash,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = strings.settingsTitle,
                    color = DimensionTokens.SnowWhite,
                    fontFamily = InterDisplayFontFamily,
                    fontSize = metrics.pageTitleSp,
                    lineHeight = metrics.pageTitleSp * 1.06f,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.sp
                )
            }
        }

        // 1. PRAYER & LOCATION
        item(key = "sec_prayer_location") {
            SettingsGroupCard(
                title = if (isAr) "الصلاة والموقع" else "Prayer & Location",
                isRaining = isRaining
            ) {
                SettingsNavItem(
                    iconRes = SakinahIcons.MapPin,
                    title = if (isAr) "الموقع الجغرافي" else "Location",
                    subtitle = locationLabel,
                    badgeText = locationModeTag,
                    onClick = onOpenLocation
                )
                SettingsRowDivider()
                SettingsNavItem(
                    iconRes = SakinahIcons.Clock,
                    title = if (isAr) "مواقيت الصلاة" else "Prayer Times",
                    subtitle = settings.calculationMethod.localizedName(lang),
                    onClick = onOpenPrayerTimes
                )
                SettingsRowDivider()
                SettingsNavItem(
                    iconRes = SakinahIcons.Bell,
                    title = alarmStrings.notificationsTitle,
                    subtitle = notificationsSummary,
                    onClick = onOpenNotifications
                )
            }
        }

        // 2. QURAN & OFFLINE
        item(key = "sec_quran_offline") {
            SettingsGroupCard(
                title = if (isAr) "القرآن والموارد" else "Quran & Offline",
                isRaining = isRaining
            ) {
                SettingsNavItem(
                    iconRes = SakinahIcons.BookOpenText,
                    title = if (isAr) "إعدادات القرآن" else "Quran Settings",
                    subtitle = if (isAr) "المصحف والتلاوة والتفسير" else "Mushaf, audio & Tafsir",
                    onClick = onOpenQuranSettings
                )
                SettingsRowDivider()
                SettingsNavItem(
                    iconRes = SakinahIcons.Download,
                    title = if (isAr) "تنزيل الموارد" else "Offline Assets",
                    subtitle = if (isAr) "خطوط المصحف والتفسير والقرّاء" else "Mushaf fonts, Tafsir & reciters",
                    onClick = onOpenOfflineAssets
                )
            }
        }

        // 3. PREFERENCES
        item(key = "sec_preferences") {
            SettingsGroupCard(
                title = if (isAr) "التفضيلات" else "Preferences",
                isRaining = isRaining
            ) {
                SettingsNavItem(
                    iconRes = SakinahIcons.SlidersHorizontal,
                    title = if (isAr) "اللغة والعرض" else "Language & Display",
                    subtitle = langDisplaySummary,
                    onClick = onOpenLanguageDisplay
                )
            }
        }

        // 4. ABOUT & LEGAL
        item(key = "sec_about_legal") {
            SettingsGroupCard(
                title = if (isAr) "حول سكينة" else "About & Legal",
                isRaining = isRaining
            ) {
                SettingsNavItem(
                    iconRes = SakinahIcons.Info,
                    title = if (isAr) "حول التطبيق" else "About Sakinah",
                    subtitle = null,
                    badgeText = "v${dig(BuildConfig.VERSION_NAME)}",
                    onClick = onOpenAbout
                )
                SettingsRowDivider()
                SettingsNavItem(
                    iconRes = SakinahIcons.ArrowsClockwise,
                    title = if (isAr) "التحقق من التحديثات" else "Check for Updates",
                    subtitle = if (isCheckingForUpdates) {
                        if (isAr) "جارٍ البحث عن إصدار جديد…" else "Checking for updates…"
                    } else null,
                    badgeText = if (isCheckingForUpdates) {
                        if (isAr) "جارٍ…" else "Checking"
                    } else null,
                    showChevron = !isCheckingForUpdates,
                    onClick = onCheckForUpdates
                )
                SettingsRowDivider()
                SettingsNavItem(
                    iconRes = SakinahIcons.ShieldCheck,
                    title = if (isAr) "سياسة الخصوصية" else "Privacy Policy",
                    subtitle = if (isAr) "تخزين محلي · بلا تتبع" else "Local-only · No tracking",
                    onClick = onOpenPrivacy
                )
                SettingsRowDivider()
                SettingsNavItem(
                    iconRes = SakinahIcons.Scale,
                    title = if (isAr) "المصادر والتراخيص" else "Sources & Licenses",
                    subtitle = null,
                    onClick = onOpenSources
                )
            }
        }
    }
    }
}

// =================================================================================================
// 1. LOCATION SUB-PAGE
// =================================================================================================

@Composable
private fun LocationSettingsSubPage(
    settings: UserSettings,
    isRaining: Boolean,
    onBack: () -> Unit,
    onToggleAutoLocation: (Boolean) -> Unit,
    onOpenCities: () -> Unit
) {
    val lang = settings.language
    val isAr = lang == AppLanguage.ARABIC
    val strings = SakinahLocalization.strings(lang)
    val locationLabel = SakinahLocalization.formatPreciseLocation(
        name = settings.selectedLocation.name,
        country = settings.selectedLocation.country,
        language = lang
    )

    SettingsSubPageScaffold(
        title = if (isAr) "الموقع الجغرافي" else "Location",
        subtitle = null,
        onBack = onBack
    ) {
        item(key = "loc_mode") {
            SettingsGroupCard(
                title = if (isAr) "تحديد الموقع" else "Detection Mode",
                footer = if (isAr) {
                    "يُحفظ آخر موقع معروف تلقائياً للعمل دون إنترنت."
                } else {
                    "Your last city is saved automatically for offline use."
                },
                isRaining = isRaining
            ) {
                SettingsSwitchRow(
                    iconRes = SakinahIcons.MapPin,
                    title = strings.autoGeolocationTitle,
                    subtitle = if (isAr) "تحديث تلقائي عبر GPS" else "Refresh via GPS",
                    checked = settings.autoLocationEnabled,
                    onCheckedChange = onToggleAutoLocation
                )
                SettingsRowDivider()
                SettingsNavItem(
                    iconRes = SakinahIcons.Compass,
                    title = if (settings.autoLocationEnabled) {
                        if (isAr) "الموقع الحالي" else "Current Location"
                    } else {
                        strings.manualGeolocationLink
                    },
                    subtitle = locationLabel,
                    badgeText = if (isAr) "تغيير" else "Change",
                    onClick = onOpenCities
                )
            }
        }
    }
}

// =================================================================================================
// 2. PRAYER TIMES SUB-PAGE
// =================================================================================================

@Composable
private fun PrayerTimesSettingsSubPage(
    settings: UserSettings,
    isRaining: Boolean,
    onBack: () -> Unit,
    onOpenAdvanced: () -> Unit,
    onToggleAutoCalcMethod: (Boolean) -> Unit,
    onSelectCalculationMethod: (CalculationMethod) -> Unit,
    onSelectAsrMethod: (AsrMethod) -> Unit,
    onToggleSupererogatory: (Boolean) -> Unit,
    onToggleIqamahTimer: (Boolean) -> Unit,
    onUpdateIqamahDuration: (PrayerName, Int) -> Unit,
    onResetDefaults: () -> Unit
) {
    val lang = settings.language
    val isAr = lang == AppLanguage.ARABIC
    val arNums = settings.useArabicNumerals
    val strings = SakinahLocalization.strings(lang)
    fun dig(s: String): String = SakinahLocalization.digits(s, lang, arNums)
    var showManualMethods by remember { mutableStateOf(!settings.autoCalculationMethod) }

    SettingsSubPageScaffold(
        title = if (isAr) "مواقيت الصلاة" else "Prayer Times",
        subtitle = null,
        onBack = onBack
    ) {
        // 1. Calculation Method
        item(key = "prayer_calc_method") {
            SettingsGroupCard(
                title = if (isAr) "طريقة الحساب" else "Calculation Method",
                isRaining = isRaining
            ) {
                SettingsSwitchRow(
                    title = if (isAr) "تحديد تلقائي حسب الموقع" else "Automatic by Location",
                    subtitle = settings.calculationMethod.localizedName(lang),
                    checked = settings.autoCalculationMethod,
                    onCheckedChange = { auto ->
                        onToggleAutoCalcMethod(auto)
                        if (auto) showManualMethods = false
                    }
                )

                AnimatedVisibility(visible = !settings.autoCalculationMethod) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsRowDivider()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showManualMethods = !showManualMethods }
                                .padding(vertical = 12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isAr) "اختيار الطريقة يدوياً" else "Choose Method Manually",
                                    color = DimensionTokens.SnowWhite,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = settings.calculationMethod.localizedName(lang),
                                    color = DimensionTokens.Ash,
                                    fontSize = 12.sp
                                )
                            }
                            Icon(
                                painter = painterResource(
                                    id = if (showManualMethods) SakinahIcons.CaretUp else SakinahIcons.CaretDown
                                ),
                                contentDescription = null,
                                tint = DimensionTokens.Ash,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        AnimatedVisibility(visible = showManualMethods) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                CalculationMethod.entries.forEach { method ->
                                    SettingsRowDivider()
                                    SettingsSelectionRow(
                                        title = method.localizedName(lang),
                                        selected = settings.calculationMethod == method,
                                        onClick = { onSelectCalculationMethod(method) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Asr Juristic Method
        item(key = "prayer_asr_method") {
            SettingsGroupCard(
                title = strings.asrMethodLabel,
                footer = if (isAr) {
                    "الجمهور (الشافعي والمالكي والحنبلي) يحسب العصر عند مثل ظل الشيء، والمذهب الحنفي عند مثليه."
                } else {
                    "Standard (Shafi'i, Maliki, Hanbali) uses 1× shadow length; Hanafi uses 2× shadow length."
                },
                isRaining = isRaining
            ) {
                SettingsSegmentedBlock(
                    title = if (isAr) "المذهب الفقهي للعصر" else "Juristic School",
                    options = AsrMethod.entries,
                    selected = settings.asrMethod,
                    labelOf = { method ->
                        when (method) {
                            AsrMethod.STANDARD -> if (isAr) "الجمهور" else "Standard"
                            AsrMethod.HANAFI -> if (isAr) "الحنفي" else "Hanafi"
                        }
                    },
                    onSelect = onSelectAsrMethod
                )
            }
        }

        // 3. Post-Adhan Iqamah Timer (Optional, Off by Default)
        item(key = "prayer_iqamah_timer") {
            SettingsGroupCard(
                title = if (isAr) "مؤقت الإقامة" else "Iqamah Timer",
                footer = if (settings.iqamahTimerEnabled) {
                    if (isAr) {
                        "يُستثنى وقت صلاة الجمعة تلقائياً من مؤقت الإقامة."
                    } else {
                        "Iqamah timer is automatically skipped for Friday Prayer."
                    }
                } else null,
                isRaining = isRaining
            ) {
                SettingsSwitchRow(
                    title = if (isAr) "مؤقت الإقامة بعد الأذان" else "Post-Adhan Iqamah Timer",
                    subtitle = if (isAr) "عدّاد الإقامة بعد الأذان" else "Countdown after Adhan",
                    checked = settings.iqamahTimerEnabled,
                    onCheckedChange = onToggleIqamahTimer
                )

                AnimatedVisibility(visible = settings.iqamahTimerEnabled) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        val iqamahPrayers = listOf(
                            PrayerName.FAJR,
                            PrayerName.DHUHR,
                            PrayerName.ASR,
                            PrayerName.MAGHRIB,
                            PrayerName.ISHA
                        )
                        iqamahPrayers.forEach { prayer ->
                            SettingsRowDivider()
                            val mins = settings.iqamahDurations.minutesFor(prayer)
                            SettingsStepperRow(
                                title = prayer.localizedName(lang),
                                valueText = if (mins == 0) {
                                    if (isAr) "إيقاف" else "Off"
                                } else {
                                    if (isAr) "${dig(mins.toString())} د" else "${dig(mins.toString())} min"
                                },
                                isModified = mins > 0,
                                canDecrement = mins > 0,
                                canIncrement = mins < 60,
                                onDecrement = { onUpdateIqamahDuration(prayer, (mins - 1).coerceAtLeast(0)) },
                                onIncrement = { onUpdateIqamahDuration(prayer, (mins + 1).coerceAtMost(60)) }
                            )
                        }
                    }
                }
            }
        }

        // 4. Schedule Options & Advanced
        item(key = "prayer_options_advanced") {
            SettingsGroupCard(
                title = if (isAr) "الجدول والإعدادات المتقدمة" else "Schedule & Advanced",
                isRaining = isRaining
            ) {
                SettingsSwitchRow(
                    title = strings.viewSupererogatoryTitle,
                    subtitle = if (isAr) "الضحى وثلث الليل الأول ومنتصف الليل والقيام والوتر" else "Duha, Night thirds, Midnight, Qiyam & Witr",
                    checked = settings.showSupererogatoryPrayers,
                    onCheckedChange = onToggleSupererogatory
                )
                SettingsRowDivider()
                SettingsNavItem(
                    iconRes = SakinahIcons.GearSix,
                    title = if (isAr) "إعدادات متقدمة" else "Advanced Adjustments",
                    subtitle = if (isAr) "خطوط العرض العليا والتعديل بالدقائق" else "High-latitude, DST & minute offsets",
                    onClick = onOpenAdvanced
                )
            }
        }

        // 5. Reset Defaults
        item(key = "prayer_reset") {
            SettingsActionButton(
                text = strings.returnToDefaultSettings,
                isPrimary = false,
                onClick = onResetDefaults
            )
        }
    }
}

// =================================================================================================
// 2B. ADVANCED PRAYER ADJUSTMENTS SUB-PAGE
// =================================================================================================

@Composable
private fun AdvancedPrayerSubPage(
    settings: UserSettings,
    isRaining: Boolean,
    onBack: () -> Unit,
    onToggleIsnaComparison: (Boolean) -> Unit,
    onSelectHighLatRule: (HighLatitudeRule) -> Unit,
    onToggleDaylightSaving: (Boolean) -> Unit,
    onSetMinuteOffset: (PrayerName, Int) -> Unit,
    onResetDefaults: () -> Unit
) {
    val lang = settings.language
    val isAr = lang == AppLanguage.ARABIC
    val arNums = settings.useArabicNumerals
    val strings = SakinahLocalization.strings(lang)
    fun dig(s: String): String = SakinahLocalization.digits(s, lang, arNums)

    SettingsSubPageScaffold(
        title = if (isAr) "إعدادات متقدمة" else "Advanced Adjustments",
        subtitle = null,
        onBack = onBack
    ) {
        item(key = "adv_high_lat") {
            SettingsGroupCard(
                title = if (isAr) "قاعدة خطوط العرض العليا" else "High-Latitude Rule",
                isRaining = isRaining
            ) {
                val rules = listOf(
                    HighLatitudeRule.ANGLE_BASED to strings.angleBasedMethodLabel,
                    HighLatitudeRule.SEVENTH_OF_NIGHT to strings.seventhNightMethodLabel,
                    HighLatitudeRule.MIDDLE_OF_NIGHT to strings.midnightMethodLabel
                )
                rules.forEachIndexed { idx, (rule, label) ->
                    if (idx > 0) SettingsRowDivider()
                    SettingsSelectionRow(
                        title = label,
                        selected = settings.highLatitudeRule == rule,
                        onClick = { onSelectHighLatRule(rule) }
                    )
                }
            }
        }

        item(key = "adv_dst_isna") {
            SettingsGroupCard(
                title = if (isAr) "التوقيت والمقارنة" else "Time & Comparison",
                isRaining = isRaining
            ) {
                SettingsSwitchRow(
                    title = strings.daylightSavingLabel,
                    subtitle = if (isAr) "إضافة ساعة واحدة لمواقيت الصلاة" else "Shift all prayer times by +1 hour",
                    checked = settings.daylightSavingEnabled,
                    onCheckedChange = onToggleDaylightSaving
                )
                SettingsRowDivider()
                SettingsSwitchRow(
                    title = if (isAr) "مقارنة مع تقويم ISNA" else "Compare with ISNA",
                    subtitle = if (isAr) "عرض الفجر والعشاء وفق ISNA للمقارنة" else "Show ISNA Fajr & Isha alongside local times",
                    checked = settings.showIsnaComparison,
                    onCheckedChange = onToggleIsnaComparison
                )
            }
        }

        item(key = "adv_minute_offsets") {
            SettingsGroupCard(
                title = strings.manualMinuteOffsetsTitle,
                isRaining = isRaining
            ) {
                PrayerName.entries.forEachIndexed { idx, prayer ->
                    if (idx > 0) SettingsRowDivider()
                    val offset = settings.minuteOffsets.offsetOf(prayer)
                    SettingsStepperRow(
                        title = prayer.localizedName(lang),
                        valueText = dig(
                            when {
                                offset > 0 -> "+$offset${strings.minShort}"
                                offset < 0 -> "$offset${strings.minShort}"
                                else -> "0${strings.minShort}"
                            }
                        ),
                        isModified = offset != 0,
                        canDecrement = offset > -30,
                        canIncrement = offset < 30,
                        onDecrement = { onSetMinuteOffset(prayer, offset - 1) },
                        onIncrement = { onSetMinuteOffset(prayer, offset + 1) }
                    )
                }
            }
        }

        item(key = "adv_reset") {
            SettingsActionButton(
                text = strings.returnToDefaultSettings,
                isPrimary = false,
                onClick = onResetDefaults
            )
        }
    }
}

// =================================================================================================
// 3. QURAN SETTINGS SUB-PAGE (NEW — UNIFIED WITH MUSHAF & AUDIO PREFERENCES)
// =================================================================================================

@Composable
private fun QuranSettingsSubPage(
    settings: UserSettings,
    quranProgress: QuranProgressState,
    quranRepo: QuranPreferencesRepository,
    isRaining: Boolean,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val lang = settings.language
    val isAr = lang == AppLanguage.ARABIC
    val arNums = settings.useArabicNumerals
    val qStrings = QuranLocalization.strings(lang)
    fun dig(s: String): String = SakinahLocalization.digits(s, lang, arNums)

    var showReciterList by remember { mutableStateOf(false) }
    val selectedReciter = remember(quranProgress.selectedReciterId) {
        QuranReciterCatalog.byId(quranProgress.selectedReciterId)
    }

    SettingsSubPageScaffold(
        title = if (isAr) "إعدادات القرآن" else "Quran Settings",
        subtitle = null,
        onBack = onBack
    ) {
        // 1. Mushaf Appearance
        item(key = "quran_appearance") {
            SettingsGroupCard(
                title = if (isAr) "مظهر المصحف" else "Mushaf Appearance",
                isRaining = isRaining
            ) {
                SettingsSegmentedBlock(
                    title = if (isAr) "سمة الصفحة" else "Page Theme",
                    options = MushafTheme.entries,
                    selected = quranProgress.mushafTheme,
                    labelOf = { theme ->
                        when (theme) {
                            MushafTheme.DARK -> if (isAr) "داكن" else "Dark"
                            MushafTheme.SEPIA -> if (isAr) "دافئ" else "Sepia"
                            MushafTheme.LIGHT -> if (isAr) "فاتح" else "Light"
                        }
                    },
                    onSelect = { theme -> scope.launch { quranRepo.setMushafTheme(theme) } }
                )
                SettingsRowDivider()
                SettingsSegmentedBlock(
                    title = if (isAr) "حجم الخط" else "Verse Text Size",
                    options = MushafFontScale.entries,
                    selected = quranProgress.fontScale,
                    labelOf = { scale ->
                        when (scale) {
                            MushafFontScale.SMALL -> if (isAr) "صغير" else "Small"
                            MushafFontScale.MEDIUM -> if (isAr) "متوسط" else "Medium"
                            MushafFontScale.LARGE -> if (isAr) "كبير" else "Large"
                        }
                    },
                    onSelect = { scale -> scope.launch { quranRepo.setFontScale(scale) } }
                )
                SettingsRowDivider()
                SettingsSegmentedBlock(
                    title = if (isAr) "تصفح الصفحات" else "Page Navigation",
                    options = MushafNavMode.entries,
                    selected = quranProgress.navMode,
                    labelOf = { mode ->
                        when (mode) {
                            MushafNavMode.HORIZONTAL -> if (isAr) "أفقي" else "Horizontal"
                            MushafNavMode.VERTICAL -> if (isAr) "عمودي" else "Vertical"
                        }
                    },
                    onSelect = { mode -> scope.launch { quranRepo.setNavMode(mode) } }
                )
                SettingsRowDivider()
                SettingsSegmentedBlock(
                    title = if (isAr) "شريط الأدوات" else "Reader Controls",
                    options = MushafControlsMode.entries,
                    selected = quranProgress.controlsMode,
                    labelOf = { mode ->
                        when (mode) {
                            MushafControlsMode.ON_TAP -> if (isAr) "عند اللمس" else "On Tap"
                            MushafControlsMode.ALWAYS_VISIBLE -> if (isAr) "ظاهر دائماً" else "Always Visible"
                        }
                    },
                    onSelect = { mode -> scope.launch { quranRepo.setControlsMode(mode) } }
                )
            }
        }

        // 2. Reading Experience
        item(key = "quran_reading_exp") {
            SettingsGroupCard(
                title = if (isAr) "تجربة القراءة" else "Reading Experience",
                isRaining = isRaining
            ) {
                SettingsSwitchRow(
                    title = if (isAr) "إبقاء الشاشة مضاءة" else "Keep Screen On",
                    subtitle = null,
                    checked = quranProgress.keepScreenOn,
                    onCheckedChange = { enabled -> scope.launch { quranRepo.setKeepScreenOn(enabled) } }
                )
                SettingsRowDivider()
                SettingsSwitchRow(
                    title = if (isAr) "اهتزاز عند تقليب الصفحات" else "Haptic Page Turn",
                    subtitle = null,
                    checked = quranProgress.hapticPageTurn,
                    onCheckedChange = { enabled -> scope.launch { quranRepo.setHapticPageTurn(enabled) } }
                )
            }
        }

        // 3. Audio & Recitation
        item(key = "quran_audio") {
            val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f)
            val currentSpeed = speeds.minByOrNull { kotlin.math.abs(it - quranProgress.playbackSpeed) } ?: 1.0f

            SettingsGroupCard(
                title = if (isAr) "التلاوة الصوتية" else "Audio & Recitation",
                isRaining = isRaining
            ) {
                SettingsSegmentedBlock(
                    title = if (isAr) "سرعة التلاوة" else "Playback Speed",
                    options = speeds,
                    selected = currentSpeed,
                    labelOf = { spd ->
                        val raw = when {
                            spd < 0.9f -> "0.75×"
                            spd < 1.15f -> "1×"
                            spd < 1.4f -> "1.25×"
                            else -> "1.5×"
                        }
                        dig(raw)
                    },
                    onSelect = { spd -> scope.launch { quranRepo.setPlaybackSpeed(spd) } }
                )
                SettingsRowDivider()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showReciterList = !showReciterList }
                        .padding(vertical = 12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isAr) "القارئ الافتراضي" else "Default Reciter",
                            color = DimensionTokens.SnowWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (isAr) selectedReciter.arabicName else selectedReciter.englishName,
                            color = DimensionTokens.Ash,
                            fontSize = 12.sp
                        )
                    }
                    Icon(
                        painter = painterResource(
                            id = if (showReciterList) SakinahIcons.CaretUp else SakinahIcons.CaretDown
                        ),
                        contentDescription = null,
                        tint = DimensionTokens.Ash,
                        modifier = Modifier.size(16.dp)
                    )
                }

                AnimatedVisibility(visible = showReciterList) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        QuranReciterCatalog.reciters.forEach { reciter ->
                            SettingsRowDivider()
                            SettingsSelectionRow(
                                title = if (isAr) reciter.arabicName else reciter.englishName,
                                selected = reciter.id == selectedReciter.id,
                                onClick = {
                                    scope.launch { quranRepo.setSelectedReciter(reciter.id) }
                                }
                            )
                        }
                    }
                }
            }
        }

        // 4. Tafsir Book Selection + English Disclaimer
        item(key = "quran_tafsir") {
            SettingsGroupCard(
                title = if (isAr) "التفسير" else "Tafsir",
                footer = if (!isAr) TafsirBook.ENGLISH_DISCLAIMER else null,
                isRaining = isRaining
            ) {
                TafsirBook.entries.forEachIndexed { idx, book ->
                    if (idx > 0) SettingsRowDivider()
                    SettingsSelectionRow(
                        title = book.localizedName(lang),
                        subtitle = book.localizedDescription(lang),
                        selected = quranProgress.selectedTafsirBook == book,
                        onClick = {
                            scope.launch { quranRepo.setSelectedTafsirBook(book) }
                        }
                    )
                }
            }
        }
    }
}

// =================================================================================================
// 4. LANGUAGE & DISPLAY SUB-PAGE
// =================================================================================================

@Composable
private fun LanguageDisplaySubPage(
    settings: UserSettings,
    isRaining: Boolean,
    onBack: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleArabicNumerals: (Boolean) -> Unit,
    onSelectTimeFormat: (TimeFormatPreference) -> Unit,
    onToggleHijriDate: (Boolean) -> Unit,
    onSetHijriOffset: (Int) -> Unit
) {
    val lang = settings.language
    val isAr = lang == AppLanguage.ARABIC
    val arNums = settings.useArabicNumerals
    val strings = SakinahLocalization.strings(lang)
    fun dig(s: String): String = SakinahLocalization.digits(s, lang, arNums)

    SettingsSubPageScaffold(
        title = if (isAr) "اللغة والعرض" else "Language & Display",
        subtitle = null,
        onBack = onBack
    ) {
        // 1. App Language
        item(key = "pref_language") {
            SettingsGroupCard(
                title = if (isAr) "لغة التطبيق" else "App Language",
                isRaining = isRaining
            ) {
                AppLanguage.entries.forEachIndexed { idx, option ->
                    if (idx > 0) SettingsRowDivider()
                    val nativeSub = when (option) {
                        AppLanguage.ENGLISH -> if (isAr) "الإنجليزية" else null
                        AppLanguage.ARABIC -> if (isAr) null else "Arabic"
                    }
                    SettingsSelectionRow(
                        title = option.displayName,
                        subtitle = nativeSub,
                        selected = lang == option,
                        onClick = { onSelectLanguage(option) }
                    )
                }

                AnimatedVisibility(visible = lang == AppLanguage.ARABIC) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsRowDivider()
                        SettingsSwitchRow(
                            title = strings.arabicNumeralsTitle,
                            subtitle = "٠١٢٣٤٥٦٧٨٩",
                            checked = settings.useArabicNumerals,
                            onCheckedChange = onToggleArabicNumerals
                        )
                    }
                }
            }
        }

        // 2. Time Format & Hijri Calendar
        item(key = "pref_time_calendar") {
            SettingsGroupCard(
                title = if (isAr) "الوقت والتقويم" else "Time & Calendar",
                isRaining = isRaining
            ) {
                SettingsSegmentedBlock(
                    title = if (isAr) "تنسيق الوقت" else "Time Format",
                    options = TimeFormatPreference.entries,
                    selected = settings.timeFormatPreference,
                    labelOf = { option -> dig(option.localizedLabel(lang)) },
                    onSelect = onSelectTimeFormat
                )
                SettingsRowDivider()
                SettingsStepperRow(
                    title = strings.adjustHijriDate,
                    valueText = dig(
                        when {
                            settings.hijriDayOffset > 0 -> "+${settings.hijriDayOffset}${strings.dayShort}"
                            settings.hijriDayOffset < 0 -> "${settings.hijriDayOffset}${strings.dayShort}"
                            else -> "0${strings.dayShort}"
                        }
                    ),
                    isModified = settings.hijriDayOffset != 0,
                    canDecrement = settings.hijriDayOffset > -2,
                    canIncrement = settings.hijriDayOffset < 2,
                    onDecrement = { onSetHijriOffset(settings.hijriDayOffset - 1) },
                    onIncrement = { onSetHijriOffset(settings.hijriDayOffset + 1) }
                )
            }
        }
    }
}

// =================================================================================================
// 5. ABOUT, PRIVACY POLICY & SOURCES / LICENSES SUB-PAGES
// =================================================================================================

private data class SettingsInfoBlock(
    val eyebrow: String,
    val body: String,
    val linkLabel: String? = null,
    val linkUrl: String? = null
)

@Composable
private fun SettingsInfoDocumentSubPage(
    title: String,
    subtitle: String? = null,
    isRaining: Boolean,
    onBack: () -> Unit,
    blocks: List<SettingsInfoBlock>,
    extraBottomItem: (@Composable () -> Unit)? = null
) {
    val uriHandler = LocalUriHandler.current
    val linkShape = RoundedCornerShape(12.dp)

    SettingsSubPageScaffold(
        title = title,
        subtitle = subtitle,
        onBack = onBack
    ) {
        blocks.forEachIndexed { idx, block ->
            item(key = "info_block_$idx") {
                SettingsGroupCard(
                    title = block.eyebrow,
                    isRaining = isRaining
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp)
                    ) {
                        Text(
                            text = block.body,
                            color = DimensionTokens.Bone,
                            fontSize = 13.5.sp,
                            lineHeight = 21.sp
                        )
                        if (block.linkLabel != null && block.linkUrl != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(linkShape)
                                    .background(DimensionTokens.SnowWhite.copy(alpha = 0.08f))
                                    .border(0.75.dp, DimensionTokens.HairlineBorder, linkShape)
                                    .clickable { runCatching { uriHandler.openUri(block.linkUrl) } }
                                    .padding(horizontal = 14.dp, vertical = 11.dp)
                            ) {
                                Text(
                                    text = block.linkLabel,
                                    color = DimensionTokens.SnowWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    painter = painterResource(id = SakinahIcons.CaretRight),
                                    contentDescription = null,
                                    tint = DimensionTokens.Ash,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        if (extraBottomItem != null) {
            item(key = "info_extra_bottom") {
                extraBottomItem()
            }
        }
    }
}

@Composable
private fun SettingsAboutSubPage(
    language: AppLanguage,
    useArabicNumerals: Boolean,
    isRaining: Boolean,
    isCheckingForUpdates: Boolean,
    onCheckForUpdates: () -> Unit,
    onBack: () -> Unit
) {
    val isAr = language == AppLanguage.ARABIC
    fun dig(s: String): String = SakinahLocalization.digits(s, language, useArabicNumerals)
    val repoUrl = "https://github.com/Sulaiman-Dawood/Sakinah"

    SettingsInfoDocumentSubPage(
        title = if (isAr) "حول سكينة" else "About Sakinah",
        subtitle = if (isAr) "الإصدار ${dig(BuildConfig.VERSION_NAME)}" else "Version ${BuildConfig.VERSION_NAME}",
        isRaining = isRaining,
        onBack = onBack,
        blocks = if (isAr) {
            listOf(
                SettingsInfoBlock(
                    eyebrow = "نظرة عامة",
                    body = "تطبيق أندرويد مفتوح المصدر يجمع الأدوات الإسلامية اليومية في مكان واحد: مواقيت الصلاة، المصحف الشريف، التلاوات الصوتية، الأذكار، الأدعية، الرقية الشرعية، القبلة، المساجد القريبة، وأدوات الشاشة الرئيسية. مجاني بالكامل وبدون إعلانات أو تسجيل دخول."
                ),
                SettingsInfoBlock(
                    eyebrow = "آلية العمل",
                    body = "تُحسب مواقيت الصلاة واتجاه القبلة محلياً على جهازك، كما تعمل الأذكار والأدعية والرقية والسبحة دون اتصال بالإنترنت. يُستخدم الاتصال فقط عند تشغيل التلاوات، أو تحميل صفحات المصحف والتفسير، أو البحث عن المدن والمساجد القريبة."
                ),
                SettingsInfoBlock(
                    eyebrow = "الكود المصدري",
                    body = "تطبيق سكينة مفتوح المصدر على GitHub. يمكنك مراجعة الكود أو الإبلاغ عن المشكلات ومتابعة الإصدارات الجديدة مباشرة من المستودع.",
                    linkLabel = "github.com/Sulaiman-Dawood/Sakinah",
                    linkUrl = repoUrl
                )
            )
        } else {
            listOf(
                SettingsInfoBlock(
                    eyebrow = "Overview",
                    body = "An open-source Android app for daily Islamic utilities: accurate prayer times, the King Fahd Mushaf, Quran audio recitation, Athkar, Dua, Ruqyah, Qibla compass, nearby mosques, and home screen widgets. Free to use, with no ads or accounts."
                ),
                SettingsInfoBlock(
                    eyebrow = "How It Works",
                    body = "Prayer times and Qibla direction are calculated locally on your device using standard astronomical formulas. Athkar, Dua, Ruqyah, and the Tasbeeh counter work offline. Internet is only used when streaming or downloading recitations, Mushaf pages, Tafsir, city lookups, or nearby mosques."
                ),
                SettingsInfoBlock(
                    eyebrow = "Source Code",
                    body = "Sakinah is open source on GitHub. Review the code, report issues, or follow new releases on the repository.",
                    linkLabel = "github.com/Sulaiman-Dawood/Sakinah",
                    linkUrl = repoUrl
                )
            )
        },
        extraBottomItem = {
            SettingsActionButton(
                text = if (isCheckingForUpdates) {
                    if (isAr) "جارٍ التحقق من التحديثات…" else "Checking for Updates…"
                } else {
                    if (isAr) "التحقق من التحديثات" else "Check for Updates"
                },
                isPrimary = false,
                enabled = !isCheckingForUpdates,
                onClick = onCheckForUpdates
            )
        }
    )
}

@Composable
private fun SettingsPrivacySubPage(
    language: AppLanguage,
    isRaining: Boolean,
    onBack: () -> Unit
) {
    val isAr = language == AppLanguage.ARABIC
    SettingsInfoDocumentSubPage(
        title = if (isAr) "سياسة الخصوصية" else "Privacy Policy",
        subtitle = if (isAr) "خصوصيتك أولاً — بلا تتبع أو إعلانات" else "Privacy first — zero tracking or ads",
        isRaining = isRaining,
        onBack = onBack,
        blocks = if (isAr) {
            listOf(
                SettingsInfoBlock(
                    eyebrow = "البيانات المحفوظة على جهازك",
                    body = "لا يتطلب تطبيق سكينة إنشاء حساب ولا يجمع أي بيانات شخصية. تُحفظ الإعدادات، والمحفوظات، وتقدم الختمة، وتنبيهات الصلاة محلياً على جهازك فقط. لا يحتوي التطبيق على إعلانات أو أدوات تحليل أو تتبع."
                ),
                SettingsInfoBlock(
                    eyebrow = "الموقع الجغرافي",
                    body = "يُستخدم إذن الموقع فقط لحساب مواقيت الصلاة، وتحديد اتجاه القبلة، وإظهار المساجد القريبة، وحالة الطقس لخلفية السماء، مع إمكانية اختيار المدينة يدوياً من الإعدادات. لا يتم حفظ سجل لمواقعك على أي خادم."
                ),
                SettingsInfoBlock(
                    eyebrow = "الاتصالات الشبكية",
                    body = "تتصل بعض الميزات مباشرة بخدمات عامة عند استخدامها: OpenStreetMap و Overpass و Photon للبحث عن المدن والمساجد القريبة، و Open-Meteo لحالة الطقس، و Quran.com API لصفحات المصحف، و EveryAyah للتلاوات الصوتية، دون إرسال أي معرّف شخصي."
                )
            )
        } else {
            listOf(
                SettingsInfoBlock(
                    eyebrow = "Data Stored on Your Device",
                    body = "Sakinah does not require an account and does not collect personal information. Settings, bookmarks, Khatmah progress, and prayer alarm preferences are stored locally on your device only. There are no ads, analytics, or third-party tracking SDKs."
                ),
                SettingsInfoBlock(
                    eyebrow = "Location",
                    body = "Location permission is used only to calculate prayer times, find the Qibla direction, locate nearby mosques, and fetch local weather for the sky background. You can also set your city manually in Settings. Coordinates are not logged or stored on any Sakinah server."
                ),
                SettingsInfoBlock(
                    eyebrow = "Network Requests",
                    body = "Some features connect directly to public APIs when used: OpenStreetMap / Overpass and Photon for city search and nearby mosques, Open-Meteo for sky weather, Quran.com API for Mushaf pages, and EveryAyah for Quran audio. No user IDs or tracking tokens are sent with these requests."
                )
            )
        }
    )
}

@Composable
private fun SettingsSourcesSubPage(
    language: AppLanguage,
    isRaining: Boolean,
    onBack: () -> Unit
) {
    val isAr = language == AppLanguage.ARABIC
    val reciterCount = com.sakinah.app.domain.model.QuranReciterCatalog.reciters.size
    SettingsInfoDocumentSubPage(
        title = if (isAr) "المصادر والتراخيص" else "Sources & Licenses",
        subtitle = null,
        isRaining = isRaining,
        onBack = onBack,
        blocks = if (isAr) {
            listOf(
                SettingsInfoBlock(
                    eyebrow = "القرآن الكريم والتفسير والتلاوات",
                    body = "صفحات ونصوص وخطوط المصحف: مجمع الملك فهد لطباعة المصحف الشريف (QCF V1) عبر Quran.com (quran/quran.com-frontend-next) وشبكة jsDelivr CDN. التفسير: التفسير الميسّر، المختصر في التفسير، ابن كثير، السعدي، والطبري عبر spa5k/tafsir_api مع احتياطي AlQuran.cloud و QuranEnc، وترجمة فورية للنصوص الإنجليزية عبر Google Translate عند الطلب. التلاوات الصوتية ($reciterCount قارئاً مرتّلاً برواية حفص): EveryAyah."
                ),
                SettingsInfoBlock(
                    eyebrow = "الأذكار والأدعية والرقية",
                    body = "نصوص من القرآن الكريم وصحيح البخاري وصحيح مسلم والسنن وحصن المسلم، بالاعتماد على قواعد بيانات مفتوحة (rn0x/Adhkar-json و fitrahive/dua-dhikr)."
                ),
                SettingsInfoBlock(
                    eyebrow = "الخرائط والموقع والطقس",
                    body = "بيانات المساجد القريبة والبحث عن المدن والترميز الجغرافي: مساهمو OpenStreetMap (رخصة ODbL) و Overpass API و Nominatim و Photon. بيانات الطقس والمناطق الزمنية: Open-Meteo (رخصة CC BY 4.0)."
                ),
                SettingsInfoBlock(
                    eyebrow = "الأيقونات والخطوط",
                    body = "الأيقونات: Lucide Icons (رخصة ISC). خط الواجهة: IBM Plex Sans Arabic (رخصة SIL Open Font License 1.1). خطوط المصحف وأسماء السور: مجمع الملك فهد لطباعة المصحف الشريف."
                ),
                SettingsInfoBlock(
                    eyebrow = "المكتبات مفتوحة المصدر والتحديثات",
                    body = "مبني باستخدام Kotlin و Kotlinx Coroutines و AndroidX و Jetpack Compose و Material 3 و DataStore (جميعها تحت رخصة Apache License 2.0). التحقق الاختياري من التحديثات عبر GitHub Releases API."
                )
            )
        } else {
            listOf(
                SettingsInfoBlock(
                    eyebrow = "Quran, Tafsir & Audio",
                    body = "Mushaf pages, text & QCF V1 fonts: King Fahd Glorious Quran Printing Complex via Quran.com (quran/quran.com-frontend-next) and jsDelivr CDN. Tafsir: Al-Muyassar, Al-Mukhtasar, Ibn Kathir, Al-Sa'di, and Al-Tabari via spa5k/tafsir_api with AlQuran.cloud and QuranEnc fallbacks, plus on-demand English translation via Google Translate. Audio recitations ($reciterCount Hafs Murattal reciters): EveryAyah."
                ),
                SettingsInfoBlock(
                    eyebrow = "Athkar, Dua & Ruqyah",
                    body = "Texts sourced from the Quran, Sahih al-Bukhari, Sahih Muslim, the Sunan collections, and Hisn al-Muslim, compiled using open datasets (rn0x/Adhkar-json and fitrahive/dua-dhikr)."
                ),
                SettingsInfoBlock(
                    eyebrow = "Maps, Geolocation & Weather",
                    body = "Nearby mosque listings, city search, and reverse geocoding: OpenStreetMap contributors (ODbL), Overpass API, Nominatim, and Photon. Sky weather and timezone data: Open-Meteo (CC BY 4.0)."
                ),
                SettingsInfoBlock(
                    eyebrow = "Icons & Fonts",
                    body = "Icons: Lucide Icons (ISC License). UI font: IBM Plex Sans Arabic (SIL Open Font License 1.1). Mushaf and Surah name fonts: King Fahd Glorious Quran Printing Complex."
                ),
                SettingsInfoBlock(
                    eyebrow = "Open-Source Libraries & Updates",
                    body = "Built with Kotlin, Kotlinx Coroutines, AndroidX, Jetpack Compose, Material 3, and DataStore (Apache License 2.0). Optional in-app update checks use the GitHub Releases API."
                )
            )
        }
    )
}
