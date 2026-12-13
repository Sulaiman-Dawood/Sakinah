package com.sakinah.app.ui.components

import android.os.Handler
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.annotation.DrawableRes
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import com.sakinah.app.domain.model.AlarmPreferences
import com.sakinah.app.domain.model.AppLanguage
import com.sakinah.app.domain.model.AsrMethod
import com.sakinah.app.domain.model.CalculationMethod
import com.sakinah.app.domain.model.HighLatitudeRule
import com.sakinah.app.domain.model.PrayerName
import com.sakinah.app.domain.model.PrayerSchedule
import com.sakinah.app.domain.model.UserSettings
import com.sakinah.app.domain.prayer.HijriDateFormatter
import com.sakinah.app.ui.theme.AlarmLocalization
import com.sakinah.app.ui.theme.DimensionTokens
import com.sakinah.app.BuildConfig
import com.sakinah.app.ui.theme.InterDisplayFontFamily
import com.sakinah.app.ui.theme.SakinahLocalization

private enum class SettingsSubPage {
    NONE,
    ADJUSTMENT,
    ADVANCED_ADJUSTMENT,
    LANGUAGE,
    NOTIFICATIONS,
    OFFLINE_ASSETS,
    ABOUT,
    PRIVACY_POLICY,
    SOURCES_LICENSES
}

/**
 * Pure achromatic Settings experience organized into clear sections:
 * Prayer & Location, Language, Display & Calendar, and About Sakinah
 * (About, Privacy Policy, Sources & Licenses).
 */
