package com.sakinah.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.annotation.DrawableRes
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakinah.app.data.audio.AthanAudioPreviewPlayer
import com.sakinah.app.domain.model.ActivePrayerInfo
import com.sakinah.app.domain.model.AppLanguage
import com.sakinah.app.domain.model.Muezzin
import com.sakinah.app.domain.model.NotificationTone
import com.sakinah.app.domain.model.PrayerName
import com.sakinah.app.domain.model.PrayerSchedule
import com.sakinah.app.domain.model.QiblaInfo
import com.sakinah.app.domain.model.QuranProgressState
import com.sakinah.app.domain.model.SkyPhase
import com.sakinah.app.domain.model.UserSettings
import com.sakinah.app.domain.model.WidgetStyle
import com.sakinah.app.domain.prayer.HijriDateFormatter
import com.sakinah.app.ui.theme.DimensionTokens
import com.sakinah.app.ui.theme.InterDisplayFontFamily
import com.sakinah.app.ui.theme.LocalAdaptiveMetrics
import com.sakinah.app.ui.theme.SakinahLocalization
import com.sakinah.app.ui.theme.adaptiveContentWidth
import java.time.LocalDate

enum class MoreSubPage {
    NONE,
    QIBLA,
    RUQYAH,
    DUA,
    ROSARY,
    NEARBY_MOSQUES,
    EVENTS,
    TAFSIR,
    WIDGETS
}

private enum class RosaryTarget(val count: Int?, val label: String) {
    TARGET_33(33, "33"),
    TARGET_100(100, "100"),
    TARGET_1000(1000, "1000"),
    INFINITE(null, "∞")
}

/**
 * Pure achromatic "More" hub containing:
 * - Qibla (monochrome compass aligned toward Makkah)
 * - Ruqyah (guided Quran & Sunnah reading cards)
 * - Dua (categorized supplications cards)
 * - Rosary / Tasbeeh (digital counter)
 * - Nearby Mosques (OpenStreetMap live lookup + directions)
 * - Islamic Events (chronological countdowns to upcoming Hijri events)
 * - Home Screen Widgets (style switcher & add-to-home-screen gallery)
 */
