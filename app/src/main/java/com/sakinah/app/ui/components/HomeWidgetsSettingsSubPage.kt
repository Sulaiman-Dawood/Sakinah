package com.sakinah.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakinah.app.domain.model.ActivePrayerInfo
import com.sakinah.app.domain.model.AppLanguage
import com.sakinah.app.domain.model.DuaRuqyahCatalog
import com.sakinah.app.domain.model.PrayerName
import com.sakinah.app.domain.model.PrayerSchedule
import com.sakinah.app.domain.model.QuranProgressState
import com.sakinah.app.domain.model.SkyPhase
import com.sakinah.app.domain.model.UserSettings
import com.sakinah.app.domain.model.WidgetStyle
import com.sakinah.app.domain.prayer.HijriDateFormatter
import com.sakinah.app.ui.theme.DimensionTokens
import com.sakinah.app.ui.theme.InterDisplayFontFamily
import com.sakinah.app.ui.theme.QuranLocalization
import com.sakinah.app.ui.theme.SakinahLocalization
import com.sakinah.app.widget.DailyDuaWidgetProvider
import com.sakinah.app.widget.FullPrayerScheduleWidgetProvider
import com.sakinah.app.widget.NextPrayerWidgetProvider
import com.sakinah.app.widget.PrayerScheduleWidgetProvider
import com.sakinah.app.widget.QuranProgressWidgetProvider
import com.sakinah.app.widget.SakinahWidgetUpdater
import com.sakinah.app.widget.TasbeehWidgetProvider
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun HomeWidgetsSettingsSubPage(
    settings: UserSettings,
    schedule: PrayerSchedule,
    activePrayer: ActivePrayerInfo,
    skyPhase: SkyPhase,
    quranProgress: QuranProgressState,
    hijriDate: HijriDateFormatter.HijriDateInfo,
    todayDate: LocalDate,
    isRaining: Boolean,
    onSelectWidgetStyle: (WidgetStyle) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lang = settings.language
    val isAr = lang == AppLanguage.ARABIC
    val arNums = settings.useArabicNumerals
    val qStrings = QuranLocalization.strings(lang)
    fun dig(s: String): String = SakinahLocalization.digits(s, lang, arNums)

    val style = settings.widgetStyle
    val widgetBrush = remember(style, skyPhase) { widgetPreviewBrush(style, skyPhase) }
    val widgetBorder = when (style) {
        WidgetStyle.FROSTED_GLASS -> Color(0x2EE5E5E5)
        WidgetStyle.DYNAMIC_SKY -> Color(0x26FFFFFF)
        WidgetStyle.PURE_MONOCHROME -> Color(0x26E5E5E5)
    }

    var pinNotice by remember { mutableStateOf<String?>(null) }
    var tasbeehCount by remember { mutableIntStateOf(0) }
    var tasbeehIdx by remember { mutableIntStateOf(0) }
    val tasbeehPhrases = remember {
        listOf("سُبْحَانَ اللَّهِ", "الْحَمْدُ لِلَّهِ", "اللَّهُ أَكْبَرُ", "لَا إِلَٰهَ إِلَّا اللَّهُ")
    }

    val dailyDua = remember(todayDate) { DuaRuqyahCatalog.dailyDuaFor(todayDate) }
    val strings = SakinahLocalization.strings(lang)
    val isFridaySchedule = schedule.date.dayOfWeek == DayOfWeek.FRIDAY
    val isNextPrayerFriday = activePrayer.nextPrayerTime.dayOfWeek == DayOfWeek.FRIDAY
    val widgetCityName = if (settings.selectedLocation.name == "Set Location") {
        if (isAr) "تحديد الموقع" else "Set Location"
    } else {
        settings.selectedLocation.name
    }
    val nowZoned = remember(settings.selectedLocation.zone, activePrayer.remainingMillis) {
        ZonedDateTime.now(settings.selectedLocation.zone)
    }

    val countdownText = remember(activePrayer.remainingMillis, lang, arNums) {
        val secs = (activePrayer.remainingMillis / 1000L).coerceAtLeast(0L)
        val h = secs / 3600
        val m = (secs % 3600) / 60
        val s = secs % 60
        val raw = if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.US, "%02d:%02d", m, s)
        dig(raw)
    }

    fun tryPin(providerClass: Class<*>, widgetName: String) {
        val ok = SakinahWidgetUpdater.requestPinWidget(context, providerClass)
        pinNotice = if (ok) {
            if (isAr) "تم إرسال طلب إضافة «$widgetName» إلى الشاشة الرئيسية"
            else "Pin request sent for $widgetName"
        } else {
            if (isAr) "أضف الودجت بالضغط المطوّل على الشاشة الرئيسية ← الأدوات ← سكينة"
            else "Long-press your home screen → Widgets → Sakinah to add"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(top = 24.dp, bottom = 24.dp, start = 18.dp, end = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(DimensionTokens.RadiusPill))
                    .background(DimensionTokens.Graphite.copy(alpha = 0.52f))
                    .border(1.dp, DimensionTokens.HairlineBorder, RoundedCornerShape(DimensionTokens.RadiusPill))
                    .clickable(onClick = onBack)
            ) {
                Icon(
                    painter = painterResource(id = SakinahIcons.CaretLeft),
                    contentDescription = null,
                    tint = DimensionTokens.SnowWhite,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isAr) "ودجت الشاشة الرئيسية" else "Home Screen Widgets",
                    color = DimensionTokens.SnowWhite,
                    fontFamily = InterDisplayFontFamily,
                    fontSize = 25.sp,
                    lineHeight = 29.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.sp
                )
                Text(
                    text = if (isAr) "اختر المظهر وأضف أي أداة مباشرة" else "Switch style & pin any widget",
                    color = DimensionTokens.Ash,
                    fontSize = 12.5.sp
                )
            }
        }

        // Style Switcher Card (Frosted Glass | Dynamic Sky | Monochrome)
        SakinahGlassCard(isRaining = isRaining) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isAr) "مظهر الودجت" else "Widget Style",
                    color = DimensionTokens.Bone,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    WidgetStyle.entries.forEach { option ->
                        val selected = style == option
                        val pillShape = RoundedCornerShape(DimensionTokens.RadiusPill)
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
                                .clickable { onSelectWidgetStyle(option) }
                                .padding(horizontal = 6.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = option.localizedLabel(lang),
                                color = if (selected) DimensionTokens.Graphite else DimensionTokens.Bone,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Text(
                    text = if (isAr) {
                        "يتغير مظهر جميع الأدوات فوراً، ويمكنك أيضاً الضغط المطوّل على أي أداة في الشاشة الرئيسية لتخصيص مظهرها."
                    } else {
                        "Updates all placed widgets immediately. On Android 12+, long-press any widget to customize its style individually."
                    },
                    color = DimensionTokens.Ash,
                    fontSize = 11.5.sp,
                    lineHeight = 17.sp
                )
            }
        }

        if (pinNotice != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.12f))
                    .border(1.dp, DimensionTokens.HairlineBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = pinNotice.orEmpty(),
                    color = DimensionTokens.SnowWhite,
                    fontSize = 12.5.sp
                )
            }
        }

        // 1. Full Daily Prayer Schedule (4x2)
        WidgetShowcaseBlock(
            title = if (isAr) "مواقيت الصلاة" else "Prayer Schedule",
            sizeBadge = dig("4×2"),
            addLabel = if (isAr) "إضافة" else "Add",
            onPin = { tryPin(PrayerScheduleWidgetProvider::class.java, if (isAr) "مواقيت الصلاة" else "Prayer Schedule") }
        ) {
            val compactFmt = remember(settings.use24HourFormat) {
                DateTimeFormatter.ofPattern(if (settings.use24HourFormat) "HH:mm" else "h:mm", Locale.US)
            }
            val slots = listOf(
                PrayerName.FAJR to schedule.fajr,
                PrayerName.SUNRISE to schedule.sunrise,
                PrayerName.DHUHR to schedule.dhuhr,
                PrayerName.ASR to schedule.asr,
                PrayerName.MAGHRIB to schedule.maghrib,
                PrayerName.ISHA to schedule.isha
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(widgetBrush)
                    .border(1.dp, widgetBorder, RoundedCornerShape(22.dp))
                    .padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = widgetCityName,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = SakinahLocalization.formatHijriFull(hijriDate, lang, arNums),
                            color = Color(0xFFB8B8B8),
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${activePrayer.nextPrayerName.localizedName(lang, isNextPrayerFriday)} · $countdownText",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    slots.forEach { (prayer, time) ->
                        val isNext = activePrayer.nextPrayerName == prayer
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isNext) Color.White.copy(alpha = 0.18f) else Color.Transparent)
                                .then(
                                    if (isNext) Modifier.border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                    else Modifier
                                )
                                .padding(vertical = 6.dp, horizontal = 2.dp)
                        ) {
                            Text(
                                text = prayer.localizedCompactName(lang, isFridaySchedule),
                                color = if (isNext) Color.White else Color(0xFFB8B8B8),
                                fontSize = 9.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = dig(time.format(compactFmt)),
                                color = if (isNext) Color.White else Color(0xFFEDEDED),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // 2. All Prayers & Sunnah (4x3 2-Column Big Widget with Supererogatory Prayers)
        WidgetShowcaseBlock(
            title = if (isAr) "جميع الصلوات والنوافل" else "All Prayers & Sunnah",
            sizeBadge = dig("4×3"),
            addLabel = if (isAr) "إضافة" else "Add",
            onPin = {
                tryPin(
                    FullPrayerScheduleWidgetProvider::class.java,
                    if (isAr) "جميع الصلوات والنوافل" else "All Prayers & Sunnah"
                )
            }
        ) {
            val primaryEntries = listOf(
                PrayerName.FAJR to schedule.fajr,
                PrayerName.SUNRISE to schedule.sunrise,
                PrayerName.DHUHR to schedule.dhuhr,
                PrayerName.ASR to schedule.asr,
                PrayerName.MAGHRIB to schedule.maghrib,
                PrayerName.ISHA to schedule.isha
            )
            val witrStart = SakinahLocalization.formatTime(schedule.isha.plusMinutes(30), settings.use24HourFormat, lang, arNums)
            val witrEnd = SakinahLocalization.formatTime(schedule.nextDayFajr, settings.use24HourFormat, lang, arNums)

            Column(
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(widgetBrush)
                    .border(1.dp, widgetBorder, RoundedCornerShape(22.dp))
                    .padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = widgetCityName,
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = SakinahLocalization.formatHijriFull(hijriDate, lang, arNums),
                            color = Color(0xFFB8B8B8),
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 3.5.dp)
                    ) {
                        Text(
                            text = "${activePrayer.nextPrayerName.localizedName(lang, isNextPrayerFriday)} · $countdownText",
                            color = Color.White,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                    }
                }

                HorizontalDivider(
                    thickness = 0.75.dp,
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Column 1: 6 Obligatory + Sunrise
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        primaryEntries.forEach { (prayer, time) ->
                            val isNext = activePrayer.nextPrayerName == prayer
                            val isPassed = !isNext && !time.isAfter(nowZoned)
                            val rowColor = when {
                                isNext -> Color.White
                                isPassed -> Color(0x70EDEDED)
                                else -> Color(0xFFEDEDED)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (isNext) Color.White.copy(alpha = 0.18f) else Color.Transparent)
                                    .then(
                                        if (isNext) Modifier.border(1.dp, Color.White.copy(alpha = 0.48f), RoundedCornerShape(9.dp))
                                        else Modifier
                                    )
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = prayer.localizedName(lang, isFridaySchedule),
                                    color = rowColor,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isNext) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = SakinahLocalization.formatTime(time, settings.use24HourFormat, lang, arNums),
                                    color = rowColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Column 2: 5 Supererogatory / Sunnah
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 2.dp)
                    ) {
                        Text(
                            text = if (isAr) "النوافل" else "Sunnah",
                            color = Color(0x9AEDEDED),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                        WidgetSuperPreviewRow(
                            label = strings.duhaRowTitle,
                            time = "≈ ${SakinahLocalization.formatTime(schedule.duhaStart, settings.use24HourFormat, lang, arNums)}"
                        )
                        WidgetSuperPreviewRow(
                            label = strings.firstThirdRowTitle,
                            time = "≈ ${SakinahLocalization.formatTime(schedule.firstThirdOfNight, settings.use24HourFormat, lang, arNums)}"
                        )
                        WidgetSuperPreviewRow(
                            label = strings.midnightRowTitle,
                            time = "≈ ${SakinahLocalization.formatTime(schedule.islamicMidnight, settings.use24HourFormat, lang, arNums)}"
                        )
                        WidgetSuperPreviewRow(
                            label = strings.qiyamRowTitle,
                            time = "≈ ${SakinahLocalization.formatTime(schedule.lastThirdOfNight, settings.use24HourFormat, lang, arNums)}"
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = strings.witrRowTitle,
                                color = Color(0xB8EDEDED),
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "≈ $witrStart – $witrEnd",
                                color = Color(0xC4EDEDED),
                                fontSize = 9.5.sp,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 3 & 4 Side-by-side 2x2 widgets: Next Prayer + Interactive Tasbeeh
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            WidgetShowcaseBlock(
                title = if (isAr) "الصلاة القادمة" else "Next Prayer",
                sizeBadge = dig("2×2"),
                addLabel = if (isAr) "إضافة" else "Add",
                onPin = { tryPin(NextPrayerWidgetProvider::class.java, if (isAr) "الصلاة القادمة" else "Next Prayer") },
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(widgetBrush)
                        .border(1.dp, widgetBorder, RoundedCornerShape(22.dp))
                        .padding(13.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = widgetCityName,
                            color = Color(0xFFC2C2C2),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            painter = painterResource(id = SakinahIcons.MoonStars),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = if (isAr) "الصلاة القادمة" else "Next Prayer",
                            color = Color(0xFFB0B0B0),
                            fontSize = 10.5.sp,
                            lineHeight = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = activePrayer.nextPrayerName.localizedName(lang, isNextPrayerFriday),
                            color = Color.White,
                            fontSize = 20.sp,
                            lineHeight = 25.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = SakinahLocalization.formatTime(
                                activePrayer.nextPrayerTime,
                                settings.use24HourFormat,
                                lang,
                                arNums
                            ),
                            color = Color(0xFFEDEDED),
                            fontSize = 13.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            maxLines = 1
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = countdownText,
                            color = Color.White,
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            WidgetShowcaseBlock(
                title = if (isAr) "التسبيح" else "Tasbeeh",
                sizeBadge = dig("2×2"),
                addLabel = if (isAr) "إضافة" else "Add",
                onPin = { tryPin(TasbeehWidgetProvider::class.java, if (isAr) "عداد التسبيح" else "Tasbeeh Counter") },
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(widgetBrush)
                        .border(1.dp, widgetBorder, RoundedCornerShape(22.dp))
                        .clickable {
                            if (tasbeehCount >= 33) {
                                tasbeehCount = 1
                                tasbeehIdx = (tasbeehIdx + 1) % tasbeehPhrases.size
                            } else {
                                tasbeehCount += 1
                            }
                        }
                        .padding(13.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isAr) "التسبيح" else "Tasbeeh",
                            color = Color(0xFFC2C2C2),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                                .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                                .clickable {
                                    tasbeehCount = 0
                                    tasbeehIdx = 0
                                }
                        ) {
                            Icon(
                                painter = painterResource(id = SakinahIcons.ArrowsClockwise),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = tasbeehPhrases[tasbeehIdx],
                            color = Color(0xFFEDEDED),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = dig(tasbeehCount.toString()),
                            color = Color.White,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                        Text(
                            text = dig("$tasbeehCount / 33"),
                            color = Color(0xFFB0B0B0),
                            fontSize = 10.5.sp,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                    }
                }
            }
        }

        // 4. Daily Dua Card (4x2)
        WidgetShowcaseBlock(
            title = if (isAr) "دعاء اليوم" else "Daily Dua",
            sizeBadge = dig("4×2"),
            addLabel = if (isAr) "إضافة" else "Add",
            onPin = { tryPin(DailyDuaWidgetProvider::class.java, if (isAr) "دعاء اليوم" else "Daily Dua") }
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(widgetBrush)
                    .border(1.dp, widgetBorder, RoundedCornerShape(22.dp))
                    .padding(15.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        painter = painterResource(id = SakinahIcons.HandsPraying),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isAr) "دعاء اليوم" else "Daily Dua",
                        color = Color(0xFFC2C2C2),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (isAr) "سكينة" else "Sakinah",
                        color = Color(0xFF9A9A9A),
                        fontSize = 10.5.sp
                    )
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = dailyDua.arabicText,
                        color = Color.White,
                        fontSize = 15.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Text(
                    text = dailyDua.localizedSource(lang),
                    color = Color(0xFFB0B0B0),
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 6. Khatmah Progress (4x2 — Khatmah-only)
        WidgetShowcaseBlock(
            title = if (isAr) "الختمة" else "Khatmah",
            sizeBadge = dig("4×2"),
            addLabel = if (isAr) "إضافة" else "Add",
            onPin = { tryPin(QuranProgressWidgetProvider::class.java, if (isAr) "الختمة" else "Khatmah") }
        ) {
            val done = quranProgress.khatmahCompletedPages.size.coerceIn(0, 604)
            val fraction = (done / 604f).coerceIn(0f, 1f)
            val daysLeft = quranProgress.khatmahDaysLeft
            val daysLeftText = when {
                daysLeft <= 0 -> if (isAr) "اليوم الأخير" else "Final day"
                daysLeft == 1 -> if (isAr) "متبقي يوم واحد" else "1 day left"
                else -> if (isAr) "متبقي $daysLeft يوماً" else "$daysLeft days left"
            }
            val paceText = when {
                quranProgress.khatmahPagesAhead > 0 -> {
                    val n = quranProgress.khatmahPagesAhead
                    if (isAr) "متقدم بـ $n صفحة" else "Ahead by $n ${if (n == 1) "page" else "pages"}"
                }
                quranProgress.khatmahPagesBehindPrior > 0 -> {
                    val behind = quranProgress.khatmahPagesBehindPrior
                    val toTarget = quranProgress.khatmahPagesToDailyTarget
                    if (isAr) "متأخر بـ $behind · متبقي $toTarget للهدف"
                    else "Behind by $behind · $toTarget to target"
                }
                quranProgress.khatmahPagesToDailyTarget == 0 -> {
                    if (isAr) "على المسار اليومي" else "On target"
                }
                else -> {
                    val toTarget = quranProgress.khatmahPagesToDailyTarget
                    if (isAr) "متبقي $toTarget صفحة لورد اليوم"
                    else "$toTarget ${if (toTarget == 1) "page" else "pages"} to target"
                }
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(widgetBrush)
                    .border(1.dp, widgetBorder, RoundedCornerShape(22.dp))
                    .padding(15.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        painter = painterResource(id = SakinahIcons.BookOpenText),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isAr) "الختمة" else "Khatmah",
                        color = Color(0xFFC2C2C2),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    if (quranProgress.khatmahActive) {
                        val badgeLabel = if (quranProgress.isTodayWirdGoalReached) {
                            if (isAr) "اكتمل الورد" else "Goal Complete"
                        } else {
                            dig("${quranProgress.todayWirdCompletedCount}/${quranProgress.todayWirdTotalPages}")
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = badgeLabel,
                                color = Color.White,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                }
                Column {
                    Text(
                        text = if (quranProgress.khatmahActive) {
                            dig(
                                if (isAr) "صفحات ${quranProgress.todayWirdStartPage}–${quranProgress.todayWirdEndPage}"
                                else "Pages ${quranProgress.todayWirdStartPage}–${quranProgress.todayWirdEndPage}"
                            )
                        } else {
                            if (isAr) "ابدأ ختمة" else "Start a Khatmah"
                        },
                        color = Color.White,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                    )
                    Text(
                        text = if (quranProgress.khatmahActive) {
                            dig("$daysLeftText · $paceText")
                        } else {
                            if (isAr) "اضغط لتحديد خطة الختمة اليومية" else "Tap to set your daily Quran goal"
                        },
                        color = Color(0xFFC2C2C2),
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (quranProgress.khatmahActive) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = qStrings.quranKhatmahProgressLabel,
                                color = Color(0xFFB0B0B0),
                                fontSize = 10.5.sp
                            )
                            Text(
                                text = dig("$done / 604"),
                                color = Color(0xFFEDEDED),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.16f))
                        ) {
                            if (fraction > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction)
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.White)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetSuperPreviewRow(
    label: String,
    time: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.5.dp)
    ) {
        Text(
            text = label,
            color = Color(0xA8EDEDED),
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = time,
            color = Color(0xA8EDEDED),
            fontSize = 11.sp,
            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
            maxLines = 1
        )
    }
}

@Composable
private fun WidgetShowcaseBlock(
    title: String,
    sizeBadge: String,
    addLabel: String,
    onPin: () -> Unit,
    modifier: Modifier = Modifier,
    preview: @Composable () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 6.dp)
            ) {
                Text(
                    text = title,
                    color = DimensionTokens.Bone,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text(
                    text = sizeBadge,
                    color = DimensionTokens.Bone.copy(alpha = 0.78f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.12f))
                    .border(1.dp, DimensionTokens.HairlineBorder, RoundedCornerShape(999.dp))
                    .clickable(onClick = onPin)
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Icon(
                    painter = painterResource(id = SakinahIcons.Plus),
                    contentDescription = null,
                    tint = DimensionTokens.SnowWhite,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = addLabel,
                    color = DimensionTokens.SnowWhite,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
        preview()
    }
}

private fun widgetPreviewBrush(style: WidgetStyle, phase: SkyPhase): Brush = when (style) {
    WidgetStyle.FROSTED_GLASS -> Brush.verticalGradient(
        listOf(Color(0xB31B1B1B), Color(0xB3121212))
    )
    WidgetStyle.PURE_MONOCHROME -> Brush.verticalGradient(
        listOf(Color(0xFF111111), Color(0xFF111111))
    )
    WidgetStyle.DYNAMIC_SKY -> when (phase) {
        SkyPhase.DEEP_NIGHT -> Brush.verticalGradient(listOf(Color(0xFF050A18), Color(0xFF0D1B38), Color(0xFF192E56)))
        SkyPhase.FAJR_DAWN -> Brush.verticalGradient(listOf(Color(0xFF0D1A3C), Color(0xFF283C6E), Color(0xFF6B5980)))
        SkyPhase.SUNRISE -> Brush.verticalGradient(listOf(Color(0xFF14427A), Color(0xFF2B6BB0), Color(0xFF5A98CF)))
        SkyPhase.DAYLIGHT -> Brush.verticalGradient(listOf(Color(0xFF0F4A8A), Color(0xFF216DBB), Color(0xFF4A95DA)))
        SkyPhase.ASR_GOLDEN -> Brush.verticalGradient(listOf(Color(0xFF164780), Color(0xFF316BA6), Color(0xFF678FB8)))
        SkyPhase.MAGHRIB_SUNSET -> Brush.verticalGradient(listOf(Color(0xFF14234E), Color(0xFF48376B), Color(0xFF8E4B63)))
        SkyPhase.ISHA_DUSK -> Brush.verticalGradient(listOf(Color(0xFF081129), Color(0xFF16244C), Color(0xFF2E3866)))
    }
}