@Composable
fun SettingsPage(
    settings: UserSettings,
    schedule: PrayerSchedule,
    hijriDate: HijriDateFormatter.HijriDateInfo,
    todayDate: java.time.LocalDate,
    isRaining: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleArabicNumerals: (Boolean) -> Unit,
    onToggle24Hour: (Boolean) -> Unit,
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
    onResetAdjustmentDefaults: () -> Unit,
    isCheckingForUpdates: Boolean = false,
    onCheckForUpdates: () -> Unit = {},
    isActive: Boolean = true,
    resetToRootTrigger: Int = 0,
    scrollToLocationTrigger: Int = 0,
    openNotificationsTrigger: Int = 0,
    modifier: Modifier = Modifier
) {
    var activeSubPage by remember { mutableStateOf(SettingsSubPage.NONE) }

    LaunchedEffect(resetToRootTrigger) {
        if (resetToRootTrigger > 0) {
            activeSubPage = SettingsSubPage.NONE
        }
    }

    LaunchedEffect(scrollToLocationTrigger) {
        if (scrollToLocationTrigger > 0) {
            activeSubPage = SettingsSubPage.NONE
        }
    }

    LaunchedEffect(openNotificationsTrigger) {
        if (openNotificationsTrigger > 0) {
            activeSubPage = SettingsSubPage.NOTIFICATIONS
        }
    }

    BackHandler(enabled = isActive && activeSubPage != SettingsSubPage.NONE) {
        activeSubPage = if (activeSubPage == SettingsSubPage.ADVANCED_ADJUSTMENT) {
            SettingsSubPage.ADJUSTMENT
        } else {
            SettingsSubPage.NONE
        }
    }

    Crossfade(
        targetState = activeSubPage,
        label = "settings_subpage_crossfade",
        modifier = modifier.fillMaxSize()
    ) { subPage ->
        when (subPage) {
            SettingsSubPage.ADJUSTMENT -> {
                PrayerTimeAdjustmentSubPage(
                    settings = settings,
                    isRaining = isRaining,
                    onBack = { activeSubPage = SettingsSubPage.NONE },
                    onOpenAdvanced = { activeSubPage = SettingsSubPage.ADVANCED_ADJUSTMENT },
                    onToggleAutoCalcMethod = onToggleAutoCalcMethod,
                    onSelectCalculationMethod = onSelectCalculationMethod,
                    onSelectAsrMethod = onSelectAsrMethod,
                    onToggle24Hour = onToggle24Hour,
                    onToggleTomorrowPrayers = onToggleTomorrowPrayers,
                    onToggleSupererogatory = onToggleSupererogatory,
                    onSetHijriOffset = onSetHijriOffset,
                    onResetDefaults = onResetAdjustmentDefaults
                )
            }

            SettingsSubPage.ADVANCED_ADJUSTMENT -> {
                AdvancedPrayerAdjustmentSubPage(
                    settings = settings,
                    isRaining = isRaining,
                    onBack = { activeSubPage = SettingsSubPage.ADJUSTMENT },
                    onToggleIsnaComparison = onToggleIsnaComparison,
                    onSelectHighLatRule = onSelectHighLatRule,
                    onToggleDaylightSaving = onToggleDaylightSaving,
                    onSetMinuteOffset = onSetMinuteOffset,
                    onResetDefaults = onResetAdjustmentDefaults
                )
            }

            SettingsSubPage.LANGUAGE -> {
                LanguageSettingsSubPage(
                    settings = settings,
                    isRaining = isRaining,
                    onBack = { activeSubPage = SettingsSubPage.NONE },
                    onSelectLanguage = onSelectLanguage,
                    onToggleArabicNumerals = onToggleArabicNumerals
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

            SettingsSubPage.OFFLINE_ASSETS -> {
                OfflineAssetsSubPage(
                    settings = settings,
                    isRaining = isRaining,
                    onBack = { activeSubPage = SettingsSubPage.NONE }
                )
            }

            SettingsSubPage.ABOUT -> {
                SettingsAboutSubPage(
                    language = settings.language,
                    isRaining = isRaining,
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
                    hijriDate = hijriDate,
                    todayDate = todayDate,
                    isRaining = isRaining,
                    scrollToLocationTrigger = scrollToLocationTrigger,
                    onToggleAutoLocation = onToggleAutoLocation,
                    onOpenCities = onOpenCities,
                    onOpenAdjustmentPage = { activeSubPage = SettingsSubPage.ADJUSTMENT },
                    onOpenLanguagePage = { activeSubPage = SettingsSubPage.LANGUAGE },
                    onOpenNotificationsPage = { activeSubPage = SettingsSubPage.NOTIFICATIONS },
                    onOpenOfflineAssetsPage = { activeSubPage = SettingsSubPage.OFFLINE_ASSETS },
                    onOpenAboutPage = { activeSubPage = SettingsSubPage.ABOUT },
                    onOpenPrivacyPage = { activeSubPage = SettingsSubPage.PRIVACY_POLICY },
                    onOpenSourcesPage = { activeSubPage = SettingsSubPage.SOURCES_LICENSES },
                    isCheckingForUpdates = isCheckingForUpdates,
                    onCheckForUpdates = onCheckForUpdates
                )
            }
        }
    }
}

@Composable
private fun SettingsOverviewPage(
    settings: UserSettings,
    hijriDate: HijriDateFormatter.HijriDateInfo,
    todayDate: java.time.LocalDate,
    isRaining: Boolean,
    scrollToLocationTrigger: Int,
    onToggleAutoLocation: (Boolean) -> Unit,
    onOpenCities: () -> Unit,
    onOpenAdjustmentPage: () -> Unit,
    onOpenLanguagePage: () -> Unit,
    onOpenNotificationsPage: () -> Unit,
    onOpenOfflineAssetsPage: () -> Unit,
    onOpenAboutPage: () -> Unit,
    onOpenPrivacyPage: () -> Unit,
    onOpenSourcesPage: () -> Unit,
    isCheckingForUpdates: Boolean,
    onCheckForUpdates: () -> Unit
) {
    val lang = settings.language
    val isAr = lang == AppLanguage.ARABIC
    val arNums = settings.useArabicNumerals
    val strings = SakinahLocalization.strings(lang)
    val alarmStrings = AlarmLocalization.strings(lang)
    fun dig(s: String): String = SakinahLocalization.digits(s, lang, arNums)

    val listState = rememberLazyListState()

    LaunchedEffect(scrollToLocationTrigger) {
        if (scrollToLocationTrigger > 0) {
            listState.animateScrollToItem(1)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(top = 28.dp, bottom = 122.dp, start = 18.dp, end = 18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item(key = "settings_header") {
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
                    fontSize = 44.sp,
                    lineHeight = 46.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.sp
                )
            }
        }

        // 1. PRAYER & LOCATION
        item(key = "settings_prayer_location") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsSectionLabel(if (isAr) "الصلاة والموقع" else "Prayer & Location")

                SakinahGlassCard(isRaining = isRaining) {
                    SettingsToggleItem(
                        title = strings.autoGeolocationTitle,
                        checked = settings.autoLocationEnabled,
                        onCheckedChange = onToggleAutoLocation
                    )

                    AnimatedVisibility(visible = !settings.autoLocationEnabled) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                            SettingsNavRow(
                                iconRes = SakinahIcons.MapPin,
                                title = strings.manualGeolocationLink,
                                subtitle = SakinahLocalization.formatPreciseLocation(
                                    name = settings.selectedLocation.name,
                                    country = settings.selectedLocation.country,
                                    language = lang
                                ),
                                onClick = onOpenCities
                            )
                        }
                    }
                }

                SakinahGlassCard(isRaining = isRaining) {
                    SettingsNavRow(
                        iconRes = SakinahIcons.Clock,
                        title = strings.prayerAdjustmentsTitle,
                        subtitle = settings.calculationMethod.localizedName(lang),
                        onClick = onOpenAdjustmentPage
                    )
                    HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                    SettingsNavRow(
                        iconRes = SakinahIcons.Bell,
                        title = alarmStrings.notificationsTitle,
                        subtitle = if (isAr) "الأذان والتنبيهات" else "Adhan & reminders",
                        onClick = onOpenNotificationsPage
                    )
                }
            }
        }

        // 2. LANGUAGE
        item(key = "settings_language") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsSectionLabel(strings.languageTitle)

                SakinahGlassCard(isRaining = isRaining) {
                    val langSubtitle = if (lang == AppLanguage.ARABIC && settings.useArabicNumerals) {
                        "${lang.displayName} · ${strings.arabicNumeralsTitle}"
                    } else {
                        lang.displayName
                    }
                    SettingsNavRow(
                        iconRes = SakinahIcons.Languages,
                        title = strings.languageTitle,
                        subtitle = langSubtitle,
                        onClick = onOpenLanguagePage
                    )
                }
            }
        }

        // 3. STORAGE & OFFLINE ASSETS
        item(key = "settings_offline_assets") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsSectionLabel(if (isAr) "التخزين والموارد" else "Storage & Offline")

                SakinahGlassCard(isRaining = isRaining) {
                    SettingsNavRow(
                        iconRes = SakinahIcons.Download,
                        title = if (isAr) "تنزيل الموارد" else "Offline Assets",
                        subtitle = if (isAr) "خطوط المصحف والتفسير والقرّاء" else "Mushaf fonts, Tafsir & reciters",
                        onClick = onOpenOfflineAssetsPage
                    )
                }
            }
        }

        // 3. ABOUT SAKINAH (About, Check for Updates, Privacy Policy, Sources & Licenses)
        item(key = "settings_about") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsSectionLabel(if (isAr) "حول سكينة" else "About Sakinah")

                SakinahGlassCard(isRaining = isRaining) {
                    SettingsNavRow(
                        iconRes = SakinahIcons.Info,
                        title = if (isAr) "حول التطبيق" else "About",
                        subtitle = if (isAr) {
                            "الإصدار ${dig(BuildConfig.VERSION_NAME)} · مفتوح المصدر"
                        } else {
                            "Version ${BuildConfig.VERSION_NAME} · Open source"
                        },
                        onClick = onOpenAboutPage
                    )
                    HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                    SettingsNavRow(
                        iconRes = SakinahIcons.Download,
                        title = if (isAr) "التحقق من التحديثات" else "Check for Updates",
                        subtitle = if (isCheckingForUpdates) {
                            if (isAr) "جارٍ التحقق…" else "Checking…"
                        } else {
                            if (isAr) "تحديث تلقائي عبر GitHub" else "Automatic updates via GitHub"
                        },
                        onClick = onCheckForUpdates
                    )
                    HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                    SettingsNavRow(
                        iconRes = SakinahIcons.ShieldCheck,
                        title = if (isAr) "سياسة الخصوصية" else "Privacy Policy",
                        subtitle = if (isAr) "بدون إعلانات · بدون تتبع · تخزين محلي" else "No ads · No tracking · Local storage",
                        onClick = onOpenPrivacyPage
                    )
                    HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                    SettingsNavRow(
                        iconRes = SakinahIcons.Scale,
                        title = if (isAr) "المصادر والتراخيص" else "Sources & Licenses",
                        subtitle = if (isAr) "القرآن والحديث والخرائط والأيقونات والخطوط" else "Quran, Hadith, maps, icons & fonts",
                        onClick = onOpenSourcesPage
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        color = DimensionTokens.Ash,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.sp,
        modifier = Modifier.padding(horizontal = 6.dp)
    )
}

