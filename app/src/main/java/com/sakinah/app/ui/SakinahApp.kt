package com.sakinah.app.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sakinah.app.data.preferences.QuranPreferencesRepository
import com.sakinah.app.data.quran.MushafFontCache
import com.sakinah.app.data.quran.QuranRepository
import com.sakinah.app.data.update.AppUpdateInfo
import com.sakinah.app.data.update.AppUpdateManager
import com.sakinah.app.domain.model.ActivePrayerInfo
import com.sakinah.app.domain.model.AppLanguage
import com.sakinah.app.domain.model.DuaRuqyahCatalog
import com.sakinah.app.domain.model.QuranProgressState
import com.sakinah.app.domain.model.QuranReciterCatalog
import com.sakinah.app.domain.model.SkyCondition
import com.sakinah.app.domain.prayer.HijriDateFormatter
import com.sakinah.app.ui.components.AppUpdateDialog
import com.sakinah.app.ui.components.AthkarPage
import com.sakinah.app.ui.components.MorePage
import com.sakinah.app.ui.components.MoreSubPage
import com.sakinah.app.ui.components.PrayerScheduleCard
import com.sakinah.app.ui.components.QuranPage
import com.sakinah.app.ui.components.SakinahGlassCard
import com.sakinah.app.ui.components.SakinahIcons
import com.sakinah.app.ui.components.SettingsPage
import com.sakinah.app.ui.components.WelcomeOnboardingScreen
import com.sakinah.app.ui.sheets.CitiesSheet
import com.sakinah.app.ui.sky.RealisticSkyBackground
import com.sakinah.app.ui.theme.DimensionTokens
import com.sakinah.app.ui.theme.InterDisplayFontFamily
import com.sakinah.app.ui.theme.LocalAdaptiveMetrics
import com.sakinah.app.ui.theme.SakinahLocalization
import com.sakinah.app.ui.theme.adaptiveContentWidth
import java.util.Locale

private enum class SakinahPage {
    HOME,
    ATHKAR,
    QURAN,
    MORE,
    SETTINGS
}

