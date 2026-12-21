package com.sakinah.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.sakinah.app.data.audio.AthanAudioPreviewPlayer
import com.sakinah.app.domain.model.AlarmPreferences
import com.sakinah.app.domain.model.AppLanguage
import com.sakinah.app.domain.model.PrayerAlertSound
import com.sakinah.app.domain.model.PrayerName
import com.sakinah.app.domain.model.PrayerSchedule
import com.sakinah.app.domain.model.UserSettings
import com.sakinah.app.ui.theme.AlarmLocalization
import com.sakinah.app.ui.theme.AlarmStrings
import com.sakinah.app.ui.theme.DimensionTokens
import com.sakinah.app.ui.theme.InterDisplayFontFamily
import com.sakinah.app.ui.theme.LocalAdaptiveMetrics
import com.sakinah.app.ui.theme.SakinahLocalization
import com.sakinah.app.ui.theme.adaptiveContentWidth
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZonedDateTime

private sealed class ActiveNotificationSheet {
    data class Prayer(val prayer: PrayerName) : ActiveNotificationSheet()
    data object FajrSunrise : ActiveNotificationSheet()
    data object Khatmah : ActiveNotificationSheet()
    data object Kahf : ActiveNotificationSheet()
    data object Mulk : ActiveNotificationSheet()
    data object Baqarah : ActiveNotificationSheet()
    data object MorningAthkar : ActiveNotificationSheet()
    data object EveningAthkar : ActiveNotificationSheet()
    data object SleepAthkar : ActiveNotificationSheet()
    data object Salawat : ActiveNotificationSheet()
    data object ShortAthkar : ActiveNotificationSheet()
    data object Duha : ActiveNotificationSheet()
    data object Witr : ActiveNotificationSheet()
    data object FridayLastHour : ActiveNotificationSheet()
    data object Suhoor : ActiveNotificationSheet()
    data object MonThuFasting : ActiveNotificationSheet()
    data object WhiteDaysFasting : ActiveNotificationSheet()
}

private data class PreviewNotificationBanner(
    val title: String,
    val body: String
)