@Composable
private fun SettingsNavRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String = "",
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp)
    ) {
        val badgeShape = RoundedCornerShape(10.dp)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(badgeShape)
                .background(Color.White.copy(alpha = 0.07f))
                .border(0.75.dp, DimensionTokens.HairlineDivider, badgeShape)
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = DimensionTokens.SnowWhite,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = DimensionTokens.SnowWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.sp
            )
            if (subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = DimensionTokens.Ash,
                    fontSize = 12.sp
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            painter = painterResource(id = SakinahIcons.CaretRight),
            contentDescription = null,
            tint = DimensionTokens.Ash,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun MinimalBackChevronButton(
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(DimensionTokens.RadiusPill)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(36.dp)
            .clip(shape)
            .background(DimensionTokens.Graphite.copy(alpha = 0.52f))
            .border(1.dp, DimensionTokens.HairlineBorder, shape)
            .clickable(onClick = onClick)
    ) {
        Icon(
            painter = painterResource(id = SakinahIcons.CaretLeft),
            contentDescription = null,
            tint = DimensionTokens.SnowWhite,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun MonochromeRadioIndicator(
    selected: Boolean
) {
    val circleShape = RoundedCornerShape(DimensionTokens.RadiusPill)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(18.dp)
            .clip(circleShape)
            .border(
                width = if (selected) 1.6.dp else 1.2.dp,
                color = if (selected) DimensionTokens.SnowWhite else DimensionTokens.HairlineBorder,
                shape = circleShape
            )
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(circleShape)
                    .background(DimensionTokens.SnowWhite)
            )
        }
    }
}