@Composable
fun MorePage(
    settings: UserSettings,
    schedule: PrayerSchedule,
    activePrayer: ActivePrayerInfo,
    skyPhase: SkyPhase,
    quranProgress: QuranProgressState,
    hijriDate: HijriDateFormatter.HijriDateInfo,
    qiblaInfo: QiblaInfo,
    compassAzimuthFlow: kotlinx.coroutines.flow.StateFlow<Float?>,
    compassAvailable: Boolean = true,
    todayDate: LocalDate,
    isRaining: Boolean,
    isActive: Boolean = true,
    onSelectWidgetStyle: (WidgetStyle) -> Unit,
    targetSubPage: MoreSubPage = MoreSubPage.NONE,
    targetSubPageTrigger: Int = 0,
    returnOnSubPageBack: Boolean = false,
    onExitToPreviousTab: () -> Unit = {},
    onOpenSleepAthkar: () -> Unit = {},
    onSubPageOpenChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var activeSubPage by remember {
        mutableStateOf(if (targetSubPageTrigger > 0) targetSubPage else MoreSubPage.NONE)
    }
    var openedViaShortcut by remember {
        mutableStateOf(targetSubPageTrigger > 0 && returnOnSubPageBack && targetSubPage != MoreSubPage.NONE)
    }
    var lastSubPageTrigger by remember { mutableIntStateOf(targetSubPageTrigger) }
    var rosaryTarget by remember { mutableStateOf(RosaryTarget.TARGET_33) }
    var rosaryCount by remember { mutableIntStateOf(0) }
    var rosaryRounds by remember { mutableIntStateOf(0) }

    if (targetSubPageTrigger != lastSubPageTrigger) {
        lastSubPageTrigger = targetSubPageTrigger
        if (targetSubPageTrigger > 0) {
            activeSubPage = targetSubPage
            openedViaShortcut = returnOnSubPageBack && targetSubPage != MoreSubPage.NONE
        }
    }

    val events = remember(todayDate, settings.hijriDayOffset) {
        HijriDateFormatter.upcomingEvents(todayDate, settings.hijriDayOffset)
    }

    fun handleSubPageBack() {
        val shouldExit = openedViaShortcut
        openedViaShortcut = false
        activeSubPage = MoreSubPage.NONE
        if (shouldExit) {
            onExitToPreviousTab()
        }
    }

    androidx.compose.runtime.LaunchedEffect(isActive, activeSubPage) {
        onSubPageOpenChange(isActive && activeSubPage != MoreSubPage.NONE)
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { onSubPageOpenChange(false) }
    }

    BackHandler(enabled = isActive && activeSubPage != MoreSubPage.NONE) {
        handleSubPageBack()
    }

    Box(modifier = modifier.fillMaxSize()) {
        when (activeSubPage) {
            MoreSubPage.QIBLA -> {
                val compassAzimuth by if (isActive && compassAvailable) {
                    compassAzimuthFlow.collectAsStateWithLifecycle()
                } else {
                    remember { mutableStateOf<Float?>(null) }
                }
                QiblaPage(
                    location = settings.selectedLocation,
                    qiblaInfo = qiblaInfo,
                    language = settings.language,
                    useArabicNumerals = settings.useArabicNumerals,
                    compassAzimuth = compassAzimuth,
                    compassAvailable = compassAvailable,
                    isRaining = isRaining,
                    onBack = ::handleSubPageBack
                )
            }

            MoreSubPage.RUQYAH -> {
                RuqyahPage(
                    language = settings.language,
                    useArabicNumerals = settings.useArabicNumerals,
                    isRaining = isRaining,
                    isActive = isActive,
                    onOpenSleepAthkar = onOpenSleepAthkar,
                    onBack = ::handleSubPageBack
                )
            }

            MoreSubPage.DUA -> {
                DuaPage(
                    language = settings.language,
                    useArabicNumerals = settings.useArabicNumerals,
                    isRaining = isRaining,
                    isActive = isActive,
                    onBack = ::handleSubPageBack
                )
            }

            MoreSubPage.NEARBY_MOSQUES -> {
                NearbyMosquesPage(
                    location = settings.selectedLocation,
                    language = settings.language,
                    useArabicNumerals = settings.useArabicNumerals,
                    isRaining = isRaining,
                    onBack = ::handleSubPageBack
                )
            }

            MoreSubPage.ROSARY -> {
                RosarySubPage(
                    language = settings.language,
                    useArabicNumerals = settings.useArabicNumerals,
                    isRaining = isRaining,
                    target = rosaryTarget,
                    count = rosaryCount,
                    rounds = rosaryRounds,
                    onSelectTarget = { newTarget ->
                        rosaryTarget = newTarget
                        rosaryCount = 0
                        rosaryRounds = 0
                    },
                    onCountChange = { rosaryCount = it },
                    onRoundsChange = { rosaryRounds = it },
                    onBack = ::handleSubPageBack
                )
            }

            MoreSubPage.EVENTS -> {
                EventsSubPage(
                    language = settings.language,
                    useArabicNumerals = settings.useArabicNumerals,
                    isRaining = isRaining,
                    events = events,
                    onBack = ::handleSubPageBack
                )
            }

            MoreSubPage.TAFSIR -> {
                TafsirStandalonePage(
                    settings = settings,
                    isRaining = isRaining,
                    onBack = ::handleSubPageBack
                )
            }

            MoreSubPage.WIDGETS -> {
                HomeWidgetsSettingsSubPage(
                    settings = settings,
                    schedule = schedule,
                    activePrayer = activePrayer,
                    skyPhase = skyPhase,
                    quranProgress = quranProgress,
                    hijriDate = hijriDate,
                    todayDate = todayDate,
                    isRaining = isRaining,
                    onSelectWidgetStyle = onSelectWidgetStyle,
                    onBack = ::handleSubPageBack
                )
            }

            MoreSubPage.NONE -> {
                MoreHubPage(
                    language = settings.language,
                    useArabicNumerals = settings.useArabicNumerals,
                    isRaining = isRaining,
                    widgetStyle = settings.widgetStyle,
                    rosaryTarget = rosaryTarget,
                    rosaryCount = rosaryCount,
                    nextEvent = events.firstOrNull(),
                    onOpenQibla = { activeSubPage = MoreSubPage.QIBLA },
                    onOpenRuqyah = { activeSubPage = MoreSubPage.RUQYAH },
                    onOpenDua = { activeSubPage = MoreSubPage.DUA },
                    onOpenRosary = { activeSubPage = MoreSubPage.ROSARY },
                    onOpenNearbyMosques = { activeSubPage = MoreSubPage.NEARBY_MOSQUES },
                    onOpenEvents = { activeSubPage = MoreSubPage.EVENTS },
                    onOpenTafsir = { activeSubPage = MoreSubPage.TAFSIR },
                    onOpenWidgets = { activeSubPage = MoreSubPage.WIDGETS }
                )
            }
        }
    }
}