@Composable
fun SakinahApp(
    viewModel: SakinahViewModel,
    onRequestLocationPermission: () -> Unit,
    onRequestAutoLocationEnable: () -> Unit = onRequestLocationPermission,
    onRequestNotificationPermission: () -> Unit,
    onRequestMasterNotificationsEnable: () -> Unit = onRequestNotificationPermission,
    onRequestPersistentNotificationEnable: () -> Unit = onRequestNotificationPermission,
    permissionRefreshTrigger: Int = 0,
    widgetDestination: String? = null,
    widgetDestinationTrigger: Int = 0
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settingsLoaded = state.settingsLoaded
    val listState = rememberLazyListState()
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val quranPrefsRepo = remember(appContext) { QuranPreferencesRepository(appContext) }
    val quranProgress by quranPrefsRepo.progressFlow.collectAsStateWithLifecycle(
        initialValue = QuranProgressState()
    )

    var activePage by remember { mutableStateOf(SakinahPage.HOME) }
    val visitedPages = remember { mutableStateListOf(SakinahPage.HOME) }
    val tabBackStack = remember { mutableStateListOf<SakinahPage>() }
    var showCitiesSheet by remember { mutableStateOf(false) }
    var scrollToLocationTrigger by remember { mutableIntStateOf(0) }
    var openAlarmsTrigger by remember { mutableIntStateOf(0) }
    var athkarResetTrigger by remember { mutableIntStateOf(0) }
    var quranResetTrigger by remember { mutableIntStateOf(0) }
    var settingsResetTrigger by remember { mutableIntStateOf(0) }
    var quranDistractionFree by remember { mutableStateOf(false) }
    var athkarSubPageOpen by remember { mutableStateOf(false) }
    var moreSubPageOpen by remember { mutableStateOf(false) }
    var settingsSubPageOpen by remember { mutableStateOf(false) }

    // Cross-tab deep-link triggers
    var moreTargetSubPage by remember { mutableStateOf(MoreSubPage.NONE) }
    var moreSubPageTrigger by remember { mutableIntStateOf(0) }
    var moreReturnOnSubPageBack by remember { mutableStateOf(false) }
    var athkarTargetCollectionId by remember { mutableStateOf<String?>(null) }
    var athkarCollectionTrigger by remember { mutableIntStateOf(0) }
    var athkarReturnOnSubPageBack by remember { mutableStateOf(false) }
    var openMushafTrigger by remember { mutableIntStateOf(0) }
    var openKhatmahTrigger by remember { mutableIntStateOf(0) }
    var openRecitersTrigger by remember { mutableIntStateOf(0) }
    var quranReturnOnSubPageBack by remember { mutableStateOf(false) }
    var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var checkingForUpdates by remember { mutableStateOf(false) }
    var updateCheckNote by remember { mutableStateOf<String?>(null) }
    val appScope = rememberCoroutineScope()

    fun navigateToTab(target: SakinahPage) {
        if (target !in visitedPages) {
            visitedPages.add(target)
        }
        if (target == activePage) return
        if (target == SakinahPage.HOME) {
            tabBackStack.clear()
        } else {
            if (tabBackStack.lastOrNull() != activePage) {
                tabBackStack.add(activePage)
                if (tabBackStack.size > 12) {
                    tabBackStack.removeAt(0)
                }
            }
        }
        activePage = target
    }

    fun popBackTab() {
        moreTargetSubPage = MoreSubPage.NONE
        moreSubPageTrigger = 0
        moreReturnOnSubPageBack = false
        athkarTargetCollectionId = null
        athkarCollectionTrigger = 0
        athkarReturnOnSubPageBack = false
        openMushafTrigger = 0
        openKhatmahTrigger = 0
        openRecitersTrigger = 0
        quranReturnOnSubPageBack = false
        tabBackStack.clear()
        activePage = SakinahPage.HOME
    }

    fun navigateToMoreSubPage(target: MoreSubPage, returnToCaller: Boolean = activePage != SakinahPage.MORE) {
        moreTargetSubPage = target
        moreReturnOnSubPageBack = returnToCaller
        moreSubPageTrigger += 1
        navigateToTab(SakinahPage.MORE)
    }

    fun navigateToAthkarCollection(collectionId: String, returnToCaller: Boolean = activePage != SakinahPage.ATHKAR) {
        athkarTargetCollectionId = collectionId
        athkarReturnOnSubPageBack = returnToCaller
        athkarCollectionTrigger += 1
        navigateToTab(SakinahPage.ATHKAR)
    }

    fun navigateToQuranMushaf(returnToCaller: Boolean = activePage != SakinahPage.QURAN) {
        quranReturnOnSubPageBack = returnToCaller
        openMushafTrigger += 1
        navigateToTab(SakinahPage.QURAN)
    }

    fun navigateToQuranKhatmah(returnToCaller: Boolean = activePage != SakinahPage.QURAN) {
        quranReturnOnSubPageBack = returnToCaller
        openKhatmahTrigger += 1
        navigateToTab(SakinahPage.QURAN)
    }

    fun navigateToQuranReciters(returnToCaller: Boolean = activePage != SakinahPage.QURAN) {
        quranReturnOnSubPageBack = returnToCaller
        openRecitersTrigger += 1
        navigateToTab(SakinahPage.QURAN)
    }

    LaunchedEffect(widgetDestinationTrigger, widgetDestination) {
        if (widgetDestinationTrigger > 0 && widgetDestination != null) {
            when (widgetDestination) {
                com.sakinah.app.widget.SakinahWidgetUpdater.DEST_HOME -> {
                    navigateToTab(SakinahPage.HOME)
                }
                com.sakinah.app.widget.SakinahWidgetUpdater.DEST_DUA -> {
                    navigateToMoreSubPage(MoreSubPage.DUA, returnToCaller = false)
                }
                com.sakinah.app.widget.SakinahWidgetUpdater.DEST_TASBEEH -> {
                    navigateToMoreSubPage(MoreSubPage.ROSARY, returnToCaller = false)
                }
                com.sakinah.app.widget.SakinahWidgetUpdater.DEST_QURAN_MUSHAF -> {
                    navigateToQuranMushaf(returnToCaller = false)
                }
                com.sakinah.app.widget.SakinahWidgetUpdater.DEST_KHATMAH -> {
                    navigateToQuranKhatmah(returnToCaller = false)
                }
            }
        }
    }

    // Quietly pre-warm the offline Quran corpus and check GitHub Releases for app updates
    LaunchedEffect(appContext) {
        runCatching { QuranRepository.preload(appContext) }
        AppUpdateManager.cleanup(appContext)
        availableUpdate = AppUpdateManager.checkForUpdate()
    }

    LaunchedEffect(appContext, quranProgress.lastPage) {
        MushafFontCache.prefetchWindow(appContext, quranProgress.lastPage.coerceIn(1, 604), this)
    }

    LaunchedEffect(activePage) {
        if (activePage != SakinahPage.QURAN) {
            quranDistractionFree = false
        }
    }

    val scrollParallaxProvider: () -> Float = remember(listState) {
        {
            if (activePage == SakinahPage.HOME && listState.firstVisibleItemIndex == 0) {
                listState.firstVisibleItemScrollOffset.toFloat()
            } else {
                0f
            }
        }
    }

    val isRaining = state.skyMoment.skyCondition == SkyCondition.RAIN
    val lang = state.settings.language
    val arNums = state.settings.useArabicNumerals
    val layoutDirection = if (lang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val upcomingEvents = remember(state.now.toLocalDate(), state.settings.hijriDayOffset) {
        HijriDateFormatter.upcomingEvents(state.now.toLocalDate(), state.settings.hijriDayOffset)
    }
    val dailyDua = remember(state.now.toLocalDate()) {
        DuaRuqyahCatalog.dailyDuaFor(state.now.toLocalDate())
    }

    val showOnboarding = settingsLoaded && !state.settings.onboardingCompleted

    // Intercept system back / edge swipe on non-Home tabs to jump straight to Home; next back on Home exits the app
    BackHandler(enabled = !showOnboarding && activePage != SakinahPage.HOME) {
        popBackTab()
    }

    // Wrap entire foreground app tree in LayoutDirection.Rtl when Arabic is selected so everything flips RTL
    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Box(modifier = Modifier.fillMaxSize()) {
            // 1. Optimized GPU AGSL RuntimeShader living sky background
            RealisticSkyBackground(
                skyMoment = state.skyMoment,
                palette = state.palette,
                scrollParallaxProvider = scrollParallaxProvider,
                scrimAlpha = 0.08f,
                animate = activePage == SakinahPage.HOME,
                modifier = Modifier.fillMaxSize()
            )

            // 2. First-launch Welcome & Permissions onboarding, or main app pages
            if (showOnboarding) {
                WelcomeOnboardingScreen(
                    language = lang,
                    selectedLocation = state.settings.selectedLocation,
                    isRaining = isRaining,
                    permissionRefreshTrigger = permissionRefreshTrigger,
                    onSelectLanguage = viewModel::setLanguage,
                    onRequestLocationPermission = onRequestLocationPermission,
                    onOpenManualLocation = { showCitiesSheet = true },
                    onRequestNotificationPermission = onRequestNotificationPermission,
                    onFinish = {
                        val hasLoc = androidx.core.content.ContextCompat.checkSelfPermission(
                            context, android.Manifest.permission.ACCESS_FINE_LOCATION
                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
                            androidx.core.content.ContextCompat.checkSelfPermission(
                                context, android.Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                        if (!hasLoc && state.settings.autoLocationEnabled) {
                            viewModel.setAutoLocationEnabled(false)
                        }
                        if (!com.sakinah.app.data.notification.PersistentPrayerService.hasNotificationPermission(context)) {
                            if (state.settings.notificationsEnabled) viewModel.setNotificationsEnabled(false)
                            if (state.settings.persistentNotificationEnabled) viewModel.setPersistentNotificationEnabled(false)
                        }
                        viewModel.completeOnboarding()
                    }
                )
            } else if (settingsLoaded) Box(modifier = Modifier.fillMaxSize()) {
                visitedPages.forEach { page ->
                    val isPageActive = page == activePage
                    KeepAliveTabLayer(
                        visible = isPageActive,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        when (page) {
                            SakinahPage.HOME -> {
                                val metrics = LocalAdaptiveMetrics.current
                                BoxWithConstraints(
                                    contentAlignment = Alignment.TopCenter,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .statusBarsPadding()
                                ) {
                                    val density = LocalDensity.current
                                    val isWideSideBySide = maxWidth >= 680.dp && maxWidth > maxHeight
                                    // Reserve space for the floating bottom nav bar + gesture bar (~108dp)
                                    val usableAboveNavDp = (maxHeight - 108.dp).coerceAtLeast(320.dp)
                                    val homeCompactLevel = when {
                                        isWideSideBySide -> if (usableAboveNavDp < 440.dp) 2 else if (usableAboveNavDp < 500.dp) 1 else 0
                                        usableAboveNavDp < 580.dp -> 2
                                        usableAboveNavDp < 700.dp -> 1
                                        else -> 0
                                    }
                                    val topPadDp = when {
                                        isWideSideBySide -> 12.dp
                                        homeCompactLevel == 2 -> 10.dp
                                        homeCompactLevel == 1 -> 16.dp
                                        else -> 30.dp
                                    }
                                    val sectionGapDp = when (homeCompactLevel) {
                                        2 -> 10.dp
                                        1 -> 14.dp
                                        else -> 20.dp
                                    }
                                    val homeMaxWidth = if (isWideSideBySide) 820.dp else metrics.contentMaxWidth
                                    val viewportHeightPx = with(density) { maxHeight.toPx() }
                                    val topPadPx = with(density) { topPadDp.toPx() }
                                    val itemGapPx = with(density) { sectionGapDp.toPx() }
                                    var aboveFoldHeightPx by remember { mutableIntStateOf(0) }

                                    val extraGapPx = if (aboveFoldHeightPx > 0) {
                                        (viewportHeightPx - topPadPx - itemGapPx - aboveFoldHeightPx).coerceAtLeast(0f)
                                    } else {
                                        with(density) { if (homeCompactLevel > 0) 16.dp.toPx() else 96.dp.toPx() }
                                    }
                                    val extraGapDp = with(density) { extraGapPx.toDp() }

                                    val scrollPx by remember {
                                        derivedStateOf {
                                            if (listState.firstVisibleItemIndex > 0) 10_000f
                                            else listState.firstVisibleItemScrollOffset.toFloat()
                                        }
                                    }
                                    val collapseRangePx = (extraGapPx * 1.4f).coerceAtLeast(with(density) { 120.dp.toPx() })
                                    val pullUpPx = if (extraGapPx <= 0f) 0f else {
                                        val t = (scrollPx / collapseRangePx).coerceIn(0f, 1f)
                                        val eased = t * t * (3f - 2f * t)
                                        extraGapPx * eased
                                    }
                                    val belowFoldModifier = Modifier
                                        .fillMaxWidth()
                                        .offset { IntOffset(0, -pullUpPx.roundToInt()) }

                                    LazyColumn(
                                        state = listState,
                                        contentPadding = PaddingValues(
                                            top = topPadDp,
                                            bottom = (128.dp - extraGapDp).coerceAtLeast(112.dp),
                                            start = metrics.horizontalPadding,
                                            end = metrics.horizontalPadding
                                        ),
                                        verticalArrangement = Arrangement.spacedBy(sectionGapDp),
                                        modifier = Modifier
                                            .adaptiveContentWidth(homeMaxWidth)
                                            .fillMaxHeight()
                                    ) {
                                        item(key = "above_the_fold") {
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                if (isWideSideBySide) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .heightIn(min = (usableAboveNavDp - topPadDp).coerceAtLeast(360.dp))
                                                            .onSizeChanged { aboveFoldHeightPx = it.height }
                                                    ) {
                                                        Box(
                                                            contentAlignment = Alignment.Center,
                                                            modifier = Modifier.weight(1f)
                                                        ) {
                                                            MinimalPrayerHero(
                                                                state = state,
                                                                countdownActivePrayerFlow = viewModel.countdownActivePrayer,
                                                                compactLevel = homeCompactLevel,
                                                                centered = true,
                                                                onOpenLocationSettings = {
                                                                    navigateToTab(SakinahPage.SETTINGS)
                                                                    scrollToLocationTrigger += 1
                                                                }
                                                            )
                                                        }
                                                        Box(modifier = Modifier.weight(1f)) {
                                                            PrayerScheduleCard(
                                                                schedule = state.schedule,
                                                                now = state.now,
                                                                isnaSchedule = state.isnaSchedule,
                                                                activeInfo = state.activePrayer,
                                                                language = lang,
                                                                use24HourFormat = state.settings.use24HourFormat,
                                                                useArabicNumerals = arNums,
                                                                notificationsEnabled = state.settings.notificationsEnabled,
                                                                enabledAlerts = state.settings.enabledPrayerAlerts,
                                                                isRaining = isRaining,
                                                                showTomorrowToggle = false,
                                                                viewingTomorrow = false,
                                                                onSelectTomorrow = {},
                                                                showSupererogatory = state.settings.showSupererogatoryPrayers,
                                                                compactLevel = homeCompactLevel,
                                                                onToggleAlert = { prayer ->
                                                                    onRequestNotificationPermission()
                                                                    viewModel.togglePrayerAlert(prayer)
                                                                }
                                                            )
                                                        }
                                                    }
                                                } else {
                                                    Column(
                                                        verticalArrangement = Arrangement.spacedBy(sectionGapDp),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .onSizeChanged { aboveFoldHeightPx = it.height }
                                                    ) {
                                                        MinimalPrayerHero(
                                                            state = state,
                                                            countdownActivePrayerFlow = viewModel.countdownActivePrayer,
                                                            compactLevel = homeCompactLevel,
                                                            onOpenLocationSettings = {
                                                                navigateToTab(SakinahPage.SETTINGS)
                                                                scrollToLocationTrigger += 1
                                                            }
                                                        )

                                                        HorizontalDivider(
                                                            thickness = 1.dp,
                                                            color = DimensionTokens.HairlineDivider
                                                        )

                                                        PrayerScheduleCard(
                                                            schedule = state.schedule,
                                                            now = state.now,
                                                            isnaSchedule = state.isnaSchedule,
                                                            activeInfo = state.activePrayer,
                                                            language = lang,
                                                            use24HourFormat = state.settings.use24HourFormat,
                                                            useArabicNumerals = arNums,
                                                            notificationsEnabled = state.settings.notificationsEnabled,
                                                            enabledAlerts = state.settings.enabledPrayerAlerts,
                                                            isRaining = isRaining,
                                                            showTomorrowToggle = false,
                                                            viewingTomorrow = false,
                                                            onSelectTomorrow = {},
                                                            showSupererogatory = state.settings.showSupererogatoryPrayers,
                                                            compactLevel = homeCompactLevel,
                                                            onToggleAlert = { prayer ->
                                                                onRequestNotificationPermission()
                                                                viewModel.togglePrayerAlert(prayer)
                                                            }
                                                        )
                                                    }
                                                }
                                                if (extraGapDp > 0.dp) {
                                                    Spacer(modifier = Modifier.height(extraGapDp))
                                                }
                                            }
                                        }

                                        item(key = "quick_access") {
                                            Box(modifier = belowFoldModifier) {
                                                HomeQuickAccessSection(
                                                    language = lang,
                                                    isRaining = isRaining,
                                                    onOpenQibla = { navigateToMoreSubPage(MoreSubPage.QIBLA) },
                                                    onOpenDua = { navigateToMoreSubPage(MoreSubPage.DUA) },
                                                    onOpenTasbeeh = { navigateToMoreSubPage(MoreSubPage.ROSARY) },
                                                    onOpenMosques = { navigateToMoreSubPage(MoreSubPage.NEARBY_MOSQUES) }
                                                )
                                            }
                                        }

                                        if (quranProgress.hasSavedPosition) {
                                            val savedSurah = quranProgress.savedPositionSurah!!
                                            val savedAyah = quranProgress.savedPositionAyah!!
                                            item(key = "continue_reading") {
                                                Box(modifier = belowFoldModifier) {
                                                    HomeContinueReadingSection(
                                                        savedSurah = savedSurah,
                                                        savedAyah = savedAyah,
                                                        language = lang,
                                                        useArabicNumerals = arNums,
                                                        isRaining = isRaining,
                                                        onOpenMushaf = { navigateToQuranMushaf() }
                                                    )
                                                }
                                            }
                                        }

                                        item(key = "home_reciters") {
                                            val currentReciter = remember(quranProgress.selectedReciterId) {
                                                QuranReciterCatalog.byId(quranProgress.selectedReciterId)
                                            }
                                            Box(modifier = belowFoldModifier) {
                                                HomeRecitersSection(
                                                    reciterName = if (lang == AppLanguage.ARABIC) currentReciter.arabicName else currentReciter.englishName,
                                                    language = lang,
                                                    isRaining = isRaining,
                                                    onOpenReciters = { navigateToQuranReciters() }
                                                )
                                            }
                                        }

                                        item(key = "home_athkar") {
                                            Box(modifier = belowFoldModifier) {
                                                HomeAthkarQuickSection(
                                                    language = lang,
                                                    isRaining = isRaining,
                                                    onOpenMorning = { navigateToAthkarCollection("morning") },
                                                    onOpenEvening = { navigateToAthkarCollection("evening") },
                                                    onOpenSleep = { navigateToAthkarCollection("sleep") }
                                                )
                                            }
                                        }

                                        item(key = "daily_dua") {
                                            Box(modifier = belowFoldModifier) {
                                                HomeDailyDuaSection(
                                                    dua = dailyDua,
                                                    language = lang,
                                                    isRaining = isRaining,
                                                    onOpenDua = { navigateToMoreSubPage(MoreSubPage.DUA) }
                                                )
                                            }
                                        }

                                        item(key = "home_events") {
                                            Box(modifier = belowFoldModifier) {
                                                HomeIslamicEventsSection(
                                                    events = upcomingEvents.take(3),
                                                    language = lang,
                                                    useArabicNumerals = arNums,
                                                    isRaining = isRaining,
                                                    onViewAll = { navigateToMoreSubPage(MoreSubPage.EVENTS) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            SakinahPage.ATHKAR -> {
                                AthkarPage(
                                    settings = state.settings,
                                    isRaining = isRaining,
                                    isActive = isPageActive,
                                    resetToRootTrigger = athkarResetTrigger,
                                    openCollectionIdRequest = athkarTargetCollectionId,
                                    openCollectionTrigger = athkarCollectionTrigger,
                                    returnOnSubPageBack = athkarReturnOnSubPageBack,
                                    onExitToPreviousTab = ::popBackTab,
                                    onSubPageOpenChange = { athkarSubPageOpen = it }
                                )
                            }

                            SakinahPage.QURAN -> {
                                val isNight = state.now.isBefore(state.schedule.fajr) || !state.now.isBefore(state.schedule.maghrib)
                                QuranPage(
                                    settings = state.settings,
                                    schedule = state.schedule,
                                    todayDate = state.now.toLocalDate(),
                                    isNightTime = isNight,
                                    isRaining = isRaining,
                                    onDistractionFreeChange = { quranDistractionFree = it },
                                    onEnsureMasterNotifications = {
                                        onRequestMasterNotificationsEnable()
                                    },
                                    onUpdateAlarmPreferences = { transform ->
                                        onRequestNotificationPermission()
                                        viewModel.updateAlarmPreferences(transform)
                                    },
                                    openMushafTrigger = openMushafTrigger,
                                    openKhatmahTrigger = openKhatmahTrigger,
                                    openRecitersTrigger = openRecitersTrigger,
                                    isActive = isPageActive,
                                    resetToRootTrigger = quranResetTrigger,
                                    returnOnSubPageBack = quranReturnOnSubPageBack,
                                    onExitToPreviousTab = ::popBackTab
                                )
                            }

                            SakinahPage.MORE -> {
                                MorePage(
                                    settings = state.settings,
                                    schedule = state.schedule,
                                    activePrayer = state.activePrayer,
                                    skyPhase = state.skyMoment.phase,
                                    quranProgress = quranProgress,
                                    hijriDate = state.hijriDate,
                                    qiblaInfo = state.qiblaInfo,
                                    compassAzimuthFlow = viewModel.compassAzimuth,
                                    compassAvailable = viewModel.compassAvailable,
                                    todayDate = state.now.toLocalDate(),
                                    isRaining = isRaining,
                                    isActive = isPageActive,
                                    onSelectWidgetStyle = viewModel::setWidgetStyle,
                                    targetSubPage = moreTargetSubPage,
                                    targetSubPageTrigger = moreSubPageTrigger,
                                    returnOnSubPageBack = moreReturnOnSubPageBack,
                                    onExitToPreviousTab = ::popBackTab,
                                    onOpenSleepAthkar = { navigateToAthkarCollection("sleep") },
                                    onSubPageOpenChange = { moreSubPageOpen = it }
                                )
                            }

                            SakinahPage.SETTINGS -> {
                                SettingsPage(
                                    settings = state.settings,
                                    schedule = state.schedule,
                                    hijriDate = state.hijriDate,
                                    todayDate = state.now.toLocalDate(),
                                    isRaining = isRaining,
                                    isActive = isPageActive,
                                    resetToRootTrigger = settingsResetTrigger,
                                    scrollToLocationTrigger = scrollToLocationTrigger,
                                    openNotificationsTrigger = openAlarmsTrigger,
                                    onSubPageOpenChange = { settingsSubPageOpen = it },
                                    onSelectLanguage = viewModel::setLanguage,
                                    onToggleArabicNumerals = viewModel::setUseArabicNumerals,
                                    onToggle24Hour = viewModel::setUse24HourFormat,
                                    onSelectTimeFormat = viewModel::setTimeFormatPreference,
                                    onToggleHijriDate = viewModel::setShowHijriDate,
                                    onSetHijriOffset = viewModel::setHijriDayOffset,
                                    onToggleTomorrowPrayers = viewModel::setShowTomorrowPrayers,
                                    onToggleSupererogatory = viewModel::setShowSupererogatoryPrayers,
                                    onToggleAutoLocation = { enabled ->
                                        if (enabled) onRequestAutoLocationEnable()
                                        else viewModel.setAutoLocationEnabled(false)
                                    },
                                    onOpenCities = { showCitiesSheet = true },
                                    onToggleMasterNotifications = { enabled ->
                                        if (enabled) onRequestMasterNotificationsEnable()
                                        else viewModel.setNotificationsEnabled(false)
                                    },
                                    onUpdateAlarmPreferences = { transform ->
                                        onRequestNotificationPermission()
                                        viewModel.updateAlarmPreferences(transform)
                                    },
                                    onTogglePersistentNotification = { enabled ->
                                        if (enabled) onRequestPersistentNotificationEnable()
                                        else viewModel.setPersistentNotificationEnabled(false)
                                    },
                                    onRequestNotificationPermission = onRequestNotificationPermission,
                                    permissionRefreshTrigger = permissionRefreshTrigger,
                                    onToggleAutoCalcMethod = viewModel::setAutoCalculationMethod,
                                    onSelectCalculationMethod = viewModel::setCalculationMethod,
                                    onToggleIsnaComparison = viewModel::setShowIsnaComparison,
                                    onSelectAsrMethod = viewModel::setAsrMethod,
                                    onSelectHighLatRule = viewModel::setHighLatitudeRule,
                                    onToggleDaylightSaving = viewModel::setDaylightSavingEnabled,
                                    onSetMinuteOffset = viewModel::setPrayerMinuteOffset,
                                    onToggleIqamahTimer = viewModel::setIqamahTimerEnabled,
                                    onUpdateIqamahDuration = viewModel::updateIqamahDuration,
                                    onResetAdjustmentDefaults = viewModel::resetPrayerAdjustmentDefaults,
                                    isCheckingForUpdates = checkingForUpdates,
                                    onCheckForUpdates = {
                                        if (!checkingForUpdates) {
                                            checkingForUpdates = true
                                            appScope.launch {
                                                val result = AppUpdateManager.checkForUpdateDetailed()
                                                checkingForUpdates = false
                                                when (result) {
                                                    is com.sakinah.app.data.update.UpdateCheckResult.Available -> {
                                                        availableUpdate = result.info
                                                    }
                                                    is com.sakinah.app.data.update.UpdateCheckResult.UpToDate -> {
                                                        val note = if (lang == AppLanguage.ARABIC) {
                                                            "أنت تستخدم أحدث إصدار"
                                                        } else {
                                                            "You're on the latest version"
                                                        }
                                                        updateCheckNote = note
                                                        delay(2600)
                                                        if (updateCheckNote == note) updateCheckNote = null
                                                    }
                                                    is com.sakinah.app.data.update.UpdateCheckResult.Failed -> {
                                                        val note = if (lang == AppLanguage.ARABIC) {
                                                            "تعذّر التحقق من التحديثات حالياً"
                                                        } else {
                                                            "Couldn't check for updates right now"
                                                        }
                                                        updateCheckNote = note
                                                        delay(3000)
                                                        if (updateCheckNote == note) updateCheckNote = null
                                                    }
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 3. Transient status pill
            val activeStatusMessage = state.statusMessage ?: updateCheckNote
            AnimatedVisibility(
                visible = activeStatusMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 12.dp)
            ) {
                activeStatusMessage?.let { msg ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(DimensionTokens.RadiusPill))
                            .background(DimensionTokens.Graphite)
                            .border(1.dp, DimensionTokens.HairlineStrong, RoundedCornerShape(DimensionTokens.RadiusPill))
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(msg, color = DimensionTokens.Bone, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }

            // 4. 5-Tab Dimension Floating Frosted Nav Bar (auto-hides immediately during onboarding & on any sub-page)
            val anySubPageOpen = when (activePage) {
                SakinahPage.ATHKAR -> athkarSubPageOpen
                SakinahPage.QURAN -> quranDistractionFree
                SakinahPage.MORE -> moreSubPageOpen
                SakinahPage.SETTINGS -> settingsSubPageOpen
                SakinahPage.HOME -> false
            }
            if (settingsLoaded && !showOnboarding && !anySubPageOpen) {
                Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                    DimensionFloatingNavBar(
                        language = lang,
                        activePage = activePage,
                        onSelectPage = { target ->
                            when (target) {
                                SakinahPage.MORE -> {
                                    moreTargetSubPage = MoreSubPage.NONE
                                    moreReturnOnSubPageBack = false
                                    moreSubPageTrigger += 1
                                }
                                SakinahPage.ATHKAR -> {
                                    athkarTargetCollectionId = null
                                    athkarReturnOnSubPageBack = false
                                    athkarCollectionTrigger = 0
                                    athkarResetTrigger += 1
                                }
                                SakinahPage.QURAN -> {
                                    openMushafTrigger = 0
                                    openKhatmahTrigger = 0
                                    openRecitersTrigger = 0
                                    quranReturnOnSubPageBack = false
                                    quranResetTrigger += 1
                                }
                                SakinahPage.SETTINGS -> {
                                    settingsResetTrigger += 1
                                }
                                else -> Unit
                            }
                            navigateToTab(target)
                        }
                    )
                }
            }
        }

        if (showCitiesSheet) {
            CitiesSheet(
                language = lang,
                searchResults = state.searchResults,
                isSearching = state.isSearchingCities,
                onSearchQueryChange = viewModel::searchCities,
                onSelectLocation = viewModel::selectLocation,
                onDismiss = { showCitiesSheet = false }
            )
        }

        availableUpdate?.let { update ->
            if (!showOnboarding) {
                AppUpdateDialog(
                    info = update,
                    isArabic = lang == AppLanguage.ARABIC,
                    permissionRefreshTrigger = permissionRefreshTrigger,
                    onDismiss = { availableUpdate = null }
                )
            }
        }
    }
}

@Composable
private fun KeepAliveTabLayer(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Layout(
        content = content,
        modifier = modifier
    ) { measurables, constraints ->
        val placeables = measurables.map { it.measure(constraints) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            if (visible) {
                placeables.forEach { it.place(0, 0) }
            }
        }
    }
}

@Composable
private fun MinimalPrayerHero(
    state: SakinahUiState,
    countdownActivePrayerFlow: kotlinx.coroutines.flow.StateFlow<ActivePrayerInfo>,
    compactLevel: Int = 0,
    centered: Boolean = false,
    onOpenLocationSettings: () -> Unit
) {
    val activePrayer by countdownActivePrayerFlow.collectAsStateWithLifecycle()
    val lang = state.settings.language
    val isAr = lang == AppLanguage.ARABIC
    val arNums = state.settings.useArabicNumerals
    val strings = SakinahLocalization.strings(lang)
    val nowZoned = java.time.ZonedDateTime.now(state.settings.selectedLocation.zone)
    val activeIqamah = if (state.settings.iqamahTimerEnabled) {
        com.sakinah.app.widget.SakinahWidgetUpdater.resolveActiveIqamah(
            now = nowZoned,
            schedule = state.schedule,
            durations = state.settings.iqamahDurations,
            enabled = true
        )
    } else null
    val nextPrayer = activePrayer.nextPrayerName
    val currentPhase = activePrayer.currentPhaseName
    val heroRemainingMs = if (activeIqamah != null) {
        java.time.Duration.between(nowZoned, activeIqamah.iqamahTime).toMillis().coerceAtLeast(0L)
    } else {
        activePrayer.remainingMillis
    }
    val windowProgress = if (activeIqamah != null) {
        val totalMs = (activeIqamah.durationMinutes * 60_000L).coerceAtLeast(1L)
        val elapsedMs = java.time.Duration.between(activeIqamah.adhanTime, nowZoned).toMillis().coerceIn(0L, totalMs)
        (elapsedMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
    } else {
        activePrayer.currentWindowProgress.coerceIn(0f, 1f)
    }
    val heroTextShadow = remember {
        Shadow(
            color = Color(0x8A061120),
            offset = Offset(0f, 1.5f),
            blurRadius = 11f
        )
    }
    val heroDisplayShadow = remember {
        Shadow(
            color = Color(0x80061120),
            offset = Offset(0f, 2.5f),
            blurRadius = 18f
        )
    }
    val heroStyle = LocalTextStyle.current.copy(shadow = heroTextShadow)
    val tnumStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum", shadow = heroTextShadow)
    val tnumDisplayStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum", shadow = heroDisplayShadow)

    Column(
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
    ) {
        Text(
            text = SakinahLocalization.formatPreciseLocation(
                name = state.settings.selectedLocation.name,
                country = state.settings.selectedLocation.country,
                language = lang
            ),
            color = DimensionTokens.SnowWhite,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            style = heroStyle,
            modifier = Modifier.clickable(onClick = onOpenLocationSettings)
        )

        Spacer(modifier = Modifier.height(3.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = SakinahLocalization.formatHijriShort(state.hijriDate, lang, arNums),
                color = DimensionTokens.Bone,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = 0.sp,
                style = heroStyle
            )

            Text(
                text = "·",
                color = DimensionTokens.Bone.copy(alpha = 0.72f),
                fontSize = 12.5.sp,
                style = heroStyle
            )

            Text(
                text = SakinahLocalization.formatGregorianShort(state.now.toLocalDate(), lang, arNums),
                color = DimensionTokens.Bone,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = 0.sp,
                style = heroStyle
            )
        }

        val metrics = LocalAdaptiveMetrics.current
        val countdownSp = when (compactLevel) {
            2 -> 42.sp
            1 -> if (metrics.isSmallPhone) 48.sp else 56.sp
            else -> metrics.heroCountdownSp
        }
        Spacer(modifier = Modifier.height(when (compactLevel) { 2 -> 8.dp; 1 -> 12.dp; else -> 22.dp }))

        // Keep HH:MM:SS digits LTR even when whole screen is RTL
        val countdownText = SakinahLocalization.digits(
            input = formatCountdown(heroRemainingMs),
            language = lang,
            useArabicNumerals = arNums
        )
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
                text = countdownText,
                color = DimensionTokens.SnowWhite,
                fontFamily = InterDisplayFontFamily,
                fontSize = countdownSp,
                lineHeight = countdownSp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.sp,
                maxLines = 1,
                softWrap = false,
                style = tnumDisplayStyle
            )
        }

        Spacer(modifier = Modifier.height(if (compactLevel == 2) 4.dp else 8.dp))

        val formattedTargetTime = SakinahLocalization.formatTime(
            time = activeIqamah?.iqamahTime ?: activePrayer.nextPrayerTime,
            use24Hour = state.settings.use24HourFormat,
            language = lang,
            useArabicNumerals = arNums
        )
        val isNextPrayerFriday = activePrayer.nextPrayerTime.dayOfWeek == java.time.DayOfWeek.FRIDAY
        val isCurrentPhaseFriday = nowZoned.dayOfWeek == java.time.DayOfWeek.FRIDAY
        val subtitlePrefix = if (activeIqamah != null) {
            val pName = activeIqamah.prayerName.localizedName(lang, isCurrentPhaseFriday)
            if (isAr) "متبقي على إقامة $pName" else "Until $pName Iqamah"
        } else {
            "${strings.untilPrefix} ${nextPrayer.localizedName(lang, isNextPrayerFriday)}"
        }
        val subtitleSp = when {
            compactLevel == 2 -> 14.5.sp
            metrics.isSmallPhone || compactLevel == 1 -> 16.sp
            else -> 18.sp
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = subtitlePrefix,
                color = DimensionTokens.SnowWhite,
                fontSize = subtitleSp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = heroStyle,
                modifier = Modifier.weight(1f, fill = false)
            )
            Text(
                text = "·  $formattedTargetTime",
                color = DimensionTokens.SnowWhite,
                fontSize = subtitleSp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                style = tnumStyle
            )
        }

        Spacer(modifier = Modifier.height(when (compactLevel) { 2 -> 8.dp; 1 -> 12.dp; else -> 16.dp }))

        // Prayer-window (or Iqamah-window) elapsed progress bar
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(DimensionTokens.RadiusPill))
                    .background(Color(0x45061120))
                    .background(Color.White.copy(alpha = 0.22f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(windowProgress.coerceAtLeast(0.03f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(DimensionTokens.RadiusPill))
                        .background(DimensionTokens.SnowWhite)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (activeIqamah != null) {
                        if (isAr) "الأذان" else "Adhan"
                    } else {
                        currentPhase.localizedName(lang, isCurrentPhaseFriday)
                    },
                    color = DimensionTokens.Bone,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    style = heroStyle
                )
                Text(
                    text = if (activeIqamah != null) {
                        if (isAr) "الإقامة" else "Iqamah"
                    } else {
                        nextPrayer.localizedName(lang, isNextPrayerFriday)
                    },
                    color = DimensionTokens.SnowWhite,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    style = heroStyle
                )
            }
        }
    }
}

@Composable
private fun HomeSectionHeader(
    title: String,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp)
    ) {
        Text(
            text = title,
            color = DimensionTokens.SnowWhite,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.sp
        )
        if (actionText != null && onActionClick != null) {
            Text(
                text = actionText,
                color = DimensionTokens.Bone,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun HomeQuickAccessSection(
    language: AppLanguage,
    isRaining: Boolean,
    onOpenQibla: () -> Unit,
    onOpenDua: () -> Unit,
    onOpenTasbeeh: () -> Unit,
    onOpenMosques: () -> Unit
) {
    val isAr = language == AppLanguage.ARABIC
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HomeSectionHeader(title = if (isAr) "الوصول السريع" else "Quick Access")
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.Top,
            modifier = Modifier.fillMaxWidth()
        ) {
            QuickAccessTile(
                iconRes = SakinahIcons.Compass,
                label = if (isAr) "القبلة" else "Qibla",
                isRaining = isRaining,
                onClick = onOpenQibla,
                modifier = Modifier.weight(1f)
            )
            QuickAccessTile(
                iconRes = SakinahIcons.HandsPraying,
                label = if (isAr) "الأدعية" else "Dua",
                isRaining = isRaining,
                onClick = onOpenDua,
                modifier = Modifier.weight(1f)
            )
            QuickAccessTile(
                iconRes = SakinahIcons.CirclesFour,
                label = if (isAr) "التسبيح" else "Tasbeeh",
                isRaining = isRaining,
                onClick = onOpenTasbeeh,
                modifier = Modifier.weight(1f)
            )
            QuickAccessTile(
                iconRes = SakinahIcons.Mosque,
                label = if (isAr) "المساجد" else "Mosques",
                isRaining = isRaining,
                onClick = onOpenMosques,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun QuickAccessTile(
    @DrawableRes iconRes: Int,
    label: String,
    @Suppress("UNUSED_PARAMETER") isRaining: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tileShape = RoundedCornerShape(18.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp),
        modifier = modifier
            .clip(tileShape)
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(68.dp)
                .clip(tileShape)
                .background(DimensionTokens.GlassCardBase)
                .background(DimensionTokens.GlassCardFrosted)
                .border(1.dp, DimensionTokens.HairlineBorder, tileShape)
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = label,
                tint = DimensionTokens.SnowWhite,
                modifier = Modifier.size(25.dp)
            )
        }
        Text(
            text = label,
            color = DimensionTokens.Bone,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun HomeContinueReadingSection(
    savedSurah: Int,
    savedAyah: Int,
    language: AppLanguage,
    useArabicNumerals: Boolean,
    isRaining: Boolean,
    onOpenMushaf: () -> Unit
) {
    val isAr = language == AppLanguage.ARABIC
    val refText = SakinahLocalization.digits(
        input = "$savedSurah:$savedAyah",
        language = language,
        useArabicNumerals = useArabicNumerals
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HomeSectionHeader(title = if (isAr) "متابعة القراءة" else "Continue Reading")
        SakinahGlassCard(
            isRaining = isRaining,
            onClick = onOpenMushaf
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, DimensionTokens.HairlineBorder, RoundedCornerShape(12.dp))
                ) {
                    Icon(
                        painter = painterResource(id = SakinahIcons.BookmarkSimpleFill),
                        contentDescription = null,
                        tint = DimensionTokens.SnowWhite,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isAr) "العودة إلى المصحف" else "Return to Mushaf",
                        color = DimensionTokens.SnowWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isAr) "المتابعة من الآية المحفوظة" else "Continue from saved ayah",
                        color = DimensionTokens.Ash,
                        fontSize = 12.5.sp
                    )
                }
                Text(
                    text = refText,
                    color = DimensionTokens.Ash,
                    fontSize = 13.sp,
                    maxLines = 1
                )
                Icon(
                    painter = painterResource(id = SakinahIcons.CaretRight),
                    contentDescription = null,
                    tint = DimensionTokens.Ash,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeRecitersSection(
    reciterName: String,
    language: AppLanguage,
    isRaining: Boolean,
    onOpenReciters: () -> Unit
) {
    val isAr = language == AppLanguage.ARABIC

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HomeSectionHeader(title = if (isAr) "التلاوات الصوتية" else "Audio Recitations")
        SakinahGlassCard(
            isRaining = isRaining,
            onClick = onOpenReciters
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, DimensionTokens.HairlineBorder, RoundedCornerShape(12.dp))
                ) {
                    Icon(
                        painter = painterResource(id = SakinahIcons.Headphones),
                        contentDescription = null,
                        tint = DimensionTokens.SnowWhite,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isAr) "القرّاء" else "Reciters",
                        color = DimensionTokens.SnowWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = reciterName,
                        color = DimensionTokens.Ash,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    painter = painterResource(id = SakinahIcons.CaretRight),
                    contentDescription = null,
                    tint = DimensionTokens.Ash,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeAthkarQuickSection(
    language: AppLanguage,
    @Suppress("UNUSED_PARAMETER") isRaining: Boolean,
    onOpenMorning: () -> Unit,
    onOpenEvening: () -> Unit,
    onOpenSleep: () -> Unit
) {
    val isAr = language == AppLanguage.ARABIC
    val cardShape = RoundedCornerShape(DimensionTokens.RadiusCard)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HomeSectionHeader(title = if (isAr) "الأذكار" else "Athkar")
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(DimensionTokens.GlassCardBase)
                .background(DimensionTokens.GlassCardFrosted)
                .border(1.dp, DimensionTokens.HairlineBorder, cardShape)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            HomeAthkarTextSegment(
                label = if (isAr) "الصباح" else "Morning",
                onClick = onOpenMorning,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(20.dp)
                    .background(DimensionTokens.HairlineDivider)
            )
            HomeAthkarTextSegment(
                label = if (isAr) "المساء" else "Evening",
                onClick = onOpenEvening,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(20.dp)
                    .background(DimensionTokens.HairlineDivider)
            )
            HomeAthkarTextSegment(
                label = if (isAr) "النوم" else "Sleep",
                onClick = onOpenSleep,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun HomeAthkarTextSegment(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp, horizontal = 6.dp)
    ) {
        Text(
            text = label,
            color = DimensionTokens.SnowWhite,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HomeDailyDuaSection(
    dua: com.sakinah.app.domain.model.SupplicationEntry,
    language: AppLanguage,
    isRaining: Boolean,
    onOpenDua: () -> Unit
) {
    val isAr = language == AppLanguage.ARABIC
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HomeSectionHeader(
            title = if (isAr) "دعاء اليوم" else "Dua",
            actionText = if (isAr) "عرض الكل" else "View All",
            onActionClick = onOpenDua
        )
        SakinahGlassCard(
            isRaining = isRaining,
            onClick = onOpenDua
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = dua.arabicText,
                        color = DimensionTokens.SnowWhite,
                        fontSize = 20.sp,
                        lineHeight = 34.sp,
                        textAlign = TextAlign.Right,
                        style = TextStyle(textDirection = TextDirection.Rtl),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = dua.localizedSource(language),
                        color = DimensionTokens.Ash,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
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

@Composable
private fun HomeIslamicEventsSection(
    events: List<HijriDateFormatter.IslamicEvent>,
    language: AppLanguage,
    useArabicNumerals: Boolean,
    isRaining: Boolean,
    onViewAll: () -> Unit
) {
    val isAr = language == AppLanguage.ARABIC
    val strings = SakinahLocalization.strings(language)
    val tnumStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HomeSectionHeader(
            title = if (isAr) "المناسبات الإسلامية" else "Islamic Events",
            actionText = if (isAr) "عرض الكل" else "View All",
            onActionClick = onViewAll
        )
        SakinahGlassCard(
            isRaining = isRaining,
            onClick = onViewAll
        ) {
            events.forEachIndexed { idx, ev ->
                val title = if (isAr) ev.titleAr else ev.titleEn
                val hijriStr = SakinahLocalization.formatHijriShort(ev.hijriDateInfo, language, useArabicNumerals)
                val gregStr = SakinahLocalization.formatGregorianShort(ev.gregorianDate, language, useArabicNumerals)
                val remainingText = if (ev.daysRemaining == 0L) {
                    strings.todayTab
                } else {
                    val countStr = SakinahLocalization.digits(ev.daysRemaining.toString(), language, useArabicNumerals)
                    if (isAr) "بعد $countStr يوم" else "In $countStr ${if (ev.daysRemaining == 1L) "day" else "days"}"
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = title,
                            color = DimensionTokens.SnowWhite,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$hijriStr · $gregStr",
                            color = DimensionTokens.Ash,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(DimensionTokens.RadiusPill))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, DimensionTokens.HairlineBorder, RoundedCornerShape(DimensionTokens.RadiusPill))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = remainingText,
                            color = DimensionTokens.Bone,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            style = tnumStyle
                        )
                    }
                }
                if (idx < events.lastIndex) {
                    HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                }
            }
        }
    }
}

@Composable
private fun DimensionFloatingNavBar(
    language: AppLanguage,
    activePage: SakinahPage,
    onSelectPage: (SakinahPage) -> Unit,
    modifier: Modifier = Modifier
) {
    val isAr = language == AppLanguage.ARABIC
    val strings = SakinahLocalization.strings(language)
    val metrics = LocalAdaptiveMetrics.current
    val navShape = RoundedCornerShape(DimensionTokens.RadiusFloatingNav)
    val outerHorizontal = if (metrics.isSmallPhone) 10.dp else 14.dp

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = outerHorizontal, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .adaptiveContentWidth(metrics.navBarMaxWidth)
                .clip(navShape)
                .background(DimensionTokens.FloatingNavSurface)
                .border(1.dp, DimensionTokens.HairlineBorder, navShape)
                .padding(horizontal = if (metrics.isSmallPhone) 4.dp else 6.dp, vertical = 7.dp)
        ) {
            StackedNavSlot(
                label = if (isAr) "الرئيسية" else "Home",
                iconRes = SakinahIcons.House,
                selected = activePage == SakinahPage.HOME,
                onClick = { onSelectPage(SakinahPage.HOME) },
                modifier = Modifier.weight(1f)
            )
            StackedNavSlot(
                label = strings.tabAthkar,
                iconRes = SakinahIcons.FileText,
                selected = activePage == SakinahPage.ATHKAR,
                onClick = { onSelectPage(SakinahPage.ATHKAR) },
                modifier = Modifier.weight(1f)
            )
            StackedNavSlot(
                label = strings.tabQuran,
                iconRes = SakinahIcons.BookOpenText,
                selected = activePage == SakinahPage.QURAN,
                onClick = { onSelectPage(SakinahPage.QURAN) },
                modifier = Modifier.weight(1f)
            )
            StackedNavSlot(
                label = strings.tabMore,
                iconRes = SakinahIcons.SquaresFour,
                selected = activePage == SakinahPage.MORE,
                onClick = { onSelectPage(SakinahPage.MORE) },
                modifier = Modifier.weight(1f)
            )
            StackedNavSlot(
                label = strings.tabSettings,
                iconRes = SakinahIcons.GearSix,
                selected = activePage == SakinahPage.SETTINGS,
                onClick = { onSelectPage(SakinahPage.SETTINGS) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StackedNavSlot(
    label: String,
    @DrawableRes iconRes: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val metrics = LocalAdaptiveMetrics.current
    val pillShape = RoundedCornerShape(DimensionTokens.RadiusPill)
    val pillWidth = if (metrics.isSmallPhone) 40.dp else 46.dp
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .width(pillWidth)
                .height(30.dp)
                .clip(pillShape)
                .background(
                    if (selected) Color.White.copy(alpha = 0.16f) else Color.Transparent
                )
                .border(
                    width = if (selected) 1.dp else 0.dp,
                    color = if (selected) Color.White.copy(alpha = 0.24f) else Color.Transparent,
                    shape = pillShape
                )
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = label,
                tint = if (selected) DimensionTokens.SnowWhite else DimensionTokens.Bone.copy(alpha = 0.68f),
                modifier = Modifier.size(19.dp)
            )
        }
        Text(
            text = label,
            color = if (selected) DimensionTokens.SnowWhite else DimensionTokens.Ash,
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

fun formatCountdown(remainingMillis: Long): String {
    val totalSeconds = (remainingMillis / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
}