@Composable
private fun LanguageSettingsSubPage(
    settings: UserSettings,
    isRaining: Boolean,
    onBack: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleArabicNumerals: (Boolean) -> Unit
) {
    val lang = settings.language
    val isAr = lang == AppLanguage.ARABIC
    val strings = SakinahLocalization.strings(lang)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(top = 24.dp, bottom = 122.dp, start = 18.dp, end = 18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            MinimalBackChevronButton(onClick = onBack)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.languageTitle,
                    color = DimensionTokens.SnowWhite,
                    fontFamily = InterDisplayFontFamily,
                    fontSize = 25.sp,
                    lineHeight = 29.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.sp
                )
                Text(
                    text = if (isAr) "اختر لغة التطبيق والأرقام" else "Choose app language & numerals",
                    color = DimensionTokens.Ash,
                    fontSize = 12.5.sp
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingsSectionLabel(if (isAr) "لغة التطبيق" else "App Language")
            SakinahGlassCard(isRaining = isRaining) {
                AppLanguage.entries.forEachIndexed { index, option ->
                    if (index > 0) {
                        HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                    }
                    val selected = lang == option
                    val nativeSub = when (option) {
                        AppLanguage.ENGLISH -> if (isAr) "الإنجليزية" else "English"
                        AppLanguage.ARABIC -> if (isAr) "العربية" else "Arabic"
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectLanguage(option) }
                            .padding(vertical = 12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.displayName,
                                color = if (selected) DimensionTokens.SnowWhite else DimensionTokens.Bone,
                                fontSize = 15.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = nativeSub,
                                color = DimensionTokens.Ash,
                                fontSize = 12.sp
                            )
                        }
                        if (selected) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(RoundedCornerShape(DimensionTokens.RadiusPill))
                                    .background(DimensionTokens.SnowWhite)
                            ) {
                                Icon(
                                    painter = painterResource(id = SakinahIcons.Check),
                                    contentDescription = null,
                                    tint = DimensionTokens.Graphite,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(RoundedCornerShape(DimensionTokens.RadiusPill))
                                    .border(1.dp, DimensionTokens.HairlineBorder, RoundedCornerShape(DimensionTokens.RadiusPill))
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = lang == AppLanguage.ARABIC) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsSectionLabel("الأرقام")
                SakinahGlassCard(isRaining = isRaining) {
                    SettingsToggleItem(
                        title = strings.arabicNumeralsTitle,
                        subtitle = "استخدام الأرقام العربية المشرقية (٠١٢٣)",
                        checked = settings.useArabicNumerals,
                        onCheckedChange = onToggleArabicNumerals
                    )
                }
            }
        }
    }
}

/**
 * Dedicated Prayer Times Adjustment sub-page organized into clear, Sakinah-consistent sections:
 * Calculation Method (Automatic + expandable manual list), Asr Juristic School segmented selector,
 * and a dedicated Advanced Adjustments sub-page for High-Latitude, DST, ISNA, and minute offsets.
 */