@Composable
private fun MoreHubPage(
    language: AppLanguage,
    useArabicNumerals: Boolean,
    isRaining: Boolean,
    widgetStyle: WidgetStyle,
    rosaryTarget: RosaryTarget,
    rosaryCount: Int,
    nextEvent: HijriDateFormatter.IslamicEvent?,
    onOpenQibla: () -> Unit,
    onOpenRuqyah: () -> Unit,
    onOpenDua: () -> Unit,
    onOpenRosary: () -> Unit,
    onOpenNearbyMosques: () -> Unit,
    onOpenEvents: () -> Unit,
    onOpenTafsir: () -> Unit,
    onOpenWidgets: () -> Unit
) {
    val isAr = language == AppLanguage.ARABIC
    val strings = SakinahLocalization.strings(language)
    fun dig(s: String): String = SakinahLocalization.digits(s, language, useArabicNumerals)

    val rosarySummary = if (rosaryTarget.count != null) {
        dig("$rosaryCount / ${rosaryTarget.count}")
    } else {
        dig("∞ · $rosaryCount")
    }

    val eventsSummary = nextEvent?.let { ev ->
        val name = if (isAr) ev.titleAr else ev.titleEn
        val countdown = if (ev.daysRemaining == 0L) strings.todayTab else dig("${ev.daysRemaining}${strings.dayShort}")
        "$name · $countdown"
    } ?: ""

    val metrics = LocalAdaptiveMetrics.current
    data class MoreHubTile(
        val id: String,
        @DrawableRes val iconRes: Int,
        val title: String,
        val subtitle: String,
        val onClick: () -> Unit
    )
    val tiles = listOf(
        MoreHubTile(
            id = "qibla",
            iconRes = SakinahIcons.Compass,
            title = strings.qiblaTitle,
            subtitle = if (isAr) "بوصلة نحو مكة" else "Makkah compass",
            onClick = onOpenQibla
        ),
        MoreHubTile(
            id = "ruqyah",
            iconRes = SakinahIcons.ShieldCheck,
            title = if (isAr) "الرقية الشرعية" else "Ruqyah",
            subtitle = if (isAr) "من القرآن والسنة" else "Quran & Sunnah",
            onClick = onOpenRuqyah
        ),
        MoreHubTile(
            id = "dua",
            iconRes = SakinahIcons.HandsPraying,
            title = if (isAr) "الأدعية" else "Dua",
            subtitle = if (isAr) "أدعية مأثورة" else "Daily supplications",
            onClick = onOpenDua
        ),
        MoreHubTile(
            id = "rosary",
            iconRes = SakinahIcons.CirclesFour,
            title = strings.rosaryTitle,
            subtitle = rosarySummary,
            onClick = onOpenRosary
        ),
        MoreHubTile(
            id = "mosques",
            iconRes = SakinahIcons.Mosque,
            title = if (isAr) "المساجد القريبة" else "Nearby Mosques",
            subtitle = if (isAr) "المساجد حولك" else "Locate around you",
            onClick = onOpenNearbyMosques
        ),
        MoreHubTile(
            id = "events",
            iconRes = SakinahIcons.CalendarDots,
            title = strings.eventsTitle,
            subtitle = eventsSummary.ifBlank { if (isAr) "المناسبات الهجرية" else "Upcoming Hijri events" },
            onClick = onOpenEvents
        ),
        MoreHubTile(
            id = "tafsir",
            iconRes = SakinahIcons.BookOpenText,
            title = if (isAr) "التفسير" else "Tafsir",
            subtitle = if (isAr) "٥ تفاسير معتمدة" else "5 classical & modern books",
            onClick = onOpenTafsir
        ),
        MoreHubTile(
            id = "widgets",
            iconRes = SakinahIcons.SquaresFour,
            title = if (isAr) "ودجت الشاشة" else "Widgets",
            subtitle = widgetStyle.localizedLabel(language),
            onClick = onOpenWidgets
        )
    )
    val tileRows = tiles.chunked(metrics.gridColumns)

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier
                .adaptiveContentWidth(metrics.gridContentMaxWidth)
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(
                top = if (metrics.isCompactHeight) 18.dp else 28.dp,
                bottom = 112.dp,
                start = metrics.horizontalPadding,
                end = metrics.horizontalPadding
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "more_header") {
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
                        text = strings.moreTitle,
                        color = DimensionTokens.SnowWhite,
                        fontFamily = InterDisplayFontFamily,
                        fontSize = metrics.pageTitleSp,
                        lineHeight = metrics.pageTitleSp * 1.06f,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.sp
                    )
                }
            }

            item(key = "more_divider") {
                HorizontalDivider(thickness = 1.dp, color = DimensionTokens.HairlineDivider)
            }

            tileRows.forEachIndexed { rowIdx, rowTiles ->
                item(key = "more_row_$rowIdx") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        rowTiles.forEach { tile ->
                            MoreGridCard(
                                iconRes = tile.iconRes,
                                title = tile.title,
                                subtitle = tile.subtitle,
                                isRaining = isRaining,
                                onClick = tile.onClick,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(metrics.gridColumns - rowTiles.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MoreGridCard(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    isRaining: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    SakinahGlassCard(
        isRaining = isRaining,
        onClick = onClick,
        modifier = modifier.heightIn(min = 148.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 112.dp)
        ) {
            val badgeShape = RoundedCornerShape(12.dp)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(badgeShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, DimensionTokens.HairlineBorder, badgeShape)
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = DimensionTokens.SnowWhite,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = title,
                color = DimensionTokens.SnowWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = DimensionTokens.Ash,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RosarySubPage(
    language: AppLanguage,
    useArabicNumerals: Boolean,
    isRaining: Boolean,
    target: RosaryTarget,
    count: Int,
    rounds: Int,
    onSelectTarget: (RosaryTarget) -> Unit,
    onCountChange: (Int) -> Unit,
    onRoundsChange: (Int) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val strings = SakinahLocalization.strings(language)
    fun dig(s: String): String = SakinahLocalization.digits(s, language, useArabicNumerals)
    val tnumStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")

    var reachedAlertTarget by remember { mutableStateOf<Int?>(null) }

    val progressFraction = if (target.count != null && target.count > 0) {
        (count.toFloat() / target.count.toFloat()).coerceIn(0f, 1f)
    } else {
        1f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = tween(durationMillis = 160),
        label = "rosary_ring_progress"
    )

    if (reachedAlertTarget != null) {
        val hit = reachedAlertTarget!!
        AlertDialog(
            onDismissRequest = {
                reachedAlertTarget = null
                onCountChange(0)
                onRoundsChange(rounds + 1)
            },
            containerColor = DimensionTokens.Graphite,
            titleContentColor = DimensionTokens.SnowWhite,
            textContentColor = DimensionTokens.Bone,
            shape = RoundedCornerShape(DimensionTokens.RadiusCard),
            title = {
                Text(
                    text = strings.rosaryTargetReached,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DimensionTokens.SnowWhite
                )
            },
            text = {
                Text(
                    text = dig(strings.rosaryTargetMessage(hit)),
                    fontSize = 14.sp,
                    color = DimensionTokens.Bone
                )
            },
            confirmButton = {
                DimensionWhitePillButton(
                    text = strings.rosaryContinue,
                    onClick = {
                        reachedAlertTarget = null
                        onCountChange(0)
                        onRoundsChange(rounds + 1)
                    }
                )
            },
            dismissButton = {
                DimensionGhostPillButton(
                    text = strings.rosaryReset,
                    onClick = {
                        reachedAlertTarget = null
                        onCountChange(0)
                        onRoundsChange(0)
                    }
                )
            }
        )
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
                top = if (metrics.isCompactHeight) 16.dp else 24.dp,
                bottom = 24.dp,
                start = metrics.horizontalPadding,
                end = metrics.horizontalPadding
            ),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        MoreSubPageHeader(title = strings.rosaryTitle, onBack = onBack)

        // Target selector: 33 | 100 | 1000 | ∞
        SakinahGlassCard(isRaining = isRaining) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                RosaryTarget.entries.forEach { option ->
                    val selected = option == target
                    val pillShape = RoundedCornerShape(DimensionTokens.RadiusPill)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(pillShape)
                            .background(if (selected) DimensionTokens.SnowWhite else Color.Transparent)
                            .border(
                                width = 1.dp,
                                color = if (selected) DimensionTokens.SnowWhite else DimensionTokens.HairlineBorder,
                                shape = pillShape
                            )
                            .clickable { onSelectTarget(option) }
                            .padding(vertical = 9.dp)
                    ) {
                        Text(
                            text = if (option == RosaryTarget.INFINITE) "∞" else dig(option.label),
                            color = if (selected) DimensionTokens.Graphite else DimensionTokens.Bone,
                            fontSize = if (option == RosaryTarget.INFINITE) 16.sp else 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            style = tnumStyle
                        )
                    }
                }
            }
        }

        // Tactile circular counter card (tap anywhere inside the ring to increment)
        SakinahGlassCard(isRaining = isRaining) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(metrics.rosaryRingSize)
                        .clip(RoundedCornerShape(DimensionTokens.RadiusPill))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            val next = count + 1
                            onCountChange(next)
                            val goal = target.count
                            if (goal != null && next >= goal) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                AthanAudioPreviewPlayer.playPreview(
                                    context = context,
                                    tone = NotificationTone.SAKINAH_CHIME,
                                    muezzin = Muezzin.MAKKAH_ALI_MULLA
                                ) {}
                                reachedAlertTarget = goal
                            } else {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 5.dp.toPx()
                        val inset = strokeWidth / 2f + 6.dp.toPx()
                        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                        val topLeft = Offset(inset, inset)

                        drawArc(
                            color = Color.White.copy(alpha = 0.14f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )

                        if (target.count != null) {
                            drawArc(
                                color = Color.White,
                                startAngle = -90f,
                                sweepAngle = 360f * animatedProgress,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                        } else {
                            drawArc(
                                color = Color.White.copy(alpha = 0.42f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth * 0.7f, cap = StrokeCap.Round)
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = dig(count.toString()),
                            color = DimensionTokens.SnowWhite,
                            fontFamily = InterDisplayFontFamily,
                            fontSize = 62.sp,
                            lineHeight = 64.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.sp,
                            style = tnumStyle
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (target.count != null) {
                                dig("/ ${target.count}")
                            } else {
                                strings.rosaryInfiniteLabel
                            },
                            color = DimensionTokens.Ash,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            style = tnumStyle
                        )
                        if (rounds > 0) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = dig("${strings.rosaryRounds}: $rounds"),
                                color = DimensionTokens.Bone.copy(alpha = 0.72f),
                                fontSize = 12.sp,
                                style = tnumStyle
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = strings.rosaryTapHint,
                    color = DimensionTokens.Ash,
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(18.dp))

                DimensionGhostPillButton(
                    text = strings.rosaryReset,
                    leadingIcon = SakinahIcons.ArrowsClockwise,
                    onClick = {
                        onCountChange(0)
                        onRoundsChange(0)
                    }
                )
            }
        }
    }
    }
}

@Composable
private fun EventsSubPage(
    language: AppLanguage,
    useArabicNumerals: Boolean,
    isRaining: Boolean,
    events: List<HijriDateFormatter.IslamicEvent>,
    onBack: () -> Unit
) {
    val strings = SakinahLocalization.strings(language)
    fun dig(s: String): String = SakinahLocalization.digits(s, language, useArabicNumerals)
    val tnumStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
    val metrics = LocalAdaptiveMetrics.current

    val nextEvent = events.firstOrNull()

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
                top = if (metrics.isCompactHeight) 16.dp else 24.dp,
                bottom = 24.dp,
                start = metrics.horizontalPadding,
                end = metrics.horizontalPadding
            ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        MoreSubPageHeader(title = strings.eventsTitle, onBack = onBack)

        if (nextEvent != null) {
            val nextTitle = if (language == AppLanguage.ARABIC) nextEvent.titleAr else nextEvent.titleEn
            val hijriStr = SakinahLocalization.formatHijriFull(nextEvent.hijriDateInfo, language, useArabicNumerals)
            val gregStr = SakinahLocalization.formatGregorianFull(nextEvent.gregorianDate, language, useArabicNumerals)

            SakinahGlassCard(isRaining = isRaining) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = strings.nextEventLabel,
                        color = DimensionTokens.Ash,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = nextTitle,
                                color = DimensionTokens.SnowWhite,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$hijriStr · $gregStr",
                                color = DimensionTokens.Ash,
                                fontSize = 12.sp
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (nextEvent.daysRemaining == 0L) {
                                    strings.todayTab
                                } else {
                                    dig(nextEvent.daysRemaining.toString())
                                },
                                color = DimensionTokens.SnowWhite,
                                fontFamily = InterDisplayFontFamily,
                                fontSize = 40.sp,
                                lineHeight = 42.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.sp,
                                style = tnumStyle
                            )
                            if (nextEvent.daysRemaining > 0L) {
                                Text(
                                    text = if (nextEvent.daysRemaining == 1L) strings.dayLabel else strings.daysLabel,
                                    color = DimensionTokens.Ash,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        SakinahGlassCard(isRaining = isRaining) {
            events.forEachIndexed { idx, ev ->
                val title = if (language == AppLanguage.ARABIC) ev.titleAr else ev.titleEn
                val hijriStr = SakinahLocalization.formatHijriShort(ev.hijriDateInfo, language, useArabicNumerals)
                val gregStr = SakinahLocalization.formatGregorianFull(ev.gregorianDate, language, useArabicNumerals)
                val isNearest = idx == 0
                val rowShape = RoundedCornerShape(DimensionTokens.RadiusUi)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(rowShape)
                        .background(if (isNearest) Color.White.copy(alpha = 0.09f) else Color.Transparent)
                        .padding(horizontal = 10.dp, vertical = 12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = title,
                            color = if (isNearest) DimensionTokens.SnowWhite else DimensionTokens.Bone,
                            fontSize = 15.sp,
                            fontWeight = if (isNearest) FontWeight.SemiBold else FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$hijriStr · $gregStr",
                            color = DimensionTokens.Ash,
                            fontSize = 11.5.sp
                        )
                    }
                    Text(
                        text = if (ev.daysRemaining == 0L) {
                            strings.todayTab
                        } else {
                            dig("${ev.daysRemaining}${strings.dayShort}")
                        },
                        color = if (isNearest) DimensionTokens.SnowWhite else DimensionTokens.Bone,
                        fontSize = 14.5.sp,
                        fontWeight = if (isNearest) FontWeight.SemiBold else FontWeight.Medium,
                        style = tnumStyle
                    )
                }

                if (idx < events.lastIndex) {
                    HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                }
            }
        }
    }
    }
}

@Composable
private fun MoreChevronNavCard(
    title: String,
    subtitle: String,
    isRaining: Boolean,
    onClick: () -> Unit
) {
    SakinahGlassCard(
        isRaining = isRaining,
        onClick = onClick
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = DimensionTokens.SnowWhite,
                    fontSize = 16.sp,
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
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun MoreSubPageHeader(
    title: String,
    onBack: () -> Unit
) {
    val shape = RoundedCornerShape(DimensionTokens.RadiusPill)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(shape)
                .background(DimensionTokens.Graphite.copy(alpha = 0.52f))
                .border(1.dp, DimensionTokens.HairlineBorder, shape)
                .clickable(onClick = onBack)
        ) {
            Icon(
                painter = painterResource(id = SakinahIcons.CaretLeft),
                contentDescription = null,
                tint = DimensionTokens.SnowWhite,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = title,
            color = DimensionTokens.SnowWhite,
            fontFamily = InterDisplayFontFamily,
            fontSize = 30.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.sp
        )
    }
}