private val SheetBg = Color(0xFF121212)
private val SheetCardBg = Color(0xFF1A1A1A)
private val SheetBorder = Color(0xFF2A2A2A)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmsPage(
    settings: UserSettings,
    schedule: PrayerSchedule,
    isRaining: Boolean,
    onToggleMasterNotifications: (Boolean) -> Unit,
    onUpdateAlarmPreferences: ((AlarmPreferences) -> AlarmPreferences) -> Unit,
    onTogglePersistentNotification: (Boolean) -> Unit = {},
    onRequestNotificationPermission: () -> Unit = {},
    permissionRefreshTrigger: Int = 0,
    openKhatmahSheetTrigger: Int = 0,
    onBack: (() -> Unit)? = null
) {
    val lang = settings.language
    val isAr = lang == AppLanguage.ARABIC
    val arNums = settings.useArabicNumerals
    val use24h = settings.use24HourFormat
    val strings = AlarmLocalization.strings(lang)
    val prefs = settings.alarmPreferences
    val masterOn = settings.notificationsEnabled
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    DisposableEffect(Unit) {
        onDispose { AthanAudioPreviewPlayer.stop() }
    }

    fun dig(s: String): String = SakinahLocalization.digits(s, lang, arNums)
    fun fmtHm(hour: Int, minute: Int): String {
        val dummy = ZonedDateTime.of(
            schedule.date,
            LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59)),
            schedule.location.zone
        )
        return SakinahLocalization.formatTime(dummy, use24h, lang, arNums)
    }

    var activeSheet by remember { mutableStateOf<ActiveNotificationSheet?>(null) }
    var previewBanner by remember { mutableStateOf<PreviewNotificationBanner?>(null) }

    LaunchedEffect(openKhatmahSheetTrigger) {
        if (openKhatmahSheetTrigger > 0) {
            activeSheet = ActiveNotificationSheet.Khatmah
        }
    }

    LaunchedEffect(previewBanner) {
        if (previewBanner != null) {
            delay(3200L)
            previewBanner = null
        }
    }

    fun triggerPreview(title: String, body: String, sound: PrayerAlertSound? = PrayerAlertSound.SYSTEM_DEFAULT) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        previewBanner = PreviewNotificationBanner(title, body)
        if (sound != null) {
            AthanAudioPreviewPlayer.playPrayerSoundPreview(context, sound)
        }
    }

    fun prayerStatus(prayer: PrayerName): String {
        if (!masterOn) return strings.statusOff
        val cfg = prefs.configFor(prayer)
        return when {
            cfg.atTimeEnabled && cfg.beforeEnabled -> dig(strings.statusAtTimeAndBefore(cfg.beforeMinutes))
            cfg.atTimeEnabled -> strings.statusAtTime
            cfg.beforeEnabled -> dig(strings.statusBeforeOnly(cfg.beforeMinutes))
            else -> strings.statusOff
        }
    }

    val metrics = LocalAdaptiveMetrics.current
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .adaptiveContentWidth(metrics.contentMaxWidth)
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    top = if (metrics.isCompactHeight) 16.dp else 22.dp,
                    bottom = 24.dp,
                    start = metrics.horizontalPadding,
                    end = metrics.horizontalPadding
                ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Unified Sub-Page Header
            SettingsSubPageHeader(
                title = strings.notificationsTitle,
                subtitle = null,
                onBack = onBack
            )

            // Paused banner card (matching top of Screenshot 2 when notifications are off)
            if (!masterOn) {
                SakinahGlassCard(isRaining = isRaining) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AlarmIconBadge(SakinahIcons.BellSlash, active = false)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.notificationsPausedTitle,
                                    color = DimensionTokens.SnowWhite,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = strings.notificationsPausedBody,
                                    color = DimensionTokens.Ash,
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                        val ctaShape = RoundedCornerShape(14.dp)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(ctaShape)
                                .background(DimensionTokens.SnowWhite)
                                .clickable { onToggleMasterNotifications(true) }
                                .padding(vertical = 12.dp)
                        ) {
                            Text(
                                text = strings.enableNotificationsCta,
                                color = DimensionTokens.Graphite,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Section 0: Always-On Permanent Prayer Notification Bar
            val isBatteryUnrestricted = remember(permissionRefreshTrigger) {
                com.sakinah.app.data.notification.PersistentPrayerService.isIgnoringBatteryOptimizations(context)
            }
            val liveNow = ZonedDateTime.now(schedule.location.zone)
            val liveActive = remember(schedule, liveNow.minute) {
                com.sakinah.app.domain.prayer.PrayerTimeCalculator.calculateActivePrayer(liveNow, schedule)
            }
            val liveHijri = remember(schedule.date, settings.hijriDayOffset) {
                com.sakinah.app.domain.prayer.HijriDateFormatter.format(schedule.date, settings.hijriDayOffset)
            }
            NotificationSectionGroup(
                title = if (isAr) "إشعار الصلاة الدائم" else "Live Prayer Bar",
                isRaining = isRaining
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp)
                ) {
                    AlarmIconBadge(SakinahIcons.MoonStars, active = settings.persistentNotificationEnabled)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isAr) "الإشعار الدائم بالخلفية" else "Always-On Prayer Bar",
                            color = DimensionTokens.SnowWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isAr) "الصلاة القادمة والعدّاد والتاريخ في شريط الإشعارات"
                            else "Next prayer, countdown & date in status bar",
                            color = DimensionTokens.Ash,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                    DimensionSwitch(
                        checked = settings.persistentNotificationEnabled,
                        onCheckedChange = { enabled ->
                            onTogglePersistentNotification(enabled)
                        }
                    )
                }

                AnimatedVisibility(visible = settings.persistentNotificationEnabled) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                        val totalMins = ((liveActive.remainingMillis + 59_999L) / 60_000L).coerceAtLeast(1L)
                        val rh = totalMins / 60L
                        val rm = totalMins % 60L
                        val remStr = if (isAr) {
                            if (rh > 0 && rm > 0) dig("متبقي $rh س $rm د")
                            else if (rh > 0) dig("متبقي $rh س")
                            else dig("متبقي $rm د")
                        } else {
                            if (rh > 0 && rm > 0) "In ${rh}h ${rm}m"
                            else if (rh > 0) "In ${rh}h"
                            else "In ${rm}m"
                        }
                        val nextName = liveActive.nextPrayerName.localizedName(lang, liveActive.nextPrayerTime.dayOfWeek == DayOfWeek.FRIDAY)
                        val nextTimeStr = SakinahLocalization.formatTime(liveActive.nextPrayerTime, use24h, lang, arNums)
                        val hijriStr = dig(if (isAr) "${liveHijri.day} ${liveHijri.arabicMonthName}" else "${liveHijri.day} ${liveHijri.monthName}")
                        val previewShape = RoundedCornerShape(14.dp)
                        Column(
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp)
                                .clip(previewShape)
                                .background(Color.White.copy(alpha = 0.06f))
                                .border(0.75.dp, DimensionTokens.HairlineBorder, previewShape)
                                .padding(horizontal = 13.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "$nextName · $nextTimeStr",
                                color = DimensionTokens.SnowWhite,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                            )
                            Text(
                                text = "$remStr · $hijriStr",
                                color = DimensionTokens.Ash,
                                fontSize = 12.sp,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                            )
                        }

                        HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isBatteryUnrestricted) {
                                    com.sakinah.app.data.notification.PersistentPrayerService
                                        .requestIgnoreBatteryOptimizations(context)
                                }
                                .padding(vertical = 11.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isAr) "التشغيل المستمر بالخلفية" else "Unrestricted Background",
                                    color = DimensionTokens.Bone,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = if (isBatteryUnrestricted) {
                                        if (isAr) "مفعّل — لن يوقف النظام الإشعار الدائم" else "Active — system won't pause the live bar"
                                    } else {
                                        if (isAr) "استثنِ سكينة من توفير البطارية لبقاء الإشعار دائماً" else "Exclude Sakinah from battery limits to stay live"
                                    },
                                    color = DimensionTokens.Ash,
                                    fontSize = 11.5.sp
                                )
                            }
                            val chipShape = RoundedCornerShape(DimensionTokens.RadiusPill)
                            Box(
                                modifier = Modifier
                                    .clip(chipShape)
                                    .background(
                                        if (isBatteryUnrestricted) Color.White.copy(alpha = 0.12f)
                                        else DimensionTokens.SnowWhite
                                    )
                                    .padding(horizontal = 11.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = if (isBatteryUnrestricted) {
                                        if (isAr) "مفعّل ✓" else "Active ✓"
                                    } else {
                                        if (isAr) "سماح" else "Allow"
                                    },
                                    color = if (isBatteryUnrestricted) DimensionTokens.SnowWhite else DimensionTokens.Graphite,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Section 1: Prayer Times (6 prayers + Fajr & Sunrise Schedule)
            NotificationSectionGroup(title = strings.secPrayerTimes, isRaining = isRaining) {
                PrayerName.entries.forEachIndexed { idx, prayer ->
                    if (idx > 0) HorizontalDivider(thickness = 1.dp, color = DimensionTokens.HairlineDivider)
                    val cfg = prefs.configFor(prayer)
                    NotificationItemRow(
                        iconRes = SakinahIcons.Clock,
                        title = prayer.localizedName(lang),
                        subtitle = prayerStatus(prayer),
                        active = masterOn && (cfg.atTimeEnabled || cfg.beforeEnabled),
                        onClick = { activeSheet = ActiveNotificationSheet.Prayer(prayer) }
                    )
                }
                HorizontalDivider(thickness = 1.dp, color = DimensionTokens.HairlineDivider)
                NotificationItemRow(
                    iconRes = SakinahIcons.Sun,
                    title = strings.fajrSunriseTitle,
                    subtitle = if (masterOn && prefs.fajrSunriseScheduleEnabled) {
                        dig(strings.statusDailyAt(fmtHm(0, 0)))
                    } else {
                        strings.statusOff
                    },
                    active = masterOn && prefs.fajrSunriseScheduleEnabled,
                    onClick = { activeSheet = ActiveNotificationSheet.FajrSunrise }
                )
            }

            // Section 1B: Silent During Prayer (Do Not Disturb automation)
            val dndPolicyGranted = remember(permissionRefreshTrigger) {
                val nm = context.getSystemService(android.content.Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
                nm?.isNotificationPolicyAccessGranted == true
            }
            var pendingEnableSilentDuringPrayer by remember { mutableStateOf(false) }
            LaunchedEffect(permissionRefreshTrigger, dndPolicyGranted) {
                if (pendingEnableSilentDuringPrayer) {
                    pendingEnableSilentDuringPrayer = false
                    onUpdateAlarmPreferences { it.copy(silentDuringPrayerEnabled = dndPolicyGranted) }
                } else if (prefs.silentDuringPrayerEnabled && !dndPolicyGranted) {
                    onUpdateAlarmPreferences { it.copy(silentDuringPrayerEnabled = false) }
                }
            }
            SettingsGroupCard(
                title = if (isAr) "الصامت أثناء الصلاة" else "Silent During Prayer",
                footer = if (prefs.silentDuringPrayerEnabled) {
                    if (isAr) {
                        "يتفعّل مباشرةً بعد الأذان حتى لا يُخفي تنبيه الصلاة، ثم يعيد حالة عدم الإزعاج السابقة تلقائياً."
                    } else {
                        "Activates right after Adhan so your prayer notification still alerts you, then restores your previous Do Not Disturb state automatically."
                    }
                } else null,
                isRaining = isRaining
            ) {
                SettingsSwitchRow(
                    title = if (isAr) "تفعيل الصامت أثناء الصلاة" else "Enable Silent During Prayer",
                    subtitle = if (isAr) {
                        "تفعيل عدم الإزعاج تلقائياً وقت الصلاة"
                    } else {
                        "Auto Do Not Disturb during prayer"
                    },
                    checked = prefs.silentDuringPrayerEnabled && dndPolicyGranted,
                    onCheckedChange = { enabled ->
                        if (enabled && !dndPolicyGranted) {
                            pendingEnableSilentDuringPrayer = true
                            runCatching {
                                val intent = android.content.Intent(
                                    android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS
                                ).apply {
                                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            }
                        } else {
                            pendingEnableSilentDuringPrayer = false
                            onUpdateAlarmPreferences { it.copy(silentDuringPrayerEnabled = enabled) }
                        }
                    }
                )

                AnimatedVisibility(visible = prefs.silentDuringPrayerEnabled) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsRowDivider()
                        SettingsStatusActionRow(
                            title = if (isAr) "السماح بالوصول إلى عدم الإزعاج" else "Allow Do Not Disturb Access",
                            actionLabel = if (dndPolicyGranted) {
                                if (isAr) "مفعّل ✓" else "Allowed ✓"
                            } else {
                                if (isAr) "سماح" else "Allow"
                            },
                            isGrantedOrActive = dndPolicyGranted,
                            onClick = {
                                runCatching {
                                    val intent = android.content.Intent(
                                        android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS
                                    ).apply {
                                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                }
                            }
                        )

                        SettingsRowDivider()
                        val durationMins = prefs.silentDurationMinutes.coerceIn(5, 60)
                        SettingsStepperRow(
                            title = if (isAr) "مدة الصامت بعد الأذان" else "Silent Duration After Adhan",
                            valueText = if (isAr) "${dig(durationMins.toString())} د" else "${dig(durationMins.toString())} min",
                            isModified = durationMins != 20,
                            canDecrement = durationMins > 5,
                            canIncrement = durationMins < 60,
                            onDecrement = {
                                onUpdateAlarmPreferences {
                                    it.copy(silentDurationMinutes = (durationMins - 5).coerceAtLeast(5))
                                }
                            },
                            onIncrement = {
                                onUpdateAlarmPreferences {
                                    it.copy(silentDurationMinutes = (durationMins + 5).coerceAtMost(60))
                                }
                            }
                        )

                        val silentTargets = listOf(
                            PrayerName.FAJR,
                            PrayerName.DHUHR,
                            PrayerName.ASR,
                            PrayerName.MAGHRIB,
                            PrayerName.ISHA
                        )
                        silentTargets.forEach { prayer ->
                            SettingsRowDivider()
                            val checked = prefs.silentPrayers.contains(prayer)
                            SettingsSwitchRow(
                                title = prayer.localizedName(lang),
                                checked = checked,
                                onCheckedChange = { isOn ->
                                    onUpdateAlarmPreferences { cur ->
                                        val next = if (isOn) cur.silentPrayers + prayer else cur.silentPrayers - prayer
                                        cur.copy(silentPrayers = next)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Section 2: Quran (Khatmah, Al-Kahf, Al-Mulk, Al-Baqarah)
            NotificationSectionGroup(title = strings.secQuran, isRaining = isRaining) {
                val khatmahStatus = when {
                    !masterOn || !prefs.khatmahReminderEnabled -> strings.statusOff
                    prefs.khatmahFollowUpEnabled -> "${fmtHm(prefs.khatmahReminderHour, prefs.khatmahReminderMinute)} · ${fmtHm(prefs.khatmahFollowUpHour, prefs.khatmahFollowUpMinute)}"
                    else -> fmtHm(prefs.khatmahReminderHour, prefs.khatmahReminderMinute)
                }
                NotificationItemRow(
                    iconRes = SakinahIcons.BookOpenText,
                    title = strings.khatmahTitle,
                    subtitle = khatmahStatus,
                    active = masterOn && prefs.khatmahReminderEnabled,
                    onClick = { activeSheet = ActiveNotificationSheet.Khatmah }
                )
                HorizontalDivider(thickness = 1.dp, color = DimensionTokens.HairlineDivider)
                NotificationItemRow(
                    iconRes = SakinahIcons.BookmarkSimpleFill,
                    title = strings.kahfTitle,
                    subtitle = if (masterOn && prefs.kahfEnabled) dig(strings.statusFridayAt(fmtHm(prefs.kahfHour, prefs.kahfMinute))) else strings.statusOff,
                    active = masterOn && prefs.kahfEnabled,
                    onClick = { activeSheet = ActiveNotificationSheet.Kahf }
                )
                HorizontalDivider(thickness = 1.dp, color = DimensionTokens.HairlineDivider)
                NotificationItemRow(
                    iconRes = SakinahIcons.BookmarkSimpleFill,
                    title = strings.mulkTitle,
                    subtitle = if (masterOn && prefs.mulkEnabled) fmtHm(prefs.mulkHour, prefs.mulkMinute) else strings.statusOff,
                    active = masterOn && prefs.mulkEnabled,
                    onClick = { activeSheet = ActiveNotificationSheet.Mulk }
                )
                HorizontalDivider(thickness = 1.dp, color = DimensionTokens.HairlineDivider)
                NotificationItemRow(
                    iconRes = SakinahIcons.BookmarkSimpleFill,
                    title = strings.baqarahTitle,
                    subtitle = if (masterOn && prefs.baqarahEnabled) fmtHm(prefs.baqarahHour, prefs.baqarahMinute) else strings.statusOff,
                    active = masterOn && prefs.baqarahEnabled,
                    onClick = { activeSheet = ActiveNotificationSheet.Baqarah }
                )
            }

            // Section 3: Athkar (Morning, Evening, Sleep, Salawat, Short Athkar & Duas)
            NotificationSectionGroup(title = strings.secAthkar, isRaining = isRaining) {
                NotificationItemRow(
                    iconRes = SakinahIcons.Sun,
                    title = strings.morningAthkarTitle,
                    subtitle = if (masterOn && prefs.morningAthkarEnabled) fmtHm(prefs.morningAthkarHour, prefs.morningAthkarMinute) else strings.statusOff,
                    active = masterOn && prefs.morningAthkarEnabled,
                    onClick = { activeSheet = ActiveNotificationSheet.MorningAthkar }
                )
                HorizontalDivider(thickness = 1.dp, color = DimensionTokens.HairlineDivider)
                NotificationItemRow(
                    iconRes = SakinahIcons.MoonStars,
                    title = strings.eveningAthkarTitle,
                    subtitle = if (masterOn && prefs.eveningAthkarEnabled) fmtHm(prefs.eveningAthkarHour, prefs.eveningAthkarMinute) else strings.statusOff,
                    active = masterOn && prefs.eveningAthkarEnabled,
                    onClick = { activeSheet = ActiveNotificationSheet.EveningAthkar }
                )
                HorizontalDivider(thickness = 1.dp, color = DimensionTokens.HairlineDivider)
                NotificationItemRow(
                    iconRes = SakinahIcons.MoonStars,
                    title = strings.sleepAthkarTitle,
                    subtitle = if (masterOn && prefs.sleepAthkarEnabled) fmtHm(prefs.sleepAthkarHour, prefs.sleepAthkarMinute) else strings.statusOff,
                    active = masterOn && prefs.sleepAthkarEnabled,
                    onClick = { activeSheet = ActiveNotificationSheet.SleepAthkar }
                )
                HorizontalDivider(thickness = 1.dp, color = DimensionTokens.HairlineDivider)
                NotificationItemRow(
                    iconRes = SakinahIcons.FileText,
                    title = strings.salawatTitle,
                    subtitle = if (masterOn && prefs.salawatEnabled) strings.statusRandomOnce else strings.statusOff,
                    active = masterOn && prefs.salawatEnabled,
                    onClick = { activeSheet = ActiveNotificationSheet.Salawat }
                )
                HorizontalDivider(thickness = 1.dp, color = DimensionTokens.HairlineDivider)
                NotificationItemRow(
                    iconRes = SakinahIcons.FileText,
                    title = strings.shortAthkarTitle,
                    subtitle = if (masterOn && prefs.shortAthkarEnabled) dig(strings.statusDailyCount(prefs.shortAthkarDailyCount)) else strings.statusOff,
                    active = masterOn && prefs.shortAthkarEnabled,
                    onClick = { activeSheet = ActiveNotificationSheet.ShortAthkar }
                )
            }

            // Section 4: Worship Reminders (Duha, Witr, Last Hour of Friday)
            NotificationSectionGroup(title = strings.secWorship, isRaining = isRaining) {
                NotificationItemRow(
                    iconRes = SakinahIcons.Sun,
                    title = strings.duhaTitle,
                    subtitle = if (masterOn && prefs.dhuhaEnabled) fmtHm(prefs.dhuhaHour, prefs.dhuhaMinute) else strings.statusOff,
                    active = masterOn && prefs.dhuhaEnabled,
                    onClick = { activeSheet = ActiveNotificationSheet.Duha }
                )
                HorizontalDivider(thickness = 1.dp, color = DimensionTokens.HairlineDivider)
                NotificationItemRow(
                    iconRes = SakinahIcons.MoonStars,
                    title = strings.witrTitle,
                    subtitle = if (masterOn && prefs.witrEnabled) fmtHm(prefs.witrHour, prefs.witrMinute) else strings.statusOff,
                    active = masterOn && prefs.witrEnabled,
                    onClick = { activeSheet = ActiveNotificationSheet.Witr }
                )
                HorizontalDivider(thickness = 1.dp, color = DimensionTokens.HairlineDivider)
                NotificationItemRow(
                    iconRes = SakinahIcons.FileText,
                    title = strings.fridayLastHourTitle,
                    subtitle = if (masterOn && prefs.fridayLastHourEnabled) dig(strings.statusBeforeFridayMaghrib) else strings.statusOff,
                    active = masterOn && prefs.fridayLastHourEnabled,
                    onClick = { activeSheet = ActiveNotificationSheet.FridayLastHour }
                )
            }

            // Section 5: Fasting (Ramadan Suhoor, Mon & Thu, White Days)
            NotificationSectionGroup(title = strings.secFasting, isRaining = isRaining) {
                NotificationItemRow(
                    iconRes = SakinahIcons.ForkKnife,
                    title = strings.suhoorTitle,
                    subtitle = if (masterOn && prefs.suhoorEnabled) dig(strings.statusBeforeFajr(prefs.suhoorLeadMinutes)) else strings.statusOff,
                    active = masterOn && prefs.suhoorEnabled,
                    onClick = { activeSheet = ActiveNotificationSheet.Suhoor }
                )
                HorizontalDivider(thickness = 1.dp, color = DimensionTokens.HairlineDivider)
                NotificationItemRow(
                    iconRes = SakinahIcons.ForkKnife,
                    title = strings.monThuTitle,
                    subtitle = if (masterOn && prefs.monThuFastingEnabled) dig(strings.statusMonThuSummary) else strings.statusOff,
                    active = masterOn && prefs.monThuFastingEnabled,
                    onClick = { activeSheet = ActiveNotificationSheet.MonThuFasting }
                )
                HorizontalDivider(thickness = 1.dp, color = DimensionTokens.HairlineDivider)
                NotificationItemRow(
                    iconRes = SakinahIcons.CalendarDots,
                    title = strings.whiteDaysTitle,
                    subtitle = if (masterOn && prefs.whiteDaysFastingEnabled) dig(strings.statusWhiteDaysSummary) else strings.statusOff,
                    active = masterOn && prefs.whiteDaysFastingEnabled,
                    onClick = { activeSheet = ActiveNotificationSheet.WhiteDaysFasting }
                )
            }
        }

        // Authentic in-app Notification Preview Banner
        AnimatedVisibility(
            visible = previewBanner != null,
            enter = fadeIn() + slideInVertically(initialOffsetY = { -it }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { -it }),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            previewBanner?.let { banner ->
                val shape = RoundedCornerShape(18.dp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(Color(0xF21A1A1A))
                        .border(1.dp, DimensionTokens.HairlineStrong, shape)
                        .clickable {
                            AthanAudioPreviewPlayer.stop()
                            previewBanner = null
                        }
                        .padding(horizontal = 16.dp, vertical = 13.dp)
                ) {
                    AlarmIconBadge(SakinahIcons.Bell, active = true)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${strings.previewBannerPrefix} · ${banner.title}",
                            color = DimensionTokens.SnowWhite,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = banner.body,
                            color = DimensionTokens.Ash,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    // Active Bottom Sheet per notification row (Screenshots 3–12)
    val sheet = activeSheet
    if (sheet != null) {
        NotificationDetailBottomSheet(
            sheet = sheet,
            prefs = prefs,
            schedule = schedule,
            lang = lang,
            arNums = arNums,
            use24h = use24h,
            strings = strings,
            onDismiss = {
                AthanAudioPreviewPlayer.stop()
                activeSheet = null
            },
            onEnsureMasterOn = { if (!masterOn) onToggleMasterNotifications(true) },
            onUpdatePrefs = onUpdateAlarmPreferences,
            onPreviewWithSound = ::triggerPreview
        )
    }
}

@Composable
private fun NotificationSectionGroup(
    title: String,
    isRaining: Boolean,
    content: @Composable () -> Unit
) {
    SettingsGroupCard(title = title, isRaining = isRaining) {
        content()
    }
}

@Composable
private fun NotificationItemRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    active: Boolean,
    onClick: () -> Unit
) {
    SettingsNavItem(
        iconRes = iconRes,
        title = title,
        subtitle = subtitle,
        emphasizedIcon = active,
        onClick = onClick
    )
}

@Composable
private fun AlarmIconBadge(
    @DrawableRes iconRes: Int,
    active: Boolean
) {
    SettingsIconBadge(iconRes = iconRes, emphasized = active)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotificationDetailBottomSheet(
    sheet: ActiveNotificationSheet,
    prefs: AlarmPreferences,
    schedule: PrayerSchedule,
    lang: AppLanguage,
    arNums: Boolean,
    use24h: Boolean,
    strings: AlarmStrings,
    onDismiss: () -> Unit,
    onEnsureMasterOn: () -> Unit,
    onUpdatePrefs: ((AlarmPreferences) -> AlarmPreferences) -> Unit,
    onPreviewWithSound: (String, String, PrayerAlertSound?) -> Unit
) {
    fun onPreview(title: String, body: String, sound: PrayerAlertSound? = PrayerAlertSound.SYSTEM_DEFAULT) {
        onPreviewWithSound(title, body, sound)
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    fun dig(s: String): String = SakinahLocalization.digits(s, lang, arNums)
    fun fmtHm(hour: Int, minute: Int): String {
        val dummy = ZonedDateTime.of(
            schedule.date,
            LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59)),
            schedule.location.zone
        )
        return SakinahLocalization.formatTime(dummy, use24h, lang, arNums)
    }

    // Shared sub-dialogs for time picker & radio pickers
    var timePickerSpec by remember { mutableStateOf<Triple<Int, Int, (Int, Int) -> Unit>?>(null) }
    var radioDialogSpec by remember { mutableStateOf<Triple<String, List<Pair<String, () -> Unit>>, Int>?>(null) }

    val sheetTitle = when (sheet) {
        is ActiveNotificationSheet.Prayer -> sheet.prayer.localizedName(lang)
        ActiveNotificationSheet.FajrSunrise -> strings.fajrSunriseTitle
        ActiveNotificationSheet.Khatmah -> strings.khatmahTitle
        ActiveNotificationSheet.Kahf -> strings.kahfTitle
        ActiveNotificationSheet.Mulk -> strings.mulkTitle
        ActiveNotificationSheet.Baqarah -> strings.baqarahTitle
        ActiveNotificationSheet.MorningAthkar -> strings.morningAthkarTitle
        ActiveNotificationSheet.EveningAthkar -> strings.eveningAthkarTitle
        ActiveNotificationSheet.SleepAthkar -> strings.sleepAthkarTitle
        ActiveNotificationSheet.Salawat -> strings.salawatTitle
        ActiveNotificationSheet.ShortAthkar -> strings.shortAthkarTitle
        ActiveNotificationSheet.Duha -> strings.duhaTitle
        ActiveNotificationSheet.Witr -> strings.witrTitle
        ActiveNotificationSheet.FridayLastHour -> strings.fridayLastHourTitle
        ActiveNotificationSheet.Suhoor -> strings.suhoorTitle
        ActiveNotificationSheet.MonThuFasting -> strings.monThuTitle
        ActiveNotificationSheet.WhiteDaysFasting -> strings.whiteDaysTitle
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SheetBg,
        contentColor = DimensionTokens.SnowWhite,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.28f))
            )
        }
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            // Centered title + X close button
            Box(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = sheetTitle,
                    color = DimensionTokens.SnowWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.Center)
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss)
                ) {
                    Icon(
                        painter = painterResource(id = SakinahIcons.Close),
                        contentDescription = strings.sheetCancel,
                        tint = DimensionTokens.Bone,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            when (sheet) {
                is ActiveNotificationSheet.Prayer -> {
                    val prayer = sheet.prayer
                    val cfg = prefs.configFor(prayer)
                    val prayerTimeStr = SakinahLocalization.formatTime(schedule.timeOf(prayer), use24h, lang, arNums)

                    SheetSectionLabel(strings.sheetTimingSection)
                    SheetCard {
                        SheetToggleRow(
                            label = strings.sheetAtPrayerTime,
                            checked = cfg.atTimeEnabled,
                            onCheckedChange = { on ->
                                if (on) onEnsureMasterOn()
                                onUpdatePrefs { p ->
                                    val m = p.prayerConfigs.toMutableMap()
                                    m[prayer] = cfg.copy(atTimeEnabled = on)
                                    p.copy(prayerConfigs = m)
                                }
                            }
                        )
                        HorizontalDivider(thickness = 1.dp, color = SheetBorder)
                        SheetToggleRow(
                            label = strings.sheetBeforePrayerTime,
                            checked = cfg.beforeEnabled,
                            onCheckedChange = { on ->
                                if (on) onEnsureMasterOn()
                                onUpdatePrefs { p ->
                                    val m = p.prayerConfigs.toMutableMap()
                                    m[prayer] = cfg.copy(beforeEnabled = on)
                                    p.copy(prayerConfigs = m)
                                }
                            }
                        )
                        HorizontalDivider(thickness = 1.dp, color = SheetBorder)
                        val leadOpts = listOf(5, 10, 15, 20, 30)
                        SheetValueRow(
                            label = strings.sheetLeadDuration,
                            value = dig(strings.sheetMinutesOption(cfg.beforeMinutes)),
                            onClick = {
                                radioDialogSpec = Triple(
                                    strings.sheetLeadDuration,
                                    leadOpts.map { m ->
                                        dig(strings.sheetMinutesOption(m)) to {
                                            onEnsureMasterOn()
                                            onUpdatePrefs { p ->
                                                val map = p.prayerConfigs.toMutableMap()
                                                map[prayer] = cfg.copy(beforeEnabled = true, beforeMinutes = m)
                                                p.copy(prayerConfigs = map)
                                            }
                                        }
                                    },
                                    leadOpts.indexOf(cfg.beforeMinutes).coerceAtLeast(0)
                                )
                            }
                        )
                    }

                    SheetSectionLabel(strings.sheetAtPrayerTime)
                    SheetCard {
                        val sounds = if (prayer.isObligatory) {
                            PrayerAlertSound.entries
                        } else {
                            listOf(PrayerAlertSound.SYSTEM_DEFAULT, PrayerAlertSound.SILENT)
                        }
                        val activeSound = if (cfg.sound in sounds) cfg.sound else PrayerAlertSound.SYSTEM_DEFAULT
                        SheetValueRow(
                            label = strings.sheetSound,
                            value = activeSound.localizedName(lang),
                            onClick = {
                                radioDialogSpec = Triple(
                                    strings.sheetSound,
                                    sounds.map { s ->
                                        s.localizedName(lang) to {
                                            onUpdatePrefs { p ->
                                                val map = p.prayerConfigs.toMutableMap()
                                                map[prayer] = cfg.copy(sound = s)
                                                p.copy(prayerConfigs = map)
                                            }
                                        }
                                    },
                                    sounds.indexOf(activeSound).coerceAtLeast(0)
                                )
                            }
                        )
                        HorizontalDivider(thickness = 1.dp, color = SheetBorder)
                        SheetPreviewRow(
                            label = strings.sheetPreviewNotification,
                            onClick = {
                                val isFri = schedule.date.dayOfWeek == DayOfWeek.FRIDAY
                                val pName = prayer.localizedName(lang, isFri)
                                val msg = if (lang == AppLanguage.ARABIC) {
                                    "حان الآن موعد صلاة $pName · $prayerTimeStr"
                                } else {
                                    "It is now time for $pName · $prayerTimeStr"
                                }
                                onPreview(pName, msg, activeSound)
                            }
                        )
                    }

                    SheetSectionLabel(strings.sheetBeforePrayerTime)
                    SheetCard {
                        SheetPreviewRow(
                            label = strings.sheetPreviewNotification,
                            onClick = {
                                val isFri = schedule.date.dayOfWeek == DayOfWeek.FRIDAY
                                val pName = prayer.localizedName(lang, isFri)
                                val msg = if (lang == AppLanguage.ARABIC) {
                                    dig("يتبقى ${cfg.beforeMinutes} دقائق على $pName · $prayerTimeStr")
                                } else {
                                    "${cfg.beforeMinutes} minutes until $pName · $prayerTimeStr"
                                }
                                onPreview(pName, msg)
                            }
                        )
                    }

                    // Full-width solid white "Apply to All" button (Screenshot 3)
                    val btnShape = RoundedCornerShape(14.dp)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(btnShape)
                            .background(DimensionTokens.SnowWhite)
                            .clickable {
                                onUpdatePrefs { p ->
                                    val updatedMap = PrayerName.entries.associateWith { cfg }
                                    p.copy(prayerConfigs = updatedMap)
                                }
                                onPreview(strings.secPrayerTimes, strings.sheetAppliedToAll, null)
                            }
                            .padding(vertical = 14.dp)
                    ) {
                        Text(
                            text = strings.sheetApplyToAll,
                            color = DimensionTokens.Graphite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                ActiveNotificationSheet.FajrSunrise -> {
                    SimpleFootnoteSheetBody(
                        strings = strings,
                        enabled = prefs.fajrSunriseScheduleEnabled,
                        footnote = dig(strings.fajrSunriseFootnote),
                        onToggle = { on ->
                            if (on) onEnsureMasterOn()
                            onUpdatePrefs { it.copy(fajrSunriseScheduleEnabled = on) }
                        },
                        onPreview = {
                            val fStr = SakinahLocalization.formatTime(schedule.fajr, use24h, lang, arNums)
                            val sStr = SakinahLocalization.formatTime(schedule.sunrise, use24h, lang, arNums)
                            val body = if (lang == AppLanguage.ARABIC) "الفجر $fStr · الشروق $sStr" else "Fajr $fStr · Sunrise $sStr"
                            onPreview(strings.fajrSunriseTitle, body)
                        }
                    )
                }

                ActiveNotificationSheet.Khatmah -> {
                    SheetSectionLabel(strings.sheetNotificationsSection)
                    SheetCard {
                        SheetToggleRow(
                            label = strings.sheetEnabled,
                            checked = prefs.khatmahReminderEnabled,
                            onCheckedChange = { on ->
                                if (on) onEnsureMasterOn()
                                onUpdatePrefs { it.copy(khatmahReminderEnabled = on) }
                            }
                        )
                    }
                    SheetFootnote(strings.khatmahFootnote)

                    SheetSectionLabel(strings.sheetDailyReminderSection)
                    SheetCard {
                        SheetValueRow(
                            label = strings.sheetTimeLabel,
                            value = fmtHm(prefs.khatmahReminderHour, prefs.khatmahReminderMinute),
                            onClick = {
                                timePickerSpec = Triple(prefs.khatmahReminderHour, prefs.khatmahReminderMinute) { h, m ->
                                    onEnsureMasterOn()
                                    onUpdatePrefs { it.copy(khatmahReminderEnabled = true, khatmahReminderHour = h, khatmahReminderMinute = m) }
                                }
                            }
                        )
                    }

                    SheetSectionLabel(strings.sheetEveningFollowUpSection)
                    SheetCard {
                        SheetToggleRow(
                            label = strings.sheetFollowUpToggle,
                            checked = prefs.khatmahFollowUpEnabled,
                            onCheckedChange = { on ->
                                if (on) onEnsureMasterOn()
                                onUpdatePrefs { it.copy(khatmahReminderEnabled = if (on) true else it.khatmahReminderEnabled, khatmahFollowUpEnabled = on) }
                            }
                        )
                        HorizontalDivider(thickness = 1.dp, color = SheetBorder)
                        SheetValueRow(
                            label = strings.sheetTimeLabel,
                            value = fmtHm(prefs.khatmahFollowUpHour, prefs.khatmahFollowUpMinute),
                            onClick = {
                                timePickerSpec = Triple(prefs.khatmahFollowUpHour, prefs.khatmahFollowUpMinute) { h, m ->
                                    onEnsureMasterOn()
                                    onUpdatePrefs {
                                        it.copy(
                                            khatmahReminderEnabled = true,
                                            khatmahFollowUpEnabled = true,
                                            khatmahFollowUpHour = h,
                                            khatmahFollowUpMinute = m
                                        )
                                    }
                                }
                            }
                        )
                    }

                    SheetSectionLabel(strings.sheetDailyReminderSection)
                    SheetCard {
                        SheetPreviewRow(
                            label = strings.sheetPreviewNotification,
                            onClick = {
                                val msg = if (lang == AppLanguage.ARABIC) "حان وقت وردك اليومي من القرآن الكريم." else "Time for your daily Quran Khatmah Wird."
                                onPreview(strings.khatmahTitle, msg)
                            }
                        )
                    }

                    SheetSectionLabel(strings.sheetEveningFollowUpSection)
                    SheetCard {
                        SheetPreviewRow(
                            label = strings.sheetPreviewNotification,
                            onClick = {
                                val msg = if (lang == AppLanguage.ARABIC) "تذكير مسائي: لا تنسَ إتمام ورد اليوم قبل النوم." else "Evening follow-up: complete today's Wird before sleep."
                                onPreview(strings.sheetEveningFollowUpSection, msg)
                            }
                        )
                    }
                }

                ActiveNotificationSheet.Kahf -> {
                    TimeBasedSheetBody(
                        strings = strings,
                        enabled = prefs.kahfEnabled,
                        timeText = fmtHm(prefs.kahfHour, prefs.kahfMinute),
                        onToggle = { on -> if (on) onEnsureMasterOn(); onUpdatePrefs { it.copy(kahfEnabled = on) } },
                        onPickTime = {
                            timePickerSpec = Triple(prefs.kahfHour, prefs.kahfMinute) { h, m ->
                                onEnsureMasterOn()
                                onUpdatePrefs { it.copy(kahfEnabled = true, kahfHour = h, kahfMinute = m) }
                            }
                        },
                        onPreview = {
                            val msg = if (lang == AppLanguage.ARABIC) "نور ما بين الجمعتين · اقرأ سورة الكهف اليوم." else "A light between two Fridays — recite Surah Al-Kahf."
                            onPreview(strings.kahfTitle, msg)
                        }
                    )
                }

                ActiveNotificationSheet.Mulk -> {
                    TimeBasedSheetBody(
                        strings = strings,
                        enabled = prefs.mulkEnabled,
                        timeText = fmtHm(prefs.mulkHour, prefs.mulkMinute),
                        onToggle = { on -> if (on) onEnsureMasterOn(); onUpdatePrefs { it.copy(mulkEnabled = on) } },
                        onPickTime = {
                            timePickerSpec = Triple(prefs.mulkHour, prefs.mulkMinute) { h, m ->
                                onEnsureMasterOn()
                                onUpdatePrefs { it.copy(mulkEnabled = true, mulkHour = h, mulkMinute = m) }
                            }
                        },
                        onPreview = {
                            val msg = if (lang == AppLanguage.ARABIC) "لا تنسَ قراءة سورة الملك قبل النوم." else "Recite Surah Al-Mulk before sleep tonight."
                            onPreview(strings.mulkTitle, msg)
                        }
                    )
                }

                ActiveNotificationSheet.Baqarah -> {
                    TimeBasedSheetBody(
                        strings = strings,
                        enabled = prefs.baqarahEnabled,
                        timeText = fmtHm(prefs.baqarahHour, prefs.baqarahMinute),
                        onToggle = { on -> if (on) onEnsureMasterOn(); onUpdatePrefs { it.copy(baqarahEnabled = on) } },
                        onPickTime = {
                            timePickerSpec = Triple(prefs.baqarahHour, prefs.baqarahMinute) { h, m ->
                                onEnsureMasterOn()
                                onUpdatePrefs { it.copy(baqarahEnabled = true, baqarahHour = h, baqarahMinute = m) }
                            }
                        },
                        onPreview = {
                            val msg = if (lang == AppLanguage.ARABIC) "تذكير بقراءة سورة البقرة في البيت." else "Daily reminder to recite Surah Al-Baqarah."
                            onPreview(strings.baqarahTitle, msg)
                        }
                    )
                }

                ActiveNotificationSheet.MorningAthkar -> {
                    TimeBasedSheetBody(
                        strings = strings,
                        enabled = prefs.morningAthkarEnabled,
                        timeText = fmtHm(prefs.morningAthkarHour, prefs.morningAthkarMinute),
                        onToggle = { on -> if (on) onEnsureMasterOn(); onUpdatePrefs { it.copy(morningAthkarEnabled = on) } },
                        onPickTime = {
                            timePickerSpec = Triple(prefs.morningAthkarHour, prefs.morningAthkarMinute) { h, m ->
                                onEnsureMasterOn()
                                onUpdatePrefs { it.copy(morningAthkarEnabled = true, morningAthkarHour = h, morningAthkarMinute = m) }
                            }
                        },
                        onPreview = {
                            val msg = if (lang == AppLanguage.ARABIC) "ابدأ يومك بأذكار الصباح وحصّن نفسك." else "Begin your morning with remembrance of Allah."
                            onPreview(strings.morningAthkarTitle, msg)
                        }
                    )
                }

                ActiveNotificationSheet.EveningAthkar -> {
                    TimeBasedSheetBody(
                        strings = strings,
                        enabled = prefs.eveningAthkarEnabled,
                        timeText = fmtHm(prefs.eveningAthkarHour, prefs.eveningAthkarMinute),
                        onToggle = { on -> if (on) onEnsureMasterOn(); onUpdatePrefs { it.copy(eveningAthkarEnabled = on) } },
                        onPickTime = {
                            timePickerSpec = Triple(prefs.eveningAthkarHour, prefs.eveningAthkarMinute) { h, m ->
                                onEnsureMasterOn()
                                onUpdatePrefs { it.copy(eveningAthkarEnabled = true, eveningAthkarHour = h, eveningAthkarMinute = m) }
                            }
                        },
                        onPreview = {
                            val msg = if (lang == AppLanguage.ARABIC) "حان وقت أذكار المساء." else "Time for your Evening Athkar."
                            onPreview(strings.eveningAthkarTitle, msg)
                        }
                    )
                }

                ActiveNotificationSheet.SleepAthkar -> {
                    TimeBasedSheetBody(
                        strings = strings,
                        enabled = prefs.sleepAthkarEnabled,
                        timeText = fmtHm(prefs.sleepAthkarHour, prefs.sleepAthkarMinute),
                        onToggle = { on -> if (on) onEnsureMasterOn(); onUpdatePrefs { it.copy(sleepAthkarEnabled = on) } },
                        onPickTime = {
                            timePickerSpec = Triple(prefs.sleepAthkarHour, prefs.sleepAthkarMinute) { h, m ->
                                onEnsureMasterOn()
                                onUpdatePrefs { it.copy(sleepAthkarEnabled = true, sleepAthkarHour = h, sleepAthkarMinute = m) }
                            }
                        },
                        onPreview = {
                            val msg = if (lang == AppLanguage.ARABIC) "اختم ليلتك بأذكار النوم." else "End your night with Sleep Athkar."
                            onPreview(strings.sleepAthkarTitle, msg)
                        }
                    )
                }

                ActiveNotificationSheet.Salawat -> {
                    SimpleFootnoteSheetBody(
                        strings = strings,
                        enabled = prefs.salawatEnabled,
                        footnote = dig(strings.salawatFootnote),
                        onToggle = { on -> if (on) onEnsureMasterOn(); onUpdatePrefs { it.copy(salawatEnabled = on) } },
                        onPreview = {
                            val msg = if (lang == AppLanguage.ARABIC) "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ ﷺ." else "Send blessings upon Prophet Muhammad ﷺ."
                            onPreview(strings.salawatTitle, msg)
                        }
                    )
                }

                ActiveNotificationSheet.ShortAthkar -> {
                    val countOpts = listOf(1, 2, 3, 5, 7)
                    SheetSectionLabel(strings.sheetNotificationsSection)
                    SheetCard {
                        SheetToggleRow(
                            label = strings.sheetEnabled,
                            checked = prefs.shortAthkarEnabled,
                            onCheckedChange = { on -> if (on) onEnsureMasterOn(); onUpdatePrefs { it.copy(shortAthkarEnabled = on) } }
                        )
                        HorizontalDivider(thickness = 1.dp, color = SheetBorder)
                        SheetValueRow(
                            label = strings.sheetDailyCountLabel,
                            value = dig(prefs.shortAthkarDailyCount.toString()),
                            onClick = {
                                radioDialogSpec = Triple(
                                    strings.sheetDailyCountLabel,
                                    countOpts.map { c ->
                                        dig(strings.statusDailyCount(c)) to {
                                            onEnsureMasterOn()
                                            onUpdatePrefs { it.copy(shortAthkarEnabled = true, shortAthkarDailyCount = c) }
                                        }
                                    },
                                    countOpts.indexOf(prefs.shortAthkarDailyCount).coerceAtLeast(0)
                                )
                            }
                        )
                    }
                    SheetFootnote(dig(strings.shortAthkarFootnote))
                    SheetCard {
                        SheetPreviewRow(
                            label = strings.sheetPreviewNotification,
                            onClick = {
                                val msg = if (lang == AppLanguage.ARABIC) "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ." else "SubhanAllahi wa bihamdihi, SubhanAllahil-Azim."
                                onPreview(strings.shortAthkarTitle, msg)
                            }
                        )
                    }
                }

                ActiveNotificationSheet.Duha -> {
                    TimeBasedSheetBody(
                        strings = strings,
                        enabled = prefs.dhuhaEnabled,
                        timeText = fmtHm(prefs.dhuhaHour, prefs.dhuhaMinute),
                        onToggle = { on -> if (on) onEnsureMasterOn(); onUpdatePrefs { it.copy(dhuhaEnabled = on) } },
                        onPickTime = {
                            timePickerSpec = Triple(prefs.dhuhaHour, prefs.dhuhaMinute) { h, m ->
                                onEnsureMasterOn()
                                onUpdatePrefs { it.copy(dhuhaEnabled = true, dhuhaHour = h, dhuhaMinute = m) }
                            }
                        },
                        onPreview = {
                            val msg = if (lang == AppLanguage.ARABIC) "تذكير بصلاة الضحى · صدقة عن كل مفصل." else "Reminder to pray Duha."
                            onPreview(strings.duhaTitle, msg)
                        }
                    )
                }

                ActiveNotificationSheet.Witr -> {
                    TimeBasedSheetBody(
                        strings = strings,
                        enabled = prefs.witrEnabled,
                        timeText = fmtHm(prefs.witrHour, prefs.witrMinute),
                        onToggle = { on -> if (on) onEnsureMasterOn(); onUpdatePrefs { it.copy(witrEnabled = on) } },
                        onPickTime = {
                            timePickerSpec = Triple(prefs.witrHour, prefs.witrMinute) { h, m ->
                                onEnsureMasterOn()
                                onUpdatePrefs { it.copy(witrEnabled = true, witrHour = h, witrMinute = m) }
                            }
                        },
                        onPreview = {
                            val msg = if (lang == AppLanguage.ARABIC) "اجعل آخر صلاتك بالليل وتراً." else "Make Witr the final prayer of your night."
                            onPreview(strings.witrTitle, msg)
                        }
                    )
                }

                ActiveNotificationSheet.FridayLastHour -> {
                    SimpleFootnoteSheetBody(
                        strings = strings,
                        enabled = prefs.fridayLastHourEnabled,
                        footnote = dig(strings.fridayLastHourFootnote),
                        onToggle = { on -> if (on) onEnsureMasterOn(); onUpdatePrefs { it.copy(fridayLastHourEnabled = on) } },
                        onPreview = {
                            val msg = if (lang == AppLanguage.ARABIC) "ساعة الاستجابة قبل مغرب يوم الجمعة · أكثر من الدعاء." else "The blessed final hour before Friday Maghrib — make dua."
                            onPreview(strings.fridayLastHourTitle, msg)
                        }
                    )
                }

                ActiveNotificationSheet.Suhoor -> {
                    val leadOpts = listOf(30, 45, 60, 90)
                    SheetSectionLabel(strings.sheetNotificationsSection)
                    SheetCard {
                        SheetToggleRow(
                            label = strings.sheetEnabled,
                            checked = prefs.suhoorEnabled,
                            onCheckedChange = { on -> if (on) onEnsureMasterOn(); onUpdatePrefs { it.copy(suhoorEnabled = on) } }
                        )
                        HorizontalDivider(thickness = 1.dp, color = SheetBorder)
                        SheetValueRow(
                            label = strings.sheetLeadDuration,
                            value = dig(strings.statusBeforeFajr(prefs.suhoorLeadMinutes)),
                            onClick = {
                                radioDialogSpec = Triple(
                                    strings.sheetLeadDuration,
                                    leadOpts.map { m ->
                                        dig(strings.statusBeforeFajr(m)) to {
                                            onEnsureMasterOn()
                                            onUpdatePrefs { it.copy(suhoorEnabled = true, suhoorLeadMinutes = m) }
                                        }
                                    },
                                    leadOpts.indexOf(prefs.suhoorLeadMinutes).coerceAtLeast(0)
                                )
                            }
                        )
                    }
                    SheetCard {
                        SheetPreviewRow(
                            label = strings.sheetPreviewNotification,
                            onClick = {
                                val msg = if (lang == AppLanguage.ARABIC) "تسحّروا فإن في السحور بركة." else "Eat Suhoor, for indeed there is blessing in Suhoor."
                                onPreview(strings.suhoorTitle, msg)
                            }
                        )
                    }
                }

                ActiveNotificationSheet.MonThuFasting -> {
                    SimpleFootnoteSheetBody(
                        strings = strings,
                        enabled = prefs.monThuFastingEnabled,
                        footnote = dig(strings.monThuFootnote),
                        onToggle = { on -> if (on) onEnsureMasterOn(); onUpdatePrefs { it.copy(monThuFastingEnabled = on) } },
                        onPreview = {
                            val msg = if (lang == AppLanguage.ARABIC) "تذكير بصيام سنة الغد (الاثنين / الخميس)." else "Reminder to fast tomorrow (Monday / Thursday Sunnah)."
                            onPreview(strings.monThuTitle, msg)
                        }
                    )
                }

                ActiveNotificationSheet.WhiteDaysFasting -> {
                    SimpleFootnoteSheetBody(
                        strings = strings,
                        enabled = prefs.whiteDaysFastingEnabled,
                        footnote = dig(strings.whiteDaysFootnote),
                        onToggle = { on -> if (on) onEnsureMasterOn(); onUpdatePrefs { it.copy(whiteDaysFastingEnabled = on) } },
                        onPreview = {
                            val msg = if (lang == AppLanguage.ARABIC) "تذكير بصيام الأيام البيض (13 و14 و15 من الشهر الهجري)." else "Reminder for the White Days fasting (13th, 14th, 15th)."
                            onPreview(strings.whiteDaysTitle, msg)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }

    // Time picker dialog
    timePickerSpec?.let { (initH, initM, onConfirm) ->
        AlarmTimePickerDialog(
            title = strings.sheetTimeLabel,
            initialHour = initH,
            initialMinute = initM,
            cancelLabel = strings.sheetCancel,
            doneLabel = strings.sheetDone,
            lang = lang,
            arNums = arNums,
            onDismiss = { timePickerSpec = null },
            onConfirm = { h, m ->
                timePickerSpec = null
                onConfirm(h, m)
            }
        )
    }

    // Radio selection dialog
    radioDialogSpec?.let { (title, items, selectedIdx) ->
        AlarmRadioDialog(
            title = title,
            items = items,
            selectedIdx = selectedIdx,
            cancelLabel = strings.sheetCancel,
            onDismiss = { radioDialogSpec = null }
        )
    }
}

@Composable
private fun TimeBasedSheetBody(
    strings: AlarmStrings,
    enabled: Boolean,
    timeText: String,
    onToggle: (Boolean) -> Unit,
    onPickTime: () -> Unit,
    onPreview: () -> Unit
) {
    SheetSectionLabel(strings.sheetNotificationsSection)
    SheetCard {
        SheetToggleRow(label = strings.sheetEnabled, checked = enabled, onCheckedChange = onToggle)
    }
    SheetSectionLabel(strings.sheetTimingSection)
    SheetCard {
        SheetValueRow(label = strings.sheetTimeLabel, value = timeText, onClick = onPickTime)
    }
    SheetCard {
        SheetPreviewRow(label = strings.sheetPreviewNotification, onClick = onPreview)
    }
}

@Composable
private fun SimpleFootnoteSheetBody(
    strings: AlarmStrings,
    enabled: Boolean,
    footnote: String,
    onToggle: (Boolean) -> Unit,
    onPreview: () -> Unit
) {
    SheetSectionLabel(strings.sheetNotificationsSection)
    SheetCard {
        SheetToggleRow(label = strings.sheetEnabled, checked = enabled, onCheckedChange = onToggle)
    }
    SheetFootnote(footnote)
    SheetCard {
        SheetPreviewRow(label = strings.sheetPreviewNotification, onClick = onPreview)
    }
}

@Composable
private fun SheetSectionLabel(text: String) {
    Text(
        text = text,
        color = DimensionTokens.Ash,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun SheetFootnote(text: String) {
    Text(
        text = text,
        color = DimensionTokens.Ash,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun SheetCard(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SheetCardBg)
            .border(1.dp, SheetBorder, shape)
            .padding(horizontal = 16.dp)
    ) {
        content()
    }
}

@Composable
private fun SheetToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 13.dp)
    ) {
        Text(
            text = label,
            color = DimensionTokens.SnowWhite,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        DimensionSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SheetValueRow(
    label: String,
    value: String,
    onClick: () -> Unit
) {
    val tnumStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = DimensionTokens.SnowWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                color = DimensionTokens.Bone.copy(alpha = 0.78f),
                fontSize = 12.5.sp,
                style = tnumStyle
            )
        }
        Icon(
            painter = painterResource(id = SakinahIcons.CaretRight),
            contentDescription = null,
            tint = DimensionTokens.Ash,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun SheetPreviewRow(
    label: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp)
    ) {
        AlarmIconBadge(iconRes = SakinahIcons.Bell, active = true)
        Text(
            text = label,
            color = DimensionTokens.SnowWhite,
            fontSize = 15.sp,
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

@Composable
private fun AlarmRadioDialog(
    title: String,
    items: List<Pair<String, () -> Unit>>,
    selectedIdx: Int,
    cancelLabel: String,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        val shape = RoundedCornerShape(24.dp)
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Color(0xFF131313))
                .border(1.dp, Color(0xFF2B2B2B), shape)
                .padding(horizontal = 18.dp, vertical = 20.dp)
        ) {
            Text(
                text = title,
                color = DimensionTokens.SnowWhite,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                items.forEachIndexed { idx, (label, action) ->
                    val selected = idx == selectedIdx
                    val cardShape = RoundedCornerShape(16.dp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .background(if (selected) Color(0xFF232323) else Color(0xFF1A1A1A))
                            .border(
                                width = 1.dp,
                                color = if (selected) Color(0xFF4A4A4A) else Color(0xFF2A2A2A),
                                shape = cardShape
                            )
                            .clickable {
                                action()
                                onDismiss()
                            }
                            .padding(horizontal = 16.dp, vertical = 15.dp)
                    ) {
                        Text(
                            text = label,
                            color = if (selected) DimensionTokens.SnowWhite else DimensionTokens.Bone,
                            fontSize = 14.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .border(
                                    width = 2.dp,
                                    color = if (selected) DimensionTokens.SnowWhite else Color(0xFF666666),
                                    shape = CircleShape
                                )
                        ) {
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(DimensionTokens.SnowWhite)
                                )
                            }
                        }
                    }
                }
            }
            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                Text(
                    text = cancelLabel,
                    color = DimensionTokens.Bone,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun AlarmTimePickerDialog(
    title: String,
    initialHour: Int,
    initialMinute: Int,
    cancelLabel: String,
    doneLabel: String,
    lang: AppLanguage,
    arNums: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    var hour by remember { mutableIntStateOf(initialHour) }
    var minute by remember { mutableIntStateOf(initialMinute) }
    fun dig(n: Int): String = SakinahLocalization.digits(String.format("%02d", n), lang, arNums)
    val tnumStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")

    Dialog(onDismissRequest = onDismiss) {
        val shape = RoundedCornerShape(22.dp)
        Column(
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Color(0xFF161616))
                .border(1.dp, Color(0xFF2C2C2C), shape)
                .padding(20.dp)
        ) {
            Text(
                text = title,
                color = DimensionTokens.SnowWhite,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                TimeStepperColumn(
                    valueText = dig(hour),
                    tnumStyle = tnumStyle,
                    onUp = { hour = (hour + 1) % 24 },
                    onDown = { hour = (hour + 23) % 24 }
                )
                Text(
                    text = ":",
                    color = DimensionTokens.Ash,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
                TimeStepperColumn(
                    valueText = dig(minute),
                    tnumStyle = tnumStyle,
                    onUp = { minute = (minute + 5) % 60 },
                    onDown = { minute = (minute + 55) % 60 }
                )
            }

            Row(
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = cancelLabel,
                    color = DimensionTokens.Ash,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                val doneShape = RoundedCornerShape(10.dp)
                Box(
                    modifier = Modifier
                        .clip(doneShape)
                        .background(DimensionTokens.SnowWhite)
                        .clickable { onConfirm(hour, minute) }
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = doneLabel,
                        color = DimensionTokens.Graphite,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeStepperColumn(
    valueText: String,
    tnumStyle: androidx.compose.ui.text.TextStyle,
    onUp: () -> Unit,
    onDown: () -> Unit
) {
    val btnShape = RoundedCornerShape(10.dp)
    val valShape = RoundedCornerShape(12.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 44.dp, height = 34.dp)
                .clip(btnShape)
                .border(1.dp, Color(0xFF333333), btnShape)
                .clickable(onClick = onUp)
        ) {
            Icon(
                painter = painterResource(id = SakinahIcons.CaretUp),
                contentDescription = null,
                tint = DimensionTokens.SnowWhite,
                modifier = Modifier.size(16.dp)
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .width(64.dp)
                .clip(valShape)
                .background(Color(0xFF101010))
                .border(1.dp, Color(0xFF333333), valShape)
                .padding(vertical = 10.dp)
        ) {
            Text(
                text = valueText,
                color = DimensionTokens.SnowWhite,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                style = tnumStyle
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 44.dp, height = 34.dp)
                .clip(btnShape)
                .border(1.dp, Color(0xFF333333), btnShape)
                .clickable(onClick = onDown)
        ) {
            Icon(
                painter = painterResource(id = SakinahIcons.CaretDown),
                contentDescription = null,
                tint = DimensionTokens.SnowWhite,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun KhatmahReminderModalSheet(
    settings: UserSettings,
    schedule: PrayerSchedule,
    onDismiss: () -> Unit,
    onEnsureMasterOn: () -> Unit,
    onUpdatePrefs: ((AlarmPreferences) -> AlarmPreferences) -> Unit
) {
    val lang = settings.language
    val strings = AlarmLocalization.strings(lang)
    val context = LocalContext.current
    var previewBanner by remember { mutableStateOf<PreviewNotificationBanner?>(null) }

    DisposableEffect(Unit) {
        onDispose { AthanAudioPreviewPlayer.stop() }
    }

    LaunchedEffect(previewBanner) {
        if (previewBanner != null) {
            delay(3200)
            previewBanner = null
        }
    }

    NotificationDetailBottomSheet(
        sheet = ActiveNotificationSheet.Khatmah,
        prefs = settings.alarmPreferences,
        schedule = schedule,
        lang = lang,
        arNums = settings.useArabicNumerals,
        use24h = settings.use24HourFormat,
        strings = strings,
        onDismiss = {
            AthanAudioPreviewPlayer.stop()
            onDismiss()
        },
        onEnsureMasterOn = onEnsureMasterOn,
        onUpdatePrefs = onUpdatePrefs,
        onPreviewWithSound = { title, body, sound ->
            previewBanner = PreviewNotificationBanner(title, body)
            if (sound != null) {
                AthanAudioPreviewPlayer.playPrayerSoundPreview(context, sound)
            }
        }
    )

    previewBanner?.let { banner ->
        Dialog(onDismissRequest = {
            AthanAudioPreviewPlayer.stop()
            previewBanner = null
        }) {
            val shape = RoundedCornerShape(18.dp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(Color(0xF21A1A1A))
                    .border(1.dp, DimensionTokens.HairlineStrong, shape)
                    .clickable {
                        AthanAudioPreviewPlayer.stop()
                        previewBanner = null
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                AlarmIconBadge(SakinahIcons.Bell, active = true)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = banner.title,
                        color = DimensionTokens.SnowWhite,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = banner.body,
                        color = DimensionTokens.Bone,
                        fontSize = 12.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun DimensionSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val trackShape = RoundedCornerShape(DimensionTokens.RadiusPill)
    Box(
        modifier = Modifier
            .size(width = 44.dp, height = 24.dp)
            .clip(trackShape)
            .background(if (checked) DimensionTokens.SnowWhite else Color(0xD90A0A0A))
            .border(
                width = 1.dp,
                color = if (checked) DimensionTokens.SnowWhite else DimensionTokens.HairlineStrong,
                shape = trackShape
            )
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 3.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(if (checked) DimensionTokens.Graphite else DimensionTokens.Ash)
        )
    }
}