@Composable
private fun PrayerTimeAdjustmentSubPage(
    settings: UserSettings,
    isRaining: Boolean,
    onBack: () -> Unit,
    onOpenAdvanced: () -> Unit,
    onToggleAutoCalcMethod: (Boolean) -> Unit,
    onSelectCalculationMethod: (CalculationMethod) -> Unit,
    onSelectAsrMethod: (AsrMethod) -> Unit,
    onToggle24Hour: (Boolean) -> Unit,
    onToggleTomorrowPrayers: (Boolean) -> Unit,
    onToggleSupererogatory: (Boolean) -> Unit,
    onSetHijriOffset: (Int) -> Unit,
    onResetDefaults: () -> Unit
) {
    val lang = settings.language
    val isAr = lang == AppLanguage.ARABIC
    val arNums = settings.useArabicNumerals
    val strings = SakinahLocalization.strings(lang)
    fun dig(s: String): String = SakinahLocalization.digits(s, lang, arNums)
    var showManualMethods by remember { mutableStateOf(!settings.autoCalculationMethod) }
    val pillShape = RoundedCornerShape(DimensionTokens.RadiusPill)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(top = 24.dp, bottom = 122.dp, start = 18.dp, end = 18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            MinimalBackChevronButton(onClick = onBack)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.prayerAdjustmentsTitle,
                    color = DimensionTokens.SnowWhite,
                    fontFamily = InterDisplayFontFamily,
                    fontSize = 25.sp,
                    lineHeight = 29.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.sp
                )
                Text(
                    text = if (isAr) "الحساب والعرض والتقويم" else "Calculation, display & calendar",
                    color = DimensionTokens.Ash,
                    fontSize = 12.5.sp
                )
            }
        }

        // 1. CALCULATION METHOD
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingsSectionLabel(if (isAr) "طريقة الحساب" else "Calculation Method")

            SakinahGlassCard(isRaining = isRaining) {
                SettingsToggleItem(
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
                        HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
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
                                    fontSize = 12.5.sp
                                )
                            }
                            Icon(
                                painter = painterResource(
                                    id = if (showManualMethods) SakinahIcons.CaretUp else SakinahIcons.CaretDown
                                ),
                                contentDescription = null,
                                tint = DimensionTokens.Ash,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        AnimatedVisibility(visible = showManualMethods) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                                CalculationMethod.entries.forEachIndexed { idx, method ->
                                    val selected = settings.calculationMethod == method
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onSelectCalculationMethod(method)
                                                showManualMethods = false
                                            }
                                            .padding(vertical = 11.dp)
                                    ) {
                                        MonochromeRadioIndicator(selected = selected)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = method.localizedName(lang),
                                                color = if (selected) DimensionTokens.SnowWhite else DimensionTokens.Bone,
                                                fontSize = 14.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                            )
                                            val detail = dig(
                                                if (method.ishaMinutesAfterMaghrib != null) {
                                                    "${PrayerName.FAJR.localizedName(lang)} ${method.fajrAngle}° · ${PrayerName.ISHA.localizedName(lang)} +${method.ishaMinutesAfterMaghrib}${strings.minShort}"
                                                } else {
                                                    "${PrayerName.FAJR.localizedName(lang)} ${method.fajrAngle}° · ${PrayerName.ISHA.localizedName(lang)} ${method.ishaAngle}°"
                                                }
                                            )
                                            Text(text = detail, color = DimensionTokens.Ash, fontSize = 11.5.sp)
                                        }
                                    }
                                    if (idx < CalculationMethod.entries.lastIndex) {
                                        HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. ASR JURISTIC SCHOOL
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingsSectionLabel(if (isAr) "مذهب صلاة العصر" else "Asr Juristic School")

            SakinahGlassCard(isRaining = isRaining) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    val options = listOf(
                        AsrMethod.STANDARD to (if (isAr) "الجمهور" else "Standard"),
                        AsrMethod.HANAFI to (if (isAr) "الحنفي" else "Hanafi")
                    )
                    options.forEach { (method, label) ->
                        val selected = settings.asrMethod == method
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(pillShape)
                                .background(if (selected) DimensionTokens.SnowWhite else Color.Transparent)
                                .border(
                                    1.dp,
                                    if (selected) DimensionTokens.SnowWhite else DimensionTokens.HairlineBorder,
                                    pillShape
                                )
                                .clickable { onSelectAsrMethod(method) }
                                .padding(vertical = 9.dp)
                        ) {
                            Text(
                                text = label,
                                color = if (selected) DimensionTokens.Graphite else DimensionTokens.Bone,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isAr) {
                        "الجمهور: الشافعي والمالكي والحنبلي · المذهب الحنفي يؤخر وقت صلاة العصر."
                    } else {
                        "Standard: Shafi'i, Maliki & Hanbali · Hanafi calculates Asr later."
                    },
                    color = DimensionTokens.Ash,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }
        }

        // 3. DISPLAY & CALENDAR
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingsSectionLabel(if (isAr) "العرض والتقويم" else "Display & Calendar")

            SakinahGlassCard(isRaining = isRaining) {
                SettingsToggleItem(
                    title = dig(strings.time12HourTitle),
                    checked = !settings.use24HourFormat,
                    onCheckedChange = { is12Hour -> onToggle24Hour(!is12Hour) }
                )

                HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)

                SettingsToggleItem(
                    title = strings.viewSupererogatoryTitle,
                    checked = settings.showSupererogatoryPrayers,
                    onCheckedChange = onToggleSupererogatory
                )

                HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                ) {
                    Text(
                        text = strings.adjustHijriDate,
                        color = DimensionTokens.Bone,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    StepperControl(
                        valueText = dig(
                            when {
                                settings.hijriDayOffset > 0 -> "+${settings.hijriDayOffset}${strings.dayShort}"
                                settings.hijriDayOffset < 0 -> "${settings.hijriDayOffset}${strings.dayShort}"
                                else -> "0${strings.dayShort}"
                            }
                        ),
                        onDecrement = { onSetHijriOffset(settings.hijriDayOffset - 1) },
                        onIncrement = { onSetHijriOffset(settings.hijriDayOffset + 1) },
                        canDecrement = settings.hijriDayOffset > -2,
                        canIncrement = settings.hijriDayOffset < 2
                    )
                }
            }
        }

        // 4. ADVANCED ADJUSTMENTS (SEPARATE SUB-PAGE)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingsSectionLabel(if (isAr) "متقدم" else "Advanced")

            SakinahGlassCard(isRaining = isRaining) {
                SettingsNavRow(
                    iconRes = SakinahIcons.GearSix,
                    title = if (isAr) "إعدادات متقدمة" else "Advanced Adjustments",
                    subtitle = if (isAr) "خطوط العرض العليا، التوقيت الصيفي، والتعديل بالدقائق"
                    else "High-latitude, DST, ISNA & minute offsets",
                    onClick = onOpenAdvanced
                )
            }
        }

        // 4. Subtle Reset to Defaults
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clip(pillShape)
                .background(DimensionTokens.Graphite.copy(alpha = 0.45f))
                .border(1.dp, DimensionTokens.HairlineBorder, pillShape)
                .clickable(onClick = onResetDefaults)
                .padding(vertical = 13.dp)
        ) {
            Text(
                text = strings.returnToDefaultSettings,
                color = DimensionTokens.Bone,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * Dedicated Advanced Prayer Adjustments sub-page for power-user controls:
 * High-Latitude Rule (radio group), Daylight Saving Time, ISNA Comparison, and Manual Minute Offsets.
 */
@Composable
private fun AdvancedPrayerAdjustmentSubPage(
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
    val pillShape = RoundedCornerShape(DimensionTokens.RadiusPill)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(top = 24.dp, bottom = 122.dp, start = 18.dp, end = 18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            MinimalBackChevronButton(onClick = onBack)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isAr) "إعدادات متقدمة" else "Advanced Adjustments",
                    color = DimensionTokens.SnowWhite,
                    fontFamily = InterDisplayFontFamily,
                    fontSize = 25.sp,
                    lineHeight = 29.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.sp
                )
                Text(
                    text = if (isAr) "خيارات دقيقة لحساب المواقيت" else "Fine-tune calculation parameters",
                    color = DimensionTokens.Ash,
                    fontSize = 12.5.sp
                )
            }
        }

        // 1. HIGH-LATITUDE RULE (clean radio selector)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingsSectionLabel(if (isAr) "قاعدة خطوط العرض العليا" else "High-Latitude Rule")

            SakinahGlassCard(isRaining = isRaining) {
                val rules = listOf(
                    HighLatitudeRule.ANGLE_BASED to strings.angleBasedMethodLabel,
                    HighLatitudeRule.SEVENTH_OF_NIGHT to strings.seventhNightMethodLabel,
                    HighLatitudeRule.MIDDLE_OF_NIGHT to strings.midnightMethodLabel
                )
                rules.forEachIndexed { idx, (rule, label) ->
                    val selected = settings.highLatitudeRule == rule
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectHighLatRule(rule) }
                            .padding(vertical = 11.dp)
                    ) {
                        MonochromeRadioIndicator(selected = selected)
                        Text(
                            text = label,
                            color = if (selected) DimensionTokens.SnowWhite else DimensionTokens.Bone,
                            fontSize = 14.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (idx < rules.lastIndex) {
                        HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                    }
                }
            }
        }

        // 2. TIME & COMPARISON (DST + ISNA)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingsSectionLabel(if (isAr) "التوقيت والمقارنة" else "Time & Comparison")

            SakinahGlassCard(isRaining = isRaining) {
                SettingsToggleItem(
                    title = strings.daylightSavingLabel,
                    subtitle = if (isAr) "إضافة ساعة واحدة لمواقيت الصلاة" else "Shift all prayer times by +1 hour",
                    checked = settings.daylightSavingEnabled,
                    onCheckedChange = onToggleDaylightSaving
                )
                HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                SettingsToggleItem(
                    title = if (isAr) "مقارنة مع تقويم ISNA" else "Compare with ISNA",
                    subtitle = if (isAr) "عرض وقت الفجر والعشاء وفق ISNA للمقارنة" else "Show ISNA Fajr & Isha alongside local times",
                    checked = settings.showIsnaComparison,
                    onCheckedChange = onToggleIsnaComparison
                )
            }
        }

        // 3. MANUAL MINUTE OFFSETS
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingsSectionLabel(strings.manualMinuteOffsetsTitle)

            SakinahGlassCard(isRaining = isRaining) {
                PrayerName.entries.forEachIndexed { idx, prayer ->
                    val offset = settings.minuteOffsets.offsetOf(prayer)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 11.dp)
                    ) {
                        Text(
                            text = prayer.localizedName(lang),
                            color = if (offset != 0) DimensionTokens.SnowWhite else DimensionTokens.Bone,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                        StepperControl(
                            valueText = dig(
                                when {
                                    offset > 0 -> "+$offset${strings.minShort}"
                                    offset < 0 -> "$offset${strings.minShort}"
                                    else -> "0${strings.minShort}"
                                }
                            ),
                            isModified = offset != 0,
                            onDecrement = { onSetMinuteOffset(prayer, offset - 1) },
                            onIncrement = { onSetMinuteOffset(prayer, offset + 1) },
                            canDecrement = offset > -30,
                            canIncrement = offset < 30
                        )
                    }
                    if (idx < PrayerName.entries.lastIndex) {
                        HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                    }
                }
            }
        }

        // 4. Reset to Defaults
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clip(pillShape)
                .background(DimensionTokens.Graphite.copy(alpha = 0.45f))
                .border(1.dp, DimensionTokens.HairlineBorder, pillShape)
                .clickable(onClick = onResetDefaults)
                .padding(vertical = 13.dp)
        ) {
            Text(
                text = strings.returnToDefaultSettings,
                color = DimensionTokens.Bone,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun CompactSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Text(
            text = title,
            color = DimensionTokens.Bone,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f).padding(end = 12.dp)
        )
        DimensionSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsToggleItem(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = DimensionTokens.Bone, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = DimensionTokens.Ash, fontSize = 12.sp, lineHeight = 16.sp)
            }
        }
        DimensionSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun StepperControl(
    valueText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    canDecrement: Boolean,
    canIncrement: Boolean,
    isModified: Boolean = false
) {
    val pillShape = RoundedCornerShape(DimensionTokens.RadiusPill)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(pillShape)
            .background(Color.White.copy(alpha = if (isModified) 0.10f else 0.05f))
            .border(
                width = 1.dp,
                color = if (isModified) DimensionTokens.SnowWhite.copy(alpha = 0.36f) else DimensionTokens.HairlineBorder,
                shape = pillShape
            )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 34.dp, height = 32.dp)
                .clickable(enabled = canDecrement, onClick = onDecrement)
        ) {
            Icon(
                painter = painterResource(id = SakinahIcons.Minus),
                contentDescription = null,
                tint = if (canDecrement) DimensionTokens.SnowWhite else DimensionTokens.Slate,
                modifier = Modifier.size(13.dp)
            )
        }

        Box(
            modifier = Modifier
                .width(1.dp)
                .height(14.dp)
                .background(DimensionTokens.HairlineDivider)
        )

        Text(
            text = valueText,
            color = if (isModified) DimensionTokens.SnowWhite else DimensionTokens.Ash,
            fontSize = 12.5.sp,
            fontWeight = if (isModified) FontWeight.SemiBold else FontWeight.Medium,
            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
            modifier = Modifier.width(42.dp),
            textAlign = TextAlign.Center
        )

        Box(
            modifier = Modifier
                .width(1.dp)
                .height(14.dp)
                .background(DimensionTokens.HairlineDivider)
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 34.dp, height = 32.dp)
                .clickable(enabled = canIncrement, onClick = onIncrement)
        ) {
            Icon(
                painter = painterResource(id = SakinahIcons.Plus),
                contentDescription = null,
                tint = if (canIncrement) DimensionTokens.SnowWhite else DimensionTokens.Slate,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

private data class SettingsInfoSection(
    val heading: String,
    val body: String,
    val linkLabel: String? = null,
    val linkUrl: String? = null
)

@Composable
private fun SettingsInfoPageShell(
    title: String,
    isRaining: Boolean,
    onBack: () -> Unit,
    sections: List<SettingsInfoSection>
) {
    val uriHandler = LocalUriHandler.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(top = 24.dp, bottom = 122.dp, start = 18.dp, end = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            MinimalBackChevronButton(onClick = onBack)
            Text(
                text = title,
                color = DimensionTokens.SnowWhite,
                fontFamily = InterDisplayFontFamily,
                fontSize = 26.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.sp,
                modifier = Modifier.weight(1f)
            )
        }

        sections.forEach { section ->
            SakinahGlassCard(isRaining = isRaining) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = section.heading,
                        color = DimensionTokens.SnowWhite,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = section.body,
                        color = DimensionTokens.Ash,
                        fontSize = 13.5.sp,
                        lineHeight = 21.sp
                    )
                    if (section.linkLabel != null && section.linkUrl != null) {
                        Spacer(Modifier.height(2.dp))
                        val linkShape = RoundedCornerShape(12.dp)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(linkShape)
                                .background(DimensionTokens.SnowWhite.copy(alpha = 0.07f))
                                .border(0.75.dp, DimensionTokens.HairlineBorder, linkShape)
                                .clickable {
                                    runCatching { uriHandler.openUri(section.linkUrl) }
                                }
                                .padding(horizontal = 14.dp, vertical = 11.dp)
                        ) {
                            Text(
                                text = section.linkLabel,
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
}

@Composable
private fun SettingsAboutSubPage(
    language: AppLanguage,
    isRaining: Boolean,
    onBack: () -> Unit
) {
    val isAr = language == AppLanguage.ARABIC
    val repoUrl = "https://github.com/Sulaiman-Dawood/Sakinah"
    SettingsInfoPageShell(
        title = if (isAr) "حول سكينة" else "About Sakinah",
        isRaining = isRaining,
        onBack = onBack,
        sections = if (isAr) {
            listOf(
                SettingsInfoSection(
                    heading = "سكينة · الإصدار ${BuildConfig.VERSION_NAME}",
                    body = "تطبيق أندرويد مفتوح المصدر يجمع الأدوات الإسلامية اليومية في مكان واحد: مواقيت الصلاة، المصحف الشريف، التلاوات الصوتية، الأذكار، الأدعية، الرقية الشرعية، القبلة، المساجد القريبة، وأدوات الشاشة الرئيسية. مجاني بالكامل وبدون إعلانات أو تسجيل دخول."
                ),
                SettingsInfoSection(
                    heading = "آلية العمل",
                    body = "تُحسب مواقيت الصلاة واتجاه القبلة محلياً على جهازك، كما تعمل الأذكار والأدعية والرقية والسبحة دون اتصال بالإنترنت. يُستخدم الاتصال فقط عند تشغيل التلاوات، أو تحميل صفحات المصحف، أو البحث عن المدن والمساجد القريبة."
                ),
                SettingsInfoSection(
                    heading = "الكود المصدري",
                    body = "تطبيق سكينة مفتوح المصدر على GitHub. يمكنك مراجعة الكود المصدري أو الإبلاغ عن المشكلات ومتابعة التحديثات عبر المستودع.",
                    linkLabel = "github.com/Sulaiman-Dawood/Sakinah",
                    linkUrl = repoUrl
                )
            )
        } else {
            listOf(
                SettingsInfoSection(
                    heading = "Sakinah · v${BuildConfig.VERSION_NAME}",
                    body = "An open-source Android app for daily Islamic utilities: accurate prayer times, the King Fahd Mushaf, Quran audio recitation, Athkar, Dua, Ruqyah, Qibla compass, nearby mosques, and home screen widgets. Free to use, with no ads or accounts."
                ),
                SettingsInfoSection(
                    heading = "How It Works",
                    body = "Prayer times and Qibla direction are calculated locally on your device using standard astronomical formulas. Athkar, Dua, Ruqyah, and the Tasbeeh counter work offline. Internet is only used when streaming recitations, loading Mushaf pages, searching cities, or looking up nearby mosques."
                ),
                SettingsInfoSection(
                    heading = "Source Code",
                    body = "Sakinah is open source on GitHub. Review the code, report issues, or follow updates on the repository.",
                    linkLabel = "github.com/Sulaiman-Dawood/Sakinah",
                    linkUrl = repoUrl
                )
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
    SettingsInfoPageShell(
        title = if (isAr) "سياسة الخصوصية" else "Privacy Policy",
        isRaining = isRaining,
        onBack = onBack,
        sections = if (isAr) {
            listOf(
                SettingsInfoSection(
                    heading = "البيانات المحفوظة على جهازك",
                    body = "لا يتطلب تطبيق سكينة إنشاء حساب ولا يجمع أي بيانات شخصية. تُحفظ الإعدادات، والمحفوظات، وتقدم الختمة، وتنبيهات الصلاة محلياً على جهازك فقط. لا يحتوي التطبيق على إعلانات أو أدوات تحليل أو تتبع."
                ),
                SettingsInfoSection(
                    heading = "الموقع الجغرافي",
                    body = "يُستخدم إذن الموقع فقط لحساب مواقيت الصلاة، وتحديد اتجاه القبلة، وإظهار المساجد القريبة، وحالة الطقس لخلفية السماء، مع إمكانية اختيار المدينة يدوياً من الإعدادات. لا يتم حفظ سجل لمواقعك على أي خادم."
                ),
                SettingsInfoSection(
                    heading = "الاتصالات الشبكية",
                    body = "تتصل بعض الميزات مباشرة بخدمات عامة عند استخدامها: OpenStreetMap و Overpass و Photon للبحث عن المدن والمساجد القريبة، و Open-Meteo لحالة الطقس، و Quran.com API لصفحات المصحف، و EveryAyah و Islamic Network للتلاوات الصوتية، دون إرسال أي معرّف شخصي."
                )
            )
        } else {
            listOf(
                SettingsInfoSection(
                    heading = "Data Stored on Your Device",
                    body = "Sakinah does not require an account and does not collect personal information. Settings, bookmarks, Khatmah progress, and prayer alarm preferences are stored locally on your device only. There are no ads, analytics, or third-party tracking SDKs."
                ),
                SettingsInfoSection(
                    heading = "Location",
                    body = "Location permission is used only to calculate prayer times, find the Qibla direction, locate nearby mosques, and fetch local weather for the sky background. You can also set your city manually in Settings. Coordinates are not logged or stored on any Sakinah server."
                ),
                SettingsInfoSection(
                    heading = "Network Requests",
                    body = "Some features connect directly to public APIs when used: OpenStreetMap / Overpass and Photon for city search and nearby mosques, Open-Meteo for sky weather, Quran.com API for Mushaf pages, and EveryAyah / Islamic Network for Quran audio. No user IDs or tracking tokens are sent with these requests."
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
    SettingsInfoPageShell(
        title = if (isAr) "المصادر والتراخيص" else "Sources & Licenses",
        isRaining = isRaining,
        onBack = onBack,
        sections = if (isAr) {
            listOf(
                SettingsInfoSection(
                    heading = "القرآن الكريم والتلاوات",
                    body = "صفحات ونصوص المصحف: مجمع الملك فهد لطباعة المصحف الشريف (QCF V1) عبر Quran.com API. التفسير: التفسير الميسر والمختصر. التلاوات الصوتية (٢٠ قارئاً برواية حفص): EveryAyah و Islamic Network."
                ),
                SettingsInfoSection(
                    heading = "الأذكار والأدعية والرقية",
                    body = "نصوص من القرآن الكريم وصحيح البخاري وصحيح مسلم والسنن وحصن المسلم، بالاعتماد على قواعد بيانات مفتوحة (rn0x/Adhkar-json و fitrahive/dua-dhikr)."
                ),
                SettingsInfoSection(
                    heading = "الخرائط والموقع والطقس",
                    body = "بيانات المساجد القريبة والبحث عن المدن: مساهمو OpenStreetMap (رخصة ODbL) و Overpass API و Photon. بيانات الطقس: Open-Meteo."
                ),
                SettingsInfoSection(
                    heading = "الأيقونات والخطوط",
                    body = "الأيقونات: Lucide Icons (رخصة ISC). خط الواجهة: Inter (رخصة SIL Open Font License 1.1)."
                )
            )
        } else {
            listOf(
                SettingsInfoSection(
                    heading = "Quran & Audio",
                    body = "Mushaf pages and verse text: King Fahd Glorious Quran Printing Complex (QCF V1) via Quran.com API. Tafsir: Al-Muyassar and Al-Mukhtasar. Audio recitations (20 Hafs reciters): EveryAyah and Islamic Network."
                ),
                SettingsInfoSection(
                    heading = "Athkar, Dua & Ruqyah",
                    body = "Texts sourced from the Quran, Sahih al-Bukhari, Sahih Muslim, the Sunan collections, and Hisn al-Muslim, compiled using open datasets (rn0x/Adhkar-json and fitrahive/dua-dhikr)."
                ),
                SettingsInfoSection(
                    heading = "Maps, Geolocation & Weather",
                    body = "Nearby mosque listings and geocoding: OpenStreetMap contributors (ODbL), Overpass API, and Photon. Sky weather data: Open-Meteo."
                ),
                SettingsInfoSection(
                    heading = "Icons & Fonts",
                    body = "Icons: Lucide Icons (ISC License). UI font: Inter (SIL Open Font License 1.1)."
                )
            )
        }
    )
}
