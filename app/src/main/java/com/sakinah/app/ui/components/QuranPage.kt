package com.sakinah.app.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.annotation.DrawableRes
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sakinah.app.R
import com.sakinah.app.data.preferences.QuranPreferencesRepository
import com.sakinah.app.data.quran.MushafFontCache
import com.sakinah.app.data.quran.QuranRepository
import com.sakinah.app.domain.model.AlarmPreferences
import com.sakinah.app.domain.model.AppLanguage
import com.sakinah.app.domain.model.MushafControlsMode
import com.sakinah.app.domain.model.MushafFontScale
import com.sakinah.app.domain.model.MushafLine
import com.sakinah.app.domain.model.MushafNavMode
import com.sakinah.app.domain.model.MushafTheme
import com.sakinah.app.domain.model.PrayerSchedule
import com.sakinah.app.domain.model.QcfLine
import com.sakinah.app.domain.model.QuranAyah
import com.sakinah.app.domain.model.QuranBookmark
import com.sakinah.app.domain.model.QuranCorpus
import com.sakinah.app.domain.model.QuranProgressState
import com.sakinah.app.domain.model.QuranSearchResult
import com.sakinah.app.domain.model.QuranSurah
import com.sakinah.app.data.quran.QuranAudioPlayer
import com.sakinah.app.data.quran.QuranAudioState
import com.sakinah.app.domain.model.QuranReciter
import com.sakinah.app.domain.model.QuranReciterCatalog
import com.sakinah.app.domain.model.QuranTextNormalizer
import com.sakinah.app.domain.model.TafsirBook
import com.sakinah.app.domain.model.TafsirLanguage
import com.sakinah.app.domain.model.UserSettings
import com.sakinah.app.ui.theme.AlarmLocalization
import com.sakinah.app.ui.theme.DimensionTokens
import com.sakinah.app.ui.theme.InterDisplayFontFamily
import com.sakinah.app.ui.theme.LocalAdaptiveMetrics
import com.sakinah.app.ui.theme.QuranLocalization
import com.sakinah.app.ui.theme.SakinahLocalization
import com.sakinah.app.ui.theme.SurahNamesFontFamily
import com.sakinah.app.ui.theme.UthmanicHafsFontFamily
import com.sakinah.app.ui.theme.adaptiveContentWidth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class QuranScreenMode {
    HOME,
    FAVORITES,
    RECITERS,
    MUSHAF
}

private data class MushafPalette(
    val bg: Color,
    val ink: Color,
    val mutedInk: Color,
    val highlight: Color,
    val barBg: Color,
    val barDivider: Color,
    val headerPillBg: Color
)

private fun mushafPaletteFor(theme: MushafTheme): MushafPalette = when (theme) {
    MushafTheme.DARK -> MushafPalette(
        bg = Color(0xFF0A0A0A),
        ink = Color(0xFFF5F5F5),
        mutedInk = Color(0xFFA8A8A8),
        highlight = Color.White.copy(alpha = 0.14f),
        barBg = Color(0xF50A0A0A),
        barDivider = Color(0xFF222222),
        headerPillBg = Color(0xFF151515)
    )
    MushafTheme.SEPIA -> MushafPalette(
        bg = Color(0xFFF4ECD8),
        ink = Color(0xFF1E1A15),
        mutedInk = Color(0xFF6B6052),
        highlight = Color(0x26000000),
        barBg = Color(0xF5EFE5CD),
        barDivider = Color(0xFFDCD0B4),
        headerPillBg = Color(0xFFE7DBC0)
    )
    MushafTheme.LIGHT -> MushafPalette(
        bg = Color(0xFFFAFAFA),
        ink = Color(0xFF111111),
        mutedInk = Color(0xFF666666),
        highlight = Color(0x1E000000),
        barBg = Color(0xF5F4F4F4),
        barDivider = Color(0xFFE2E2E2),
        headerPillBg = Color(0xFFECECEC)
    )
}

private val SheetSurface = Color(0xFF161616)
private val SheetCard = Color(0xFF1E1E1E)
private val SheetBorder = Color(0xFF2D2D2D)
private val SheetDivider = Color(0xFF262626)

private const val KHATMAH_COMPLETION_DUA =
    "اللَّهُمَّ ارْحَمْنِي بالقُرْآنِ، وَاجْعَلهُ لِي إِمَاماً وَنُوراً، وَهُدًى وَرَحْمَةً. اللَّهُمَّ ذَكِّرْنِي مِنْهُ مَا نَسِيتُ، وَعَلِّمْنِي مِنْهُ مَا جَهِلْتُ، وَارْزُقْنِي تِلاَوَتَهُ آنَاءَ اللَّيْلِ وَأَطْرَافَ النَّهَارِ، وَاجْعَلْهُ لِي حُجَّةً يَا رَبَّ العَالَمِينَ"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranPage(
    settings: UserSettings,
    schedule: PrayerSchedule? = null,
    todayDate: LocalDate,
    isNightTime: Boolean,
    isRaining: Boolean,
    onDistractionFreeChange: (Boolean) -> Unit,
    onEnsureMasterNotifications: () -> Unit = {},
    onUpdateAlarmPreferences: ((AlarmPreferences) -> AlarmPreferences) -> Unit = {},
    openMushafTrigger: Int = 0,
    openKhatmahTrigger: Int = 0,
    openRecitersTrigger: Int = 0,
    isActive: Boolean = true,
    resetToRootTrigger: Int = 0,
    returnOnSubPageBack: Boolean = false,
    onExitToPreviousTab: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val repository = remember(appContext) { QuranRepository(appContext) }
    val prefsRepo = remember(appContext) { QuranPreferencesRepository(appContext) }
    val scope = rememberCoroutineScope()

    val progress by prefsRepo.progressFlow.collectAsStateWithLifecycle(initialValue = QuranProgressState())
    var corpus by remember { mutableStateOf(QuranRepository.peekCachedCorpus()) }
    var screenMode by remember {
        mutableStateOf(
            when {
                openMushafTrigger > 0 && corpus != null -> QuranScreenMode.MUSHAF
                openRecitersTrigger > 0 && corpus != null -> QuranScreenMode.RECITERS
                else -> QuranScreenMode.HOME
            }
        )
    }
    var openedViaShortcut by remember {
        mutableStateOf((openMushafTrigger > 0 || openRecitersTrigger > 0) && returnOnSubPageBack)
    }
    var lastResetTrigger by remember { mutableIntStateOf(resetToRootTrigger) }
    var lastKhatmahTrigger by remember { mutableIntStateOf(openKhatmahTrigger) }
    var pendingKhatmahLaunch by remember { mutableStateOf(openKhatmahTrigger > 0) }
    var lastRecitersTrigger by remember { mutableIntStateOf(if (openRecitersTrigger > 0 && corpus != null) openRecitersTrigger else 0) }
    var openPageNumber by remember { mutableIntStateOf((progress.savedPositionPage ?: progress.lastPage).coerceIn(1, 604)) }
    var highlightAyahKey by remember { mutableStateOf<String?>(null) }
    var isKhatmahSession by remember { mutableStateOf(false) }
    var showKhatmahSheet by remember { mutableStateOf(false) }
    var showEndKhatmahDuaDialog by remember { mutableStateOf(false) }
    var showSearchSheet by remember { mutableStateOf(false) }

    if (resetToRootTrigger != lastResetTrigger) {
        lastResetTrigger = resetToRootTrigger
        if (resetToRootTrigger > 0) {
            openedViaShortcut = false
            highlightAyahKey = null
            isKhatmahSession = false
            screenMode = QuranScreenMode.HOME
        }
    }

    if (openRecitersTrigger != lastRecitersTrigger && openRecitersTrigger > 0 && corpus != null) {
        lastRecitersTrigger = openRecitersTrigger
        openedViaShortcut = returnOnSubPageBack
        screenMode = QuranScreenMode.RECITERS
    }

    fun exitSubScreen() {
        val shouldExitTab = openedViaShortcut
        openedViaShortcut = false
        highlightAyahKey = null
        isKhatmahSession = false
        screenMode = QuranScreenMode.HOME
        if (shouldExitTab) {
            onExitToPreviousTab()
        }
    }

    LaunchedEffect(resetToRootTrigger) {
        if (resetToRootTrigger > 0) {
            openedViaShortcut = false
            highlightAyahKey = null
            isKhatmahSession = false
            screenMode = QuranScreenMode.HOME
        }
    }

    BackHandler(enabled = isActive && screenMode != QuranScreenMode.HOME) {
        exitSubScreen()
    }

    LaunchedEffect(repository) {
        if (corpus == null) {
            corpus = repository.loadCorpus()
        }
    }

    LaunchedEffect(progress.lastPage) {
        MushafFontCache.prefetchWindow(appContext, progress.lastPage.coerceIn(1, 604), this)
    }

    LaunchedEffect(openMushafTrigger, corpus) {
        if (openMushafTrigger > 0 && corpus != null) {
            val savedSurah = progress.savedPositionSurah
            val savedAyah = progress.savedPositionAyah
            val targetPage = (progress.savedPositionPage ?: progress.lastPage).coerceIn(1, 604)
            MushafFontCache.prefetchWindow(appContext, targetPage, scope)
            openPageNumber = targetPage
            highlightAyahKey = if (savedSurah != null && savedAyah != null) "$savedSurah:$savedAyah" else null
            isKhatmahSession = false
            openedViaShortcut = returnOnSubPageBack
            screenMode = QuranScreenMode.MUSHAF
        }
    }

    if (openKhatmahTrigger != lastKhatmahTrigger) {
        lastKhatmahTrigger = openKhatmahTrigger
        if (openKhatmahTrigger > 0) {
            pendingKhatmahLaunch = true
        }
    }

    LaunchedEffect(openKhatmahTrigger, corpus) {
        if (openKhatmahTrigger > 0 && corpus != null) {
            val realProgress = runCatching { prefsRepo.progressFlow.first() }.getOrDefault(progress)
            if (realProgress.khatmahActive) {
                val targetPage = realProgress.firstUnreadKhatmahPage.coerceIn(1, 604)
                MushafFontCache.prefetchWindow(appContext, targetPage, scope)
                openPageNumber = targetPage
                highlightAyahKey = null
                isKhatmahSession = true
                showKhatmahSheet = false
                openedViaShortcut = returnOnSubPageBack
                screenMode = QuranScreenMode.MUSHAF
            } else {
                openedViaShortcut = false
                screenMode = QuranScreenMode.HOME
                showKhatmahSheet = true
            }
            pendingKhatmahLaunch = false
        }
    }

    LaunchedEffect(openRecitersTrigger, corpus) {
        if (openRecitersTrigger > 0 && corpus != null) {
            openedViaShortcut = returnOnSubPageBack
            screenMode = QuranScreenMode.RECITERS
        }
    }

    LaunchedEffect(screenMode, isActive) {
        onDistractionFreeChange(isActive && screenMode != QuranScreenMode.HOME)
    }

    DisposableEffect(Unit) {
        onDispose { onDistractionFreeChange(false) }
    }

    val loadedCorpus = corpus
    if (loadedCorpus == null || pendingKhatmahLaunch) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            CircularProgressIndicator(
                color = DimensionTokens.SnowWhite,
                strokeWidth = 2.dp,
                modifier = Modifier.size(28.dp)
            )
        }
        return
    }

    val selectedReciter = remember(progress.selectedReciterId) {
        QuranReciterCatalog.byId(progress.selectedReciterId)
    }
    val audioPlayer = remember(loadedCorpus) {
        QuranAudioPlayer(
            context = appContext,
            corpus = loadedCorpus,
            initialReciter = selectedReciter,
            initialSpeed = progress.playbackSpeed
        )
    }
    DisposableEffect(audioPlayer) {
        onDispose { audioPlayer.release() }
    }
    LaunchedEffect(audioPlayer, selectedReciter, progress.playbackSpeed) {
        audioPlayer.syncPreferences(selectedReciter, progress.playbackSpeed)
    }
    val audioState by audioPlayer.state.collectAsStateWithLifecycle()
    var showReciterPicker by remember { mutableStateOf(false) }

    val openMushafAtPage: (Int, String?, Boolean) -> Unit = { page, ayahKey, khatmahSession ->
        val safePage = page.coerceIn(1, 604)
        MushafFontCache.prefetchWindow(appContext, safePage, scope)
        openPageNumber = safePage
        highlightAyahKey = ayahKey
        isKhatmahSession = khatmahSession
        openedViaShortcut = false
        screenMode = QuranScreenMode.MUSHAF
        val firstAyah = loadedCorpus.ayahsForPage(safePage).firstOrNull()
        if (firstAyah != null) {
            scope.launch { prefsRepo.updateLastRead(firstAyah.surahNumber, firstAyah.numberInSurah, safePage) }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        when (screenMode) {
            QuranScreenMode.HOME -> {
                QuranHomeScreen(
                    corpus = loadedCorpus,
                    repository = repository,
                    progress = progress,
                    selectedReciter = selectedReciter,
                    isAudioActive = audioState.isActive,
                    settings = settings,
                    isRaining = isRaining,
                    onOpenMushafPage = { page -> openMushafAtPage(page, null, false) },
                    onOpenKhatmahWird = { page -> openMushafAtPage(page, null, true) },
                    onOpenAyah = { s, a ->
                        val pg = loadedCorpus.ayahsByKey["$s:$a"]?.page ?: loadedCorpus.surah(s)?.startPage ?: 1
                        openMushafAtPage(pg, "$s:$a", false)
                    },
                    onOpenFavorites = {
                        openedViaShortcut = false
                        screenMode = QuranScreenMode.FAVORITES
                    },
                    onOpenReciters = {
                        openedViaShortcut = false
                        screenMode = QuranScreenMode.RECITERS
                    },
                    onOpenNewKhatmah = { showKhatmahSheet = true },
                    onEndKhatmah = { showEndKhatmahDuaDialog = true },
                    modifier = Modifier.fillMaxSize()
                )
            }

            QuranScreenMode.FAVORITES -> {
                QuranFavoritesScreen(
                    corpus = loadedCorpus,
                    progress = progress,
                    settings = settings,
                    isRaining = isRaining,
                    onBack = ::exitSubScreen,
                    onOpenBookmark = { bm -> openMushafAtPage(bm.page, bm.key, false) },
                    onRemoveBookmark = { bm ->
                        scope.launch { prefsRepo.toggleBookmark(bm.surahNumber, bm.ayahNumber, bm.page) }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            QuranScreenMode.RECITERS -> {
                QuranRecitersScreen(
                    corpus = loadedCorpus,
                    selectedReciter = selectedReciter,
                    audioState = audioState,
                    settings = settings,
                    isRaining = isRaining,
                    onBack = ::exitSubScreen,
                    onSelectReciter = { reciter ->
                        scope.launch { prefsRepo.setSelectedReciter(reciter.id) }
                    },
                    onPlaySurah = { surahNum -> audioPlayer.playSurah(surahNum) },
                    onTogglePlayPause = { audioPlayer.togglePlayPause() },
                    onOpenInMushaf = { page, ayahKey -> openMushafAtPage(page, ayahKey, false) },
                    modifier = Modifier.fillMaxSize()
                )
            }

            QuranScreenMode.MUSHAF -> {
                FullPageMushafScreen(
                    corpus = loadedCorpus,
                    repository = repository,
                    prefsRepo = prefsRepo,
                    progress = progress,
                    selectedReciter = selectedReciter,
                    audioState = audioState,
                    initialPage = openPageNumber,
                    initialHighlightAyahKey = highlightAyahKey,
                    isKhatmahSession = isKhatmahSession,
                    isActive = isActive,
                    settings = settings,
                    actions = MushafActions(
                        onBack = ::exitSubScreen,
                        onEndKhatmah = {
                            scope.launch { prefsRepo.endKhatmah() }
                            exitSubScreen()
                        },
                        onOpenSearch = { showSearchSheet = true },
                        onOpenReciterPicker = { showReciterPicker = true },
                        onPlayAyah = { ayah -> audioPlayer.playAyah(ayah) },
                        onPreviousAyah = { audioPlayer.previousAyah() },
                        onTogglePlayPause = { audioPlayer.togglePlayPause() },
                        onNextAyah = { audioPlayer.nextAyah() },
                        onCycleSpeed = {
                            val nextSpeed = audioPlayer.nextSpeedValue()
                            scope.launch { prefsRepo.setPlaybackSpeed(nextSpeed) }
                        },
                        onCycleRepeat = { audioPlayer.cycleRepeatMode() },
                        onStopAudio = { audioPlayer.stop() }
                    ),
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Persistent slim monochrome mini-player when listening outside the Mushaf
        if (screenMode != QuranScreenMode.MUSHAF && audioState.isActive) {
            QuranMiniPlayerBar(
                corpus = loadedCorpus,
                audioState = audioState,
                settings = settings,
                showOpenMushafAction = true,
                onOpenReciterPicker = { showReciterPicker = true },
                onOpenInMushaf = { page, ayahKey -> openMushafAtPage(page, ayahKey, false) },
                onPrevious = { audioPlayer.previousAyah() },
                onTogglePlayPause = { audioPlayer.togglePlayPause() },
                onNext = { audioPlayer.nextAyah() },
                onCycleSpeed = {
                    val nextSpeed = audioPlayer.nextSpeedValue()
                    scope.launch { prefsRepo.setPlaybackSpeed(nextSpeed) }
                },
                onCycleRepeat = { audioPlayer.cycleRepeatMode() },
                onClose = { audioPlayer.stop() },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 18.dp, end = 18.dp, bottom = 92.dp)
            )
        }
    }

    if (showReciterPicker) {
        ReciterPickerSheet(
            selectedReciterId = selectedReciter.id,
            settings = settings,
            onSelectReciter = { reciter ->
                scope.launch { prefsRepo.setSelectedReciter(reciter.id) }
            },
            onDismiss = { showReciterPicker = false }
        )
    }

    if (showKhatmahSheet) {
        NewKhatmahSheet(
            progress = progress,
            todayDate = todayDate,
            settings = settings,
            schedule = schedule,
            onDismiss = { showKhatmahSheet = false },
            onEnsureMasterNotifications = onEnsureMasterNotifications,
            onUpdateAlarmPreferences = onUpdateAlarmPreferences,
            onStartKhatmah = { startPage, durationDays, startDate ->
                showKhatmahSheet = false
                scope.launch {
                    prefsRepo.startKhatmah(
                        startPage = startPage,
                        durationDays = durationDays,
                        startDateIso = startDate.toString()
                    )
                }
            }
        )
    }

    if (showEndKhatmahDuaDialog) {
        val isArUi = settings.language == AppLanguage.ARABIC
        Dialog(onDismissRequest = { showEndKhatmahDuaDialog = false }) {
            val dialogShape = RoundedCornerShape(22.dp)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(dialogShape)
                    .background(SheetCard)
                    .border(1.dp, SheetBorder, dialogShape)
                    .padding(horizontal = 22.dp, vertical = 22.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(DimensionTokens.RadiusPill))
                        .background(Color.White.copy(alpha = 0.09f))
                        .border(1.dp, DimensionTokens.HairlineBorder, RoundedCornerShape(DimensionTokens.RadiusPill))
                ) {
                    Icon(
                        painter = painterResource(id = SakinahIcons.Trash),
                        contentDescription = null,
                        tint = DimensionTokens.SnowWhite,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isArUi) "إنهاء الختمة؟" else "End Khatmah?",
                        color = DimensionTokens.SnowWhite,
                        fontFamily = InterDisplayFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (isArUi) {
                            "هل أنت متأكد من رغبتك في إنهاء الختمة الحالية وحذفها؟ سيتم مسح تقدمك الحالي."
                        } else {
                            "Are you sure you want to end and remove your current Khatmah? Your progress will be cleared."
                        },
                        color = DimensionTokens.Ash,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.Center
                    )
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(DimensionTokens.SnowWhite)
                            .clickable {
                                showEndKhatmahDuaDialog = false
                                scope.launch { prefsRepo.endKhatmah() }
                            }
                            .padding(vertical = 13.dp)
                    ) {
                        Text(
                            text = if (isArUi) "إنهاء الختمة" else "End Khatmah",
                            color = DimensionTokens.Graphite,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, DimensionTokens.HairlineBorder, RoundedCornerShape(14.dp))
                            .clickable { showEndKhatmahDuaDialog = false }
                            .padding(vertical = 13.dp)
                    ) {
                        Text(
                            text = if (isArUi) "إلغاء" else "Cancel",
                            color = DimensionTokens.SnowWhite,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }

    if (showSearchSheet) {
        QuranSearchSheet(
            corpus = loadedCorpus,
            repository = repository,
            settings = settings,
            onDismiss = { showSearchSheet = false },
            onSelectPage = { page ->
                showSearchSheet = false
                openMushafAtPage(page, null, screenMode == QuranScreenMode.MUSHAF && isKhatmahSession)
            },
            onSelectAyah = { surahNum, ayahNum ->
                showSearchSheet = false
                val targetAyah = loadedCorpus.ayahsForSurah(surahNum).firstOrNull { it.numberInSurah == ayahNum }
                val page = targetAyah?.page ?: loadedCorpus.surah(surahNum)?.startPage ?: 1
                openMushafAtPage(page, "$surahNum:$ayahNum", screenMode == QuranScreenMode.MUSHAF && isKhatmahSession)
            }
        )
    }
}

@Composable
private fun QuranHomeScreen(
    corpus: QuranCorpus,
    repository: QuranRepository,
    progress: QuranProgressState,
    selectedReciter: QuranReciter,
    isAudioActive: Boolean,
    settings: UserSettings,
    isRaining: Boolean,
    onOpenMushafPage: (Int) -> Unit,
    onOpenKhatmahWird: (Int) -> Unit,
    onOpenAyah: (Int, Int) -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenReciters: () -> Unit,
    onOpenNewKhatmah: () -> Unit,
    onEndKhatmah: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = settings.language
    val arNums = settings.useArabicNumerals
    val appStrings = SakinahLocalization.strings(lang)
    val strings = QuranLocalization.strings(lang)
    val lastSurah = corpus.surah(progress.lastSurah) ?: corpus.surahs.first()
    var showKhatmahMenu by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var searchResult by remember { mutableStateOf(QuranSearchResult()) }

    LaunchedEffect(searchQuery) {
        if (searchQuery.isBlank()) {
            searchResult = QuranSearchResult()
        } else {
            delay(100)
            searchResult = repository.searchOffline(searchQuery)
        }
    }

    val isSearching = searchQuery.isNotBlank()
    val metrics = LocalAdaptiveMetrics.current

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
    LazyColumn(
        contentPadding = PaddingValues(
            top = if (metrics.isCompactHeight) 16.dp else 24.dp,
            bottom = if (isAudioActive) 200.dp else 112.dp,
            start = metrics.horizontalPadding,
            end = metrics.horizontalPadding
        ),
        verticalArrangement = Arrangement.Top,
        modifier = Modifier
            .adaptiveContentWidth(metrics.contentMaxWidth)
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        item(key = "quran_top_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
            ) {
                Text(
                    text = appStrings.appName,
                    color = DimensionTokens.Ash,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = appStrings.tabQuran,
                    color = DimensionTokens.SnowWhite,
                    fontFamily = InterDisplayFontFamily,
                    fontSize = metrics.pageTitleSp,
                    lineHeight = metrics.pageTitleSp * 1.06f,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.sp
                )
            }
        }

        // Inline frosted monochrome search bar matching Athkar
        item(key = "quran_home_search_bar") {
            val searchShape = RoundedCornerShape(DimensionTokens.RadiusUi)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
                    .clip(searchShape)
                    .background(DimensionTokens.Graphite.copy(alpha = 0.56f))
                    .border(1.dp, DimensionTokens.HairlineBorder, searchShape)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Icon(
                    painter = painterResource(id = SakinahIcons.MagnifyingGlass),
                    contentDescription = null,
                    tint = DimensionTokens.Ash,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = strings.quranSearchPlaceholder,
                            color = DimensionTokens.Slate,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        cursorBrush = SolidColor(DimensionTokens.SnowWhite),
                        textStyle = TextStyle(
                            color = DimensionTokens.SnowWhite,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        painter = painterResource(id = SakinahIcons.Close),
                        contentDescription = null,
                        tint = DimensionTokens.Ash,
                        modifier = Modifier
                            .size(17.dp)
                            .clickable { searchQuery = "" }
                    )
                }
            }
        }

        if (isSearching) {
            if (searchResult.directAyahJump != null || searchResult.directPageJump != null) {
                item(key = "search_direct_jumps") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp)
                    ) {
                        searchResult.directAyahJump?.let { (s, a) ->
                            QuickPill(
                                label = SakinahLocalization.digits(strings.quranJumpToAyah(s, a), lang, arNums),
                                selected = true,
                                onClick = { onOpenAyah(s, a) }
                            )
                        }
                        searchResult.directPageJump?.let { p ->
                            QuickPill(
                                label = SakinahLocalization.digits(strings.quranJumpToPage(p), lang, arNums),
                                selected = searchResult.directAyahJump == null,
                                onClick = { onOpenMushafPage(p) }
                            )
                        }
                    }
                }
            }

            if (searchResult.matchingSurahs.isNotEmpty()) {
                item(key = "search_surahs_card") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 16.dp)
                    ) {
                        SectionEyebrow(strings.quranSurahsSection)
                        SakinahGlassCard(isRaining = isRaining, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                searchResult.matchingSurahs.forEachIndexed { idx, surah ->
                                    BasicSurahRow(
                                        surah = surah,
                                        lang = lang,
                                        arNums = arNums,
                                        onClick = { onOpenMushafPage(surah.startPage) }
                                    )
                                    if (idx < searchResult.matchingSurahs.lastIndex) {
                                        HorizontalDivider(thickness = 1.dp, color = DimensionTokens.HairlineDivider)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (searchResult.matchingAyahs.isNotEmpty()) {
                item(key = "search_ayahs_card") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 16.dp)
                    ) {
                        SakinahGlassCard(isRaining = isRaining, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                searchResult.matchingAyahs.forEachIndexed { idx, ayah ->
                                    val s = corpus.surah(ayah.surahNumber)
                                    val sName = if (lang == AppLanguage.ARABIC) s?.basicArabicName else s?.englishName
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenAyah(ayah.surahNumber, ayah.numberInSurah) }
                                            .padding(vertical = 10.dp)
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = sName.orEmpty(),
                                                color = DimensionTokens.Bone,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Text(
                                                text = SakinahLocalization.digits("${ayah.surahNumber}:${ayah.numberInSurah}", lang, arNums),
                                                color = DimensionTokens.Ash,
                                                fontSize = 11.5.sp
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            Text(
                                                text = ayah.arabicText,
                                                color = DimensionTokens.SnowWhite,
                                                fontFamily = UthmanicHafsFontFamily,
                                                fontSize = 18.sp,
                                                lineHeight = 30.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                    if (idx < searchResult.matchingAyahs.lastIndex) {
                                        HorizontalDivider(thickness = 1.dp, color = DimensionTokens.HairlineDivider)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (searchResult.matchingSurahs.isEmpty() &&
                searchResult.matchingAyahs.isEmpty() &&
                searchResult.directPageJump == null &&
                searchResult.directAyahJump == null
            ) {
                item(key = "search_empty") {
                    Box(modifier = Modifier.padding(top = 16.dp)) {
                        SakinahGlassCard(isRaining = isRaining, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = strings.quranNoResults,
                                color = DimensionTokens.Ash,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 18.dp)
                            )
                        }
                    }
                }
            }
        } else {
        // 1. Continue Reading (shown only when a bookmark / reading position is saved)
        val savedSurahNum = progress.savedPositionSurah
        val savedAyahNum = progress.savedPositionAyah
        val savedPageNum = progress.savedPositionPage
        val savedSurah = savedSurahNum?.let { corpus.surah(it) }
        if (savedSurahNum != null && savedAyahNum != null && savedPageNum != null && savedSurah != null) {
            item(key = "section_continue") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 18.dp)
                ) {
                    SectionEyebrow(strings.quranContinueReading)
                    SakinahGlassCard(isRaining = isRaining, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenAyah(savedSurahNum, savedAyahNum) }
                                .padding(vertical = 2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                MonochromeIconBadge(SakinahIcons.BookmarkSimpleFill)
                                Column {
                                    Text(
                                        text = strings.quranReturnToMushaf,
                                        color = DimensionTokens.SnowWhite,
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = strings.quranContinueFromSavedAyah,
                                        color = DimensionTokens.Ash,
                                        fontSize = 12.5.sp
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = SakinahLocalization.digits(
                                        "$savedSurahNum:$savedAyahNum",
                                        lang,
                                        arNums
                                    ),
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
            }
        }

        // 2. Saved -> Favorite Verses
        item(key = "section_saved") {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 18.dp)
            ) {
                SectionEyebrow(strings.quranSavedSection)
                SakinahGlassCard(isRaining = isRaining, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenFavorites)
                            .padding(vertical = 2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            MonochromeIconBadge(SakinahIcons.Heart)
                            Column {
                                Text(
                                    text = strings.quranFavoriteVerses,
                                    color = DimensionTokens.SnowWhite,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = strings.quranReviewSavedSub,
                                    color = DimensionTokens.Ash,
                                    fontSize = 12.5.sp
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = SakinahLocalization.digits(progress.bookmarks.size.toString(), lang, arNums),
                                color = DimensionTokens.Ash,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium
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
        }

        // 2b. Audio -> Reciters
        item(key = "section_reciters") {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 18.dp)
            ) {
                SectionEyebrow(strings.quranAudioSection)
                SakinahGlassCard(isRaining = isRaining, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenReciters)
                            .padding(vertical = 2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            MonochromeIconBadge(SakinahIcons.Headphones)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.quranRecitersTitle,
                                    color = DimensionTokens.SnowWhite,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = selectedReciter.displayName(lang),
                                    color = DimensionTokens.Ash,
                                    fontSize = 12.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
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

        // 3. Quick Access — single floating frosted bar with thin vertical hairlines (no icons/clutter)
        item(key = "section_quick_access") {
            val barShape = RoundedCornerShape(DimensionTokens.RadiusCard)
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 18.dp)
            ) {
                SectionEyebrow(strings.quranQuickAccessSection)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(barShape)
                        .background(DimensionTokens.GlassCardBase)
                        .background(DimensionTokens.GlassCardFrosted)
                        .border(1.dp, DimensionTokens.HairlineBorder, barShape)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    QuickAccessTextSegment(
                        label = strings.quranShortcutKahf,
                        onClick = { onOpenMushafPage(corpus.surah(18)?.startPage ?: 293) },
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(20.dp)
                            .background(DimensionTokens.HairlineDivider)
                    )
                    QuickAccessTextSegment(
                        label = strings.quranShortcutMulk,
                        onClick = { onOpenMushafPage(corpus.surah(67)?.startPage ?: 562) },
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(20.dp)
                            .background(DimensionTokens.HairlineDivider)
                    )
                    QuickAccessTextSegment(
                        label = strings.quranShortcutBaqarah,
                        onClick = { onOpenMushafPage(corpus.surah(2)?.startPage ?: 2) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. Khatmah
        item(key = "section_khatmah") {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 18.dp)
            ) {
                SectionEyebrow(strings.quranKhatmahSection)
                SakinahGlassCard(isRaining = isRaining, modifier = Modifier.fillMaxWidth()) {
                    if (!progress.khatmahActive) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenNewKhatmah)
                                .padding(vertical = 2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                MonochromeIconBadge(SakinahIcons.CheckCircle)
                                Column {
                                    Text(
                                        text = strings.quranStartKhatmahTitle,
                                        color = DimensionTokens.SnowWhite,
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = strings.quranStartKhatmahSub,
                                        color = DimensionTokens.Ash,
                                        fontSize = 12.5.sp,
                                        lineHeight = 18.sp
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
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = strings.quranTodaysWird,
                                    color = DimensionTokens.SnowWhite,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Box {
                                    Icon(
                                        painter = painterResource(id = SakinahIcons.DotsThreeVertical),
                                        contentDescription = null,
                                        tint = DimensionTokens.Bone,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clickable { showKhatmahMenu = true }
                                    )
                                    DropdownMenu(
                                        expanded = showKhatmahMenu,
                                        onDismissRequest = { showKhatmahMenu = false },
                                        containerColor = SheetCard
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(strings.quranEditKhatmah, color = DimensionTokens.SnowWhite) },
                                            onClick = {
                                                showKhatmahMenu = false
                                                onOpenNewKhatmah()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(strings.quranEndKhatmah, color = DimensionTokens.Ash) },
                                            onClick = {
                                                showKhatmahMenu = false
                                                onEndKhatmah()
                                            }
                                        )
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = strings.quranPagesLabel,
                                        color = DimensionTokens.Ash,
                                        fontSize = 12.5.sp
                                    )
                                    Text(
                                        text = SakinahLocalization.digits(
                                            "${progress.todayWirdStartPage}–${progress.todayWirdEndPage}",
                                            lang,
                                            arNums
                                        ),
                                        color = DimensionTokens.SnowWhite,
                                        fontFamily = InterDisplayFontFamily,
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                val goalReached = progress.isTodayWirdGoalReached
                                val badgeShape = RoundedCornerShape(DimensionTokens.RadiusPill)
                                Box(
                                    modifier = Modifier
                                        .clip(badgeShape)
                                        .background(if (goalReached) DimensionTokens.SnowWhite else Color.White.copy(alpha = 0.09f))
                                        .border(
                                            1.dp,
                                            if (goalReached) DimensionTokens.SnowWhite else DimensionTokens.HairlineBorder,
                                            badgeShape
                                        )
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = SakinahLocalization.digits(
                                            when {
                                                goalReached -> if (lang == AppLanguage.ARABIC) "اكتمل ورد اليوم" else "Goal reached"
                                                else -> if (lang == AppLanguage.ARABIC) {
                                                    "${progress.todayWirdCompletedCount}/${progress.todayWirdTotalPages} اليوم"
                                                } else {
                                                    "${progress.todayWirdCompletedCount}/${progress.todayWirdTotalPages} today"
                                                }
                                            },
                                            lang,
                                            arNums
                                        ),
                                        color = if (goalReached) DimensionTokens.Graphite else DimensionTokens.Bone,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            // Days left + Ahead / Behind pace & pages needed to return to daily target
                            val isArUi = lang == AppLanguage.ARABIC
                            val daysLeft = progress.khatmahDaysLeft
                            val daysLeftLabel = when {
                                daysLeft <= 0 -> if (isArUi) "اليوم الأخير" else "Final day"
                                daysLeft == 1 -> if (isArUi) "متبقي يوم واحد" else "1 day left"
                                else -> if (isArUi) "متبقي $daysLeft يوماً" else "$daysLeft days left"
                            }
                            val paceLabel = when {
                                progress.khatmahPagesAhead > 0 -> {
                                    val n = progress.khatmahPagesAhead
                                    if (isArUi) "متقدم بـ $n صفحة عن الهدف" else "Ahead by $n ${if (n == 1) "page" else "pages"}"
                                }
                                progress.khatmahPagesBehindPrior > 0 -> {
                                    val behind = progress.khatmahPagesBehindPrior
                                    val toTarget = progress.khatmahPagesToDailyTarget
                                    if (isArUi) {
                                        "متأخر بـ $behind صفحة · متبقي $toTarget للعودة للهدف"
                                    } else {
                                        "Behind by $behind · $toTarget ${if (toTarget == 1) "page" else "pages"} to target"
                                    }
                                }
                                progress.khatmahPagesToDailyTarget == 0 -> {
                                    if (isArUi) "على المسار اليومي" else "On target"
                                }
                                else -> {
                                    val toTarget = progress.khatmahPagesToDailyTarget
                                    if (isArUi) {
                                        "متبقي $toTarget صفحة للوصول لورد اليوم"
                                    } else {
                                        "$toTarget ${if (toTarget == 1) "page" else "pages"} to today's target"
                                    }
                                }
                            }
                            Text(
                                text = SakinahLocalization.digits("$daysLeftLabel · $paceLabel", lang, arNums),
                                color = DimensionTokens.Ash,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )

                            val resumeWirdPage = progress.firstUnreadKhatmahPage.coerceIn(progress.todayWirdStartPage, 604)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(DimensionTokens.SnowWhite)
                                    .clickable { onOpenKhatmahWird(resumeWirdPage) }
                                    .padding(vertical = 13.dp)
                            ) {
                                Text(
                                    text = when {
                                        progress.isTodayWirdGoalReached -> if (isArUi) "متابعة القراءة" else "Read More"
                                        progress.todayWirdCompletedCount > 0 -> if (isArUi) "متابعة الورد" else "Continue Wird"
                                        else -> strings.quranStartWirdCta
                                    },
                                    color = DimensionTokens.Graphite,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = strings.quranKhatmahProgressLabel,
                                        color = DimensionTokens.Ash,
                                        fontSize = 12.5.sp
                                    )
                                    Text(
                                        text = SakinahLocalization.digits(
                                            "${progress.khatmahCompletedPages.size} / 604",
                                            lang,
                                            arNums
                                        ),
                                        color = DimensionTokens.Bone,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(DimensionTokens.RadiusPill))
                                        .background(Color.White.copy(alpha = 0.14f))
                                ) {
                                    val fraction = (progress.khatmahCompletedPages.size / 604f).coerceIn(0f, 1f)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(fraction = if (fraction > 0f) fraction.coerceAtLeast(0.02f) else 0f)
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(DimensionTokens.RadiusPill))
                                            .background(DimensionTokens.SnowWhite)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Surahs (Lazily virtualized grouped frosted-glass card — composes only visible rows)
        item(key = "section_surahs_label") {
            Box(modifier = Modifier.padding(top = 18.dp, bottom = 10.dp)) {
                SectionEyebrow(strings.quranSurahsSection)
            }
        }

        itemsIndexed(
            items = corpus.surahs,
            key = { _, surah -> "surah_${surah.number}" }
        ) { idx, surah ->
            val isFirst = idx == 0
            val isLast = idx == corpus.surahs.lastIndex
            val radius = DimensionTokens.RadiusCard
            val rowShape = RoundedCornerShape(
                topStart = if (isFirst) radius else 0.dp,
                topEnd = if (isFirst) radius else 0.dp,
                bottomStart = if (isLast) radius else 0.dp,
                bottomEnd = if (isLast) radius else 0.dp
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(rowShape)
                    .background(DimensionTokens.GlassCardBase)
                    .background(DimensionTokens.GlassCardFrosted)
                    .drawWithContent {
                        drawContent()
                        val strokePx = 1.dp.toPx()
                        val half = strokePx / 2f
                        val rPx = radius.toPx()
                        val borderColor = DimensionTokens.HairlineBorder
                        clipRect {
                            when {
                                isFirst && isLast -> drawRoundRect(
                                    color = borderColor,
                                    topLeft = Offset(half, half),
                                    size = Size(size.width - strokePx, size.height - strokePx),
                                    cornerRadius = CornerRadius(rPx, rPx),
                                    style = Stroke(strokePx)
                                )
                                isFirst -> drawRoundRect(
                                    color = borderColor,
                                    topLeft = Offset(half, half),
                                    size = Size(size.width - strokePx, size.height + rPx),
                                    cornerRadius = CornerRadius(rPx, rPx),
                                    style = Stroke(strokePx)
                                )
                                isLast -> drawRoundRect(
                                    color = borderColor,
                                    topLeft = Offset(half, -rPx),
                                    size = Size(size.width - strokePx, size.height + rPx - half),
                                    cornerRadius = CornerRadius(rPx, rPx),
                                    style = Stroke(strokePx)
                                )
                                else -> {
                                    drawLine(
                                        color = borderColor,
                                        start = Offset(half, 0f),
                                        end = Offset(half, size.height),
                                        strokeWidth = strokePx
                                    )
                                    drawLine(
                                        color = borderColor,
                                        start = Offset(size.width - half, 0f),
                                        end = Offset(size.width - half, size.height),
                                        strokeWidth = strokePx
                                    )
                                }
                            }
                        }
                    }
                    .padding(
                        start = 22.dp,
                        end = 22.dp,
                        top = if (isFirst) 12.dp else 0.dp,
                        bottom = if (isLast) 12.dp else 0.dp
                    )
            ) {
                BasicSurahRow(
                    surah = surah,
                    lang = lang,
                    arNums = arNums,
                    onClick = { onOpenMushafPage(surah.startPage) }
                )
                if (!isLast) {
                    HorizontalDivider(thickness = 1.dp, color = DimensionTokens.HairlineDivider)
                }
            }
        }
        }
    }
    }
}

@Composable
private fun QuranFavoritesScreen(
    corpus: QuranCorpus,
    progress: QuranProgressState,
    settings: UserSettings,
    isRaining: Boolean,
    onBack: () -> Unit,
    onOpenBookmark: (QuranBookmark) -> Unit,
    onRemoveBookmark: (QuranBookmark) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = settings.language
    val arNums = settings.useArabicNumerals
    val strings = QuranLocalization.strings(lang)
    val metrics = LocalAdaptiveMetrics.current

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
    LazyColumn(
        contentPadding = PaddingValues(
            top = if (metrics.isCompactHeight) 16.dp else 24.dp,
            bottom = 24.dp,
            start = metrics.horizontalPadding,
            end = metrics.horizontalPadding
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .adaptiveContentWidth(metrics.contentMaxWidth)
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        item(key = "fav_header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(DimensionTokens.GlassCardBase)
                        .border(1.dp, DimensionTokens.HairlineBorder, CircleShape)
                        .clickable(onClick = onBack)
                ) {
                    Icon(
                        painter = painterResource(id = SakinahIcons.CaretLeft),
                        contentDescription = null,
                        tint = DimensionTokens.SnowWhite,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = strings.quranFavoriteVerses,
                    color = DimensionTokens.SnowWhite,
                    fontFamily = InterDisplayFontFamily,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.sp
                )
            }
        }

        if (progress.bookmarks.isEmpty()) {
            item(key = "fav_empty") {
                SakinahGlassCard(isRaining = isRaining, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 26.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = SakinahIcons.Heart),
                            contentDescription = null,
                            tint = DimensionTokens.Ash,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = strings.quranNoBookmarks,
                            color = DimensionTokens.SnowWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.quranNoBookmarksSub,
                            color = DimensionTokens.Ash,
                            fontSize = 12.5.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            itemsIndexed(
                items = progress.bookmarks,
                key = { _, bm -> bm.key }
            ) { _, bm ->
                val surah = corpus.surah(bm.surahNumber)
                val ayah = corpus.ayahsForSurah(bm.surahNumber).firstOrNull { it.numberInSurah == bm.ayahNumber }
                val surahBasic = if (lang == AppLanguage.ARABIC) surah?.basicArabicName else surah?.englishName
                SakinahGlassCard(isRaining = isRaining, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenBookmark(bm) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = SakinahLocalization.digits(
                                    "$surahBasic · ${bm.surahNumber}:${bm.ayahNumber} · ${strings.quranPageNumber(bm.page)}",
                                    lang,
                                    arNums
                                ),
                                color = DimensionTokens.Bone,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Icon(
                                painter = painterResource(id = SakinahIcons.Trash),
                                contentDescription = null,
                                tint = DimensionTokens.Ash,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { onRemoveBookmark(bm) }
                            )
                        }
                        if (ayah != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = QuranTextNormalizer.formatUthmaniAyahForFont(ayah.arabicText, ayah.numberInSurah),
                                    color = DimensionTokens.SnowWhite,
                                    fontFamily = UthmanicHafsFontFamily,
                                    fontSize = 20.sp,
                                    lineHeight = 34.sp,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

/**
 * Real Printed 15-Line King Fahd Madani Mushaf Reader on a plain background (Dark / Sepia / Light).
 * Supports Horizontal & Vertical navigation, Keep Screen On, Haptic Page Turn, and full Mushaf Settings.
 */
private class MushafActions(
    val onBack: () -> Unit,
    val onEndKhatmah: () -> Unit,
    val onOpenSearch: () -> Unit,
    val onOpenReciterPicker: () -> Unit,
    val onPlayAyah: (QuranAyah) -> Unit,
    val onPreviousAyah: () -> Unit,
    val onTogglePlayPause: () -> Unit,
    val onNextAyah: () -> Unit,
    val onCycleSpeed: () -> Unit,
    val onCycleRepeat: () -> Unit,
    val onStopAudio: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FullPageMushafScreen(
    corpus: QuranCorpus,
    repository: QuranRepository,
    prefsRepo: QuranPreferencesRepository,
    progress: QuranProgressState,
    selectedReciter: QuranReciter,
    audioState: QuranAudioState,
    initialPage: Int,
    initialHighlightAyahKey: String?,
    isKhatmahSession: Boolean,
    isActive: Boolean,
    settings: UserSettings,
    actions: MushafActions,
    modifier: Modifier = Modifier
) {
    val onBack = actions.onBack
    val onEndKhatmah = actions.onEndKhatmah
    val onOpenSearch = actions.onOpenSearch
    val onOpenReciterPicker = actions.onOpenReciterPicker
    val onPlayAyah = actions.onPlayAyah
    val onPreviousAyah = actions.onPreviousAyah
    val onTogglePlayPause = actions.onTogglePlayPause
    val onNextAyah = actions.onNextAyah
    val onCycleSpeed = actions.onCycleSpeed
    val onCycleRepeat = actions.onCycleRepeat
    val onStopAudio = actions.onStopAudio
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val lang = settings.language
    val arNums = settings.useArabicNumerals
    val strings = QuranLocalization.strings(lang)
    val palette = mushafPaletteFor(progress.mushafTheme)

    // Keep Screen On flag
    DisposableEffect(context, progress.keepScreenOn) {
        val activity = context.findActivity()
        if (progress.keepScreenOn) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val pagerState = rememberPagerState(
        initialPage = (initialPage - 1).coerceIn(0, 603),
        pageCount = { 604 }
    )
    val verticalListState = rememberLazyListState(initialFirstVisibleItemIndex = (initialPage - 1).coerceIn(0, 603))

    LaunchedEffect(initialPage, progress.navMode) {
        val wanted = (initialPage - 1).coerceIn(0, 603)
        if (progress.navMode == MushafNavMode.HORIZONTAL) {
            if (pagerState.currentPage != wanted) pagerState.scrollToPage(wanted)
        } else {
            verticalListState.scrollToItem(wanted)
        }
    }

    val currentPage = if (progress.navMode == MushafNavMode.HORIZONTAL) {
        pagerState.currentPage + 1
    } else {
        (verticalListState.firstVisibleItemIndex + 1).coerceIn(1, 604)
    }

    var lastTrackedPage by remember { mutableIntStateOf(currentPage) }
    var chromeTappedVisible by remember { mutableStateOf(true) }
    val chromeVisible = progress.controlsMode == MushafControlsMode.ALWAYS_VISIBLE || chromeTappedVisible
    var selectedAyah by remember { mutableStateOf<QuranAyah?>(null) }
    BackHandler(enabled = isActive && selectedAyah != null) {
        selectedAyah = null
    }
    var highlightedAyahKey by remember(initialHighlightAyahKey) { mutableStateOf(initialHighlightAyahKey) }
    var tafsirAyah by remember { mutableStateOf<QuranAyah?>(null) }
    var showIndexSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showKhatmahGoalDialog by remember { mutableStateOf(false) }
    var khatmahGoalPromptedForEnd by remember { mutableIntStateOf(-1) }
    var toastMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(1700)
            toastMessage = null
        }
    }

    LaunchedEffect(currentPage) {
        if (currentPage != lastTrackedPage) {
            val prevPage = lastTrackedPage
            if (progress.hapticPageTurn) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            if (progress.khatmahActive && isKhatmahSession && currentPage > prevPage && prevPage >= progress.khatmahStartPage) {
                val wirdEnd = progress.todayWirdEndPage
                val wasGoalReached = progress.isTodayWirdGoalReached
                prefsRepo.markPageRead(prevPage, fillFromAnchor = false)
                if (!wasGoalReached && prevPage == wirdEnd && khatmahGoalPromptedForEnd != wirdEnd) {
                    khatmahGoalPromptedForEnd = wirdEnd
                    showKhatmahGoalDialog = true
                }
            }
            lastTrackedPage = currentPage
            highlightedAyahKey = null
        }
        selectedAyah = null
        val first = corpus.ayahsForPage(currentPage).firstOrNull()
        if (first != null) {
            prefsRepo.updateLastRead(first.surahNumber, first.numberInSurah, currentPage)
        }
    }

    val pageAyahs = remember(currentPage) { corpus.ayahsForPage(currentPage) }
    val firstAyah = pageAyahs.firstOrNull()
    val firstSurah = firstAyah?.let { corpus.surah(it.surahNumber) } ?: corpus.surahs.first()

    val jumpToPage: (Int) -> Unit = { p ->
        val idx = (p - 1).coerceIn(0, 603)
        scope.launch {
            if (progress.navMode == MushafNavMode.HORIZONTAL) {
                pagerState.scrollToPage(idx)
            } else {
                verticalListState.scrollToItem(idx)
            }
        }
    }

    // Automatically turn the Mushaf page when active recitation advances onto a new page
    LaunchedEffect(audioState.currentAyah?.page, audioState.isActive) {
        val recitedPage = audioState.currentAyah?.page ?: return@LaunchedEffect
        if (audioState.isActive && recitedPage in 1..604 && recitedPage != currentPage) {
            val idx = (recitedPage - 1).coerceIn(0, 603)
            if (progress.navMode == MushafNavMode.HORIZONTAL) {
                pagerState.animateScrollToPage(idx)
            } else {
                verticalListState.animateScrollToItem(idx)
            }
        }
    }

    val effectiveHighlightKey = selectedAyah?.key
        ?: highlightedAyahKey
        ?: if (audioState.isActive) audioState.currentAyah?.key else null

    val handleHoldAyah: (QuranAyah) -> Unit = { ayah ->
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        highlightedAyahKey = null
        selectedAyah = ayah
    }
    val handleTapCanvas: () -> Unit = {
        if (selectedAyah != null) {
            selectedAyah = null
        } else if (highlightedAyahKey != null) {
            highlightedAyahKey = null
        } else if (progress.controlsMode == MushafControlsMode.ON_TAP) {
            chromeTappedVisible = !chromeTappedVisible
        }
    }

    val screenConfig = LocalConfiguration.current
    val isMushafLandscapeOrShort = screenConfig.screenWidthDp > screenConfig.screenHeightDp || screenConfig.screenHeightDp < 520

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
    ) {
        if (progress.navMode == MushafNavMode.HORIZONTAL) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                HorizontalPager(
                    state = pagerState,
                    reverseLayout = false,
                    beyondViewportPageCount = 1,
                    modifier = Modifier.fillMaxSize()
                ) { pageIdx ->
                    val pNum = pageIdx + 1
                    RealMadaniMushafPage(
                        corpus = corpus,
                        pageNumber = pNum,
                        fontScale = progress.fontScale,
                        palette = palette,
                        selectedAyahKey = if (pNum == currentPage) effectiveHighlightKey else null,
                        lang = lang,
                        arNums = arNums,
                        chromeVisible = chromeVisible,
                        audioBarActive = audioState.isActive,
                        isLandscapeOrShort = isMushafLandscapeOrShort,
                        allowInternalScroll = true,
                        onTapAyah = handleHoldAyah,
                        onTapEmpty = handleTapCanvas,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val pageHeight = maxHeight
                LazyColumn(
                    state = verticalListState,
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(count = 604, key = { it + 1 }) { pageIdx ->
                        val pNum = pageIdx + 1
                        RealMadaniMushafPage(
                            corpus = corpus,
                            pageNumber = pNum,
                            fontScale = progress.fontScale,
                            palette = palette,
                            selectedAyahKey = effectiveHighlightKey,
                            lang = lang,
                            arNums = arNums,
                            chromeVisible = chromeVisible,
                            audioBarActive = audioState.isActive,
                            isLandscapeOrShort = isMushafLandscapeOrShort,
                            allowInternalScroll = false,
                            onTapAyah = handleHoldAyah,
                            onTapEmpty = handleTapCanvas,
                            modifier = if (isMushafLandscapeOrShort) {
                                Modifier.fillMaxWidth()
                            } else {
                                Modifier
                                    .fillMaxWidth()
                                    .height(pageHeight)
                            }
                        )
                    }
                }
            }
        }

        // Minimal Top Header (Back + Centered Surah / Juz · Hizb Pill)
        AnimatedVisibility(
            visible = chromeVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.barBg)
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack)
                ) {
                    Icon(
                        painter = painterResource(id = SakinahIcons.ArrowLeft),
                        contentDescription = null,
                        tint = palette.ink,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.headerPillBg)
                        .clickable { showIndexSheet = true }
                        .padding(horizontal = 16.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (lang == AppLanguage.ARABIC) firstSurah.basicArabicName else firstSurah.englishName,
                        color = palette.ink,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                    Text(
                        text = SakinahLocalization.digits(
                            "${strings.quranJuzNumber(firstAyah?.juz ?: 1)} · ${strings.quranHizbNumber(firstAyah?.hizbNumber ?: 1)}",
                            lang,
                            arNums
                        ),
                        color = palette.mutedInk,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }
        }

        // Floating Ayah Context Menu (Save Position, Add/Remove Favorites, Native Phone Share, Tafsir — NO audio)
        val activeMenuAyah = selectedAyah
        AnimatedVisibility(
            visible = activeMenuAyah != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            if (activeMenuAyah != null) {
                val isFav = progress.isBookmarked(activeMenuAyah.surahNumber, activeMenuAyah.numberInSurah)
                val surahForAyah = corpus.surah(activeMenuAyah.surahNumber)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() },
                            onClick = { selectedAyah = null }
                        )
                        .padding(horizontal = 36.dp)
                ) {
                    val menuShape = RoundedCornerShape(18.dp)
                    Column(
                        modifier = Modifier
                            .width(236.dp)
                            .clip(menuShape)
                            .background(SheetCard)
                            .border(1.dp, SheetBorder, menuShape)
                            .clickable(
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() },
                                onClick = {}
                            )
                            .padding(vertical = 6.dp)
                    ) {
                        MushafContextRow(
                            icon = SakinahIcons.Play,
                            label = strings.quranPlayAction,
                            onClick = {
                                onPlayAyah(activeMenuAyah)
                                selectedAyah = null
                            }
                        )
                        val isSavedPos = progress.savedPositionSurah == activeMenuAyah.surahNumber &&
                            progress.savedPositionAyah == activeMenuAyah.numberInSurah
                        MushafContextRow(
                            icon = if (isSavedPos) SakinahIcons.Trash else SakinahIcons.BookmarkSimple,
                            label = if (isSavedPos) strings.quranRemovePositionAction else strings.quranSavePositionAction,
                            onClick = {
                                if (isSavedPos) {
                                    scope.launch { prefsRepo.clearReadingPosition() }
                                    selectedAyah = null
                                    toastMessage = strings.quranPositionRemovedNotice
                                } else {
                                    scope.launch {
                                        prefsRepo.saveReadingPosition(
                                            activeMenuAyah.surahNumber,
                                            activeMenuAyah.numberInSurah,
                                            activeMenuAyah.page
                                        )
                                        if (progress.khatmahActive) {
                                            prefsRepo.markPageRead(activeMenuAyah.page)
                                        }
                                    }
                                    selectedAyah = null
                                    toastMessage = strings.quranPositionSavedNotice
                                }
                            }
                        )
                        MushafContextRow(
                            icon = if (isFav) SakinahIcons.HeartFill else SakinahIcons.Heart,
                            label = if (isFav) strings.quranRemoveFromFavorites else strings.quranAddToFavorites,
                            onClick = {
                                scope.launch {
                                    prefsRepo.toggleBookmark(
                                        activeMenuAyah.surahNumber,
                                        activeMenuAyah.numberInSurah,
                                        activeMenuAyah.page
                                    )
                                }
                                selectedAyah = null
                            }
                        )
                        MushafContextRow(
                            icon = SakinahIcons.ShareNetwork,
                            label = strings.quranShareAction,
                            onClick = {
                                val text = buildAyahShareText(surahForAyah, activeMenuAyah)
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    putExtra(Intent.EXTRA_TEXT, text)
                                    type = "text/plain"
                                }
                                val chooser = Intent.createChooser(sendIntent, strings.quranShareAction).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                runCatching { context.startActivity(chooser) }
                                selectedAyah = null
                            }
                        )
                        MushafContextRow(
                            icon = SakinahIcons.BookOpenText,
                            label = strings.quranTafsirTitle,
                            onClick = {
                                tafsirAyah = activeMenuAyah
                                selectedAyah = null
                            }
                        )
                    }
                }
            }
        }

        // Unified Khatmah daily goal indicator with progress line flowing behind & wrapping around the pill button
        if (progress.khatmahActive && isKhatmahSession) {
            val isArUi = lang == AppLanguage.ARABIC
            val wirdEnd = progress.todayWirdEndPage
            val wirdStart = progress.todayWirdStartPage
            val goalReached = progress.isTodayWirdGoalReached
            val isPastGoal = goalReached && currentPage > wirdEnd
            val isEndPage = currentPage >= wirdEnd
            val pct = (progress.todayWirdCompletedCount.toFloat() / progress.todayWirdTotalPages.toFloat()).coerceIn(0f, 1f)
            val fillFrac = if (goalReached) 1f else pct

            val showBottomIndicator = isEndPage || goalReached || (currentPage in wirdStart until wirdEnd)
            if (showBottomIndicator && !audioState.isActive) {
                val indicatorText = SakinahLocalization.digits(
                    when {
                        isPastGoal -> if (isArUi) "حفظ تقدم الختمة" else "Save Khatmah progress"
                        goalReached -> if (isArUi) "اكتمل ورد اليوم" else "Today's goal complete"
                        currentPage == wirdEnd -> if (isArUi) "نهاية ورد اليوم · اضغط للإتمام" else "End of today's Khatmah · Tap to complete"
                        currentPage > wirdEnd -> if (isArUi) "تجاوزت ورد اليوم (ص $wirdEnd) · اضغط للإتمام" else "Past today's goal (Page $wirdEnd) · Tap to complete"
                        else -> if (isArUi) "ورد اليوم · ينتهي عند صفحة $wirdEnd" else "Today's Khatmah · Ends at Page $wirdEnd"
                    },
                    lang,
                    arNums
                )
                var pillBounds by remember { mutableStateOf<Rect?>(null) }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = if (chromeVisible) 60.dp else 16.dp)
                        .drawWithContent {
                            val cy = size.height / 2f
                            val b = pillBounds
                            val inset = 1.dp.toPx()
                            val pLeft = (b?.left ?: (size.width * 0.25f)).coerceIn(0f, size.width)
                            val pRight = (b?.right ?: (size.width * 0.75f)).coerceIn(pLeft, size.width)
                            val pTop = ((b?.top ?: 0f) + inset).coerceAtLeast(0f)
                            val pBottom = ((b?.bottom ?: size.height) - inset).coerceAtMost(size.height)
                            val pW = (pRight - pLeft).coerceAtLeast(1f)
                            val pH = (pBottom - pTop).coerceAtLeast(1f)
                            val cornerR = CornerRadius(pH / 2f, pH / 2f)

                            fun drawLineAndWrap(color: Color, strokePx: Float) {
                                if (pLeft > 0f) {
                                    drawLine(
                                        color = color,
                                        start = Offset(0f, cy),
                                        end = Offset(pLeft, cy),
                                        strokeWidth = strokePx,
                                        cap = StrokeCap.Round
                                    )
                                }
                                if (pRight < size.width) {
                                    drawLine(
                                        color = color,
                                        start = Offset(pRight, cy),
                                        end = Offset(size.width, cy),
                                        strokeWidth = strokePx,
                                        cap = StrokeCap.Round
                                    )
                                }
                                drawRoundRect(
                                    color = color,
                                    topLeft = Offset(pLeft, pTop),
                                    size = Size(pW, pH),
                                    cornerRadius = cornerR,
                                    style = Stroke(width = strokePx)
                                )
                            }

                            // 1. Background track flowing behind & around the button
                            drawLineAndWrap(palette.barDivider, 1.25.dp.toPx())

                            // 2. Pill surface & label content
                            drawContent()

                            // 3. Active Khatmah progress line flowing along the track & wrapping around the pill border
                            if (fillFrac > 0f) {
                                val clipL = if (isArUi) size.width * (1f - fillFrac) else 0f
                                val clipR = if (isArUi) size.width else size.width * fillFrac
                                clipRect(left = clipL, top = 0f, right = clipR, bottom = size.height) {
                                    drawLineAndWrap(
                                        color = palette.ink.copy(alpha = if (goalReached) 0.92f else 0.78f),
                                        strokePx = 2.dp.toPx()
                                    )
                                }
                            }
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .onGloballyPositioned { coords -> pillBounds = coords.boundsInParent() }
                            .clip(RoundedCornerShape(DimensionTokens.RadiusPill))
                            .background(if (goalReached || isEndPage) palette.headerPillBg else palette.bg)
                            .then(
                                when {
                                    goalReached -> Modifier.clickable {
                                        val targetToSave = maxOf(wirdEnd, currentPage)
                                        scope.launch {
                                            prefsRepo.markPageRead(targetToSave, fillFromAnchor = true)
                                        }
                                        if (isPastGoal) {
                                            toastMessage = SakinahLocalization.digits(
                                                if (isArUi) "تم حفظ التقدم حتى صفحة $targetToSave" else "Khatmah progress saved through Page $targetToSave",
                                                lang,
                                                arNums
                                            )
                                        }
                                        showKhatmahGoalDialog = true
                                    }
                                    isEndPage -> Modifier.clickable {
                                        scope.launch {
                                            prefsRepo.markPageRead(maxOf(wirdEnd, currentPage), fillFromAnchor = true)
                                        }
                                        khatmahGoalPromptedForEnd = wirdEnd
                                        showKhatmahGoalDialog = true
                                    }
                                    else -> Modifier
                                }
                            )
                            .padding(horizontal = 13.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = indicatorText,
                            color = if (goalReached || isEndPage) palette.ink else palette.mutedInk,
                            fontSize = 11.sp,
                            fontWeight = if (isEndPage || goalReached) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }

            // Read More / Exit Mus'haf (or Full Khatmah Du'a + End Khatmah when completing page 604)
            if (showKhatmahGoalDialog) {
                val totalDone = maxOf(progress.khatmahCompletedPages.size, progress.todayWirdCompletedCount)
                val isEntireKhatmahComplete = totalDone >= 604 || (currentPage >= 604 && (goalReached || wirdEnd >= 604))
                val daysLeft = progress.khatmahDaysLeft
                val daysLeftText = when {
                    daysLeft <= 0 -> if (isArUi) "اليوم الأخير" else "Final day"
                    daysLeft == 1 -> if (isArUi) "متبقي يوم واحد" else "1 day left"
                    else -> if (isArUi) "متبقي $daysLeft يوماً" else "$daysLeft days left"
                }
                val paceText = when {
                    progress.khatmahPagesAhead > 0 -> {
                        val n = progress.khatmahPagesAhead
                        if (isArUi) "متقدم بـ $n صفحة عن الهدف" else "Ahead by $n ${if (n == 1) "page" else "pages"}"
                    }
                    progress.khatmahPagesBehindPrior > 0 -> {
                        val behind = progress.khatmahPagesBehindPrior
                        val toTarget = progress.khatmahPagesToDailyTarget
                        if (isArUi) {
                            "متأخر بـ $behind صفحة · متبقي $toTarget للعودة للهدف"
                        } else {
                            "Behind by $behind · $toTarget ${if (toTarget == 1) "page" else "pages"} to target"
                        }
                    }
                    progress.khatmahPagesToDailyTarget == 0 -> {
                        if (isArUi) "على المسار اليومي" else "On target"
                    }
                    else -> {
                        val toTarget = progress.khatmahPagesToDailyTarget
                        if (isArUi) "متبقي $toTarget صفحة للهدف" else "$toTarget ${if (toTarget == 1) "page" else "pages"} to target"
                    }
                }
                val summaryText = SakinahLocalization.digits(
                    if (isArUi) {
                        "$daysLeftText · $paceText\nالإجمالي $totalDone / 604"
                    } else {
                        "$daysLeftText · $paceText\n$totalDone / 604 pages completed"
                    },
                    lang,
                    arNums
                )
                val dialogTitle = when {
                    isEntireKhatmahComplete -> if (isArUi) "لقد أنهيت الختمة" else "You've Ended the Khatmah"
                    isPastGoal -> if (isArUi) "تم حفظ تقدم الختمة" else "Khatmah Progress Saved"
                    else -> if (isArUi) "اكتمل ورد اليوم" else "Today's Khatmah Complete"
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.62f))
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        ) { showKhatmahGoalDialog = false }
                        .padding(horizontal = 24.dp)
                ) {
                    val dialogShape = RoundedCornerShape(22.dp)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(dialogShape)
                            .background(SheetCard)
                            .border(1.dp, SheetBorder, dialogShape)
                            .clickable(
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() }
                            ) {}
                            .padding(horizontal = 22.dp, vertical = 22.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(DimensionTokens.RadiusPill))
                                .background(Color.White.copy(alpha = 0.10f))
                                .border(1.dp, DimensionTokens.HairlineBorder, RoundedCornerShape(DimensionTokens.RadiusPill))
                        ) {
                            Icon(
                                painter = painterResource(id = SakinahIcons.BookOpenText),
                                contentDescription = null,
                                tint = DimensionTokens.SnowWhite,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = dialogTitle,
                                color = DimensionTokens.SnowWhite,
                                fontFamily = InterDisplayFontFamily,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = summaryText,
                                color = DimensionTokens.Ash,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                        if (isEntireKhatmahComplete) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = 0.05f))
                                    .border(1.dp, DimensionTokens.HairlineBorder, RoundedCornerShape(16.dp))
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Text(
                                    text = KHATMAH_COMPLETION_DUA,
                                    color = DimensionTokens.SnowWhite,
                                    fontFamily = UthmanicHafsFontFamily,
                                    fontSize = 17.5.sp,
                                    lineHeight = 30.sp,
                                    textAlign = TextAlign.Center,
                                    style = TextStyle(textDirection = TextDirection.Rtl),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(9.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isEntireKhatmahComplete) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(DimensionTokens.SnowWhite)
                                        .clickable {
                                            showKhatmahGoalDialog = false
                                            onEndKhatmah()
                                        }
                                        .padding(vertical = 13.dp)
                                ) {
                                    Text(
                                        text = if (isArUi) "إنهاء الختمة" else "End Khatmah",
                                        color = DimensionTokens.Graphite,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            } else {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(DimensionTokens.SnowWhite)
                                        .clickable {
                                            showKhatmahGoalDialog = false
                                            if (currentPage == wirdEnd && wirdEnd < 604) {
                                                jumpToPage(wirdEnd + 1)
                                            }
                                        }
                                        .padding(vertical = 13.dp)
                                ) {
                                    Text(
                                        text = if (isArUi) "متابعة القراءة" else "Read More",
                                        color = DimensionTokens.Graphite,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(1.dp, DimensionTokens.HairlineBorder, RoundedCornerShape(14.dp))
                                        .clickable {
                                            showKhatmahGoalDialog = false
                                            onBack()
                                        }
                                        .padding(vertical = 13.dp)
                                ) {
                                    Text(
                                        text = if (isArUi) "الخروج من المصحف" else "Exit Mushaf",
                                        color = DimensionTokens.SnowWhite,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Slim monochrome audio mini-player docked cleanly above the Mushaf bottom bar while playing
        val mushafMetrics = LocalAdaptiveMetrics.current
        AnimatedVisibility(
            visible = audioState.isActive,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .adaptiveContentWidth(mushafMetrics.navBarMaxWidth)
                .navigationBarsPadding()
                .displayCutoutPadding()
                .padding(
                    start = 14.dp,
                    end = 14.dp,
                    bottom = if (chromeVisible) 66.dp else 14.dp
                )
        ) {
            QuranMiniPlayerBar(
                corpus = corpus,
                audioState = audioState,
                settings = settings,
                surfaceColor = palette.headerPillBg.copy(alpha = 0.96f),
                borderColor = palette.barDivider,
                inkColor = palette.ink,
                mutedInkColor = palette.mutedInk,
                showOpenMushafAction = false,
                onOpenReciterPicker = onOpenReciterPicker,
                onPrevious = onPreviousAyah,
                onTogglePlayPause = onTogglePlayPause,
                onNext = onNextAyah,
                onCycleSpeed = onCycleSpeed,
                onCycleRepeat = onCycleRepeat,
                onClose = onStopAudio
            )
        }

        // Minimal 3-Icon Bottom Bar (Index, Search, Mushaf Settings Gear)
        AnimatedVisibility(
            visible = chromeVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.barBg)
                    .navigationBarsPadding()
            ) {
                HorizontalDivider(thickness = 1.dp, color = palette.barDivider)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceAround,
                    modifier = Modifier
                        .adaptiveContentWidth(mushafMetrics.navBarMaxWidth)
                        .padding(vertical = 8.dp)
                ) {
                    MushafBottomIconButton(
                        icon = SakinahIcons.ListBullets,
                        contentDescription = strings.quranIndexTitle,
                        tint = palette.ink,
                        onClick = { showIndexSheet = true }
                    )
                    MushafBottomIconButton(
                        icon = SakinahIcons.MagnifyingGlass,
                        contentDescription = strings.quranSearchPlaceholder,
                        tint = palette.ink,
                        onClick = onOpenSearch
                    )
                    MushafBottomIconButton(
                        icon = SakinahIcons.GearSix,
                        contentDescription = strings.mushafSettingsTitle,
                        tint = palette.ink,
                        onClick = { showSettingsSheet = true }
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = toastMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp)
        ) {
            toastMessage?.let { msg ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(DimensionTokens.RadiusPill))
                        .background(DimensionTokens.SnowWhite)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = msg,
                        color = DimensionTokens.Graphite,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    // Concise Tafsir Sheet
    val activeTafsirAyah = tafsirAyah
    if (activeTafsirAyah != null) {
        MushafTafsirSheet(
            corpus = corpus,
            repository = repository,
            ayah = activeTafsirAyah,
            settings = settings,
            onDismiss = { tafsirAyah = null }
        )
    }

    // Index / Jump Sheet
    if (showIndexSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var indexTab by remember { mutableIntStateOf(0) }

        ModalBottomSheet(
            onDismissRequest = { showIndexSheet = false },
            sheetState = sheetState,
            containerColor = SheetSurface,
            contentColor = DimensionTokens.SnowWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    QuickPill(
                        label = strings.quranSurahsSection,
                        selected = indexTab == 0,
                        onClick = { indexTab = 0 }
                    )
                    QuickPill(
                        label = strings.quranJuzTab,
                        selected = indexTab == 1,
                        onClick = { indexTab = 1 }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp)
                ) {
                    if (indexTab == 0) {
                        itemsIndexed(corpus.surahs, key = { _, s -> s.number }) { idx, surah ->
                            BasicSurahRow(
                                surah = surah,
                                lang = lang,
                                arNums = arNums,
                                onClick = {
                                    showIndexSheet = false
                                    jumpToPage(surah.startPage)
                                }
                            )
                            if (idx < corpus.surahs.lastIndex) {
                                HorizontalDivider(thickness = 1.dp, color = SheetDivider)
                            }
                        }
                    } else {
                        itemsIndexed(corpus.juzEntries, key = { _, j -> j.juzNumber }) { idx, juz ->
                            val startSurah = corpus.surah(juz.startSurah)
                            val surahName = if (lang == AppLanguage.ARABIC) startSurah?.basicArabicName else startSurah?.englishName
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showIndexSheet = false
                                        jumpToPage(juz.startPage)
                                    }
                                    .padding(vertical = 12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    SurahNumberBadge(SakinahLocalization.digits(juz.juzNumber.toString(), lang, arNums))
                                    Column {
                                        Text(
                                            text = SakinahLocalization.digits(strings.quranJuzNumber(juz.juzNumber), lang, arNums),
                                            color = DimensionTokens.SnowWhite,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = SakinahLocalization.digits("$surahName · ${strings.quranPageNumber(juz.startPage)}", lang, arNums),
                                            color = DimensionTokens.Ash,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                                Icon(
                                    painter = painterResource(id = SakinahIcons.CaretRight),
                                    contentDescription = null,
                                    tint = DimensionTokens.Ash,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (idx < corpus.juzEntries.lastIndex) {
                                HorizontalDivider(thickness = 1.dp, color = SheetDivider)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    // Complete Mushaf Settings Sheet (Reading, Audio & Appearance)
    if (showSettingsSheet) {
        MushafSettingsSheet(
            progress = progress,
            selectedReciter = selectedReciter,
            settings = settings,
            onDismiss = { showSettingsSheet = false },
            onOpenReciterPicker = {
                showSettingsSheet = false
                onOpenReciterPicker()
            },
            onSelectNavMode = { scope.launch { prefsRepo.setNavMode(it) } },
            onSelectFontScale = { scope.launch { prefsRepo.setFontScale(it) } },
            onSelectControlsMode = { scope.launch { prefsRepo.setControlsMode(it) } },
            onToggleKeepScreenOn = { scope.launch { prefsRepo.setKeepScreenOn(it) } },
            onToggleHaptic = { scope.launch { prefsRepo.setHapticPageTurn(it) } },
            onSelectTheme = { scope.launch { prefsRepo.setMushafTheme(it) } }
        )
    }
}

/**
 * Renders a real printed 15-line King Fahd Madani Mushaf page fitting cleanly on one non-scrolling screen:
 * - Page 1 (Al-Fatihah) & Page 2 (Al-Baqarah start): Centered calligraphic layout matching Screenshot 1.
 * - Pages 3..604: Exact 15-line Madani layout matching Screenshot 2, with tappable inline verse segments.
 */
private data class MushafWordToken(
    val text: String,
    val verseKey: String
)

private sealed interface MadaniSlot {
    data class SurahHeader(val surah: QuranSurah) : MadaniSlot
    data object Bismillah : MadaniSlot
    data class QcfVerseLine(val qcfLine: QcfLine) : MadaniSlot
    data class FallbackVerseLine(
        val line: MushafLine,
        val tokens: List<MushafWordToken>,
        val endsSurah: Boolean
    ) : MadaniSlot
}

private val AYAH_END_OR_PAUSE_REGEX = Regex("^[\\u0660-\\u0669\\u06DD\\u06D6-\\u06DC\\u06E9]+$")

private fun tokenizeMushafLine(segments: List<Pair<String, String>>): List<MushafWordToken> {
    val result = ArrayList<MushafWordToken>(14)
    var pendingPrefix: String? = null
    for ((vk, segText) in segments) {
        val rawWords = segText.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        for (raw in rawWords) {
            if (raw == "\u06DE") {
                pendingPrefix = if (pendingPrefix == null) raw else "$pendingPrefix\u00A0$raw"
                continue
            }
            if (AYAH_END_OR_PAUSE_REGEX.matches(raw) && result.isNotEmpty()) {
                val prev = result.removeAt(result.lastIndex)
                result.add(prev.copy(text = "${prev.text}\u00A0$raw"))
                continue
            }
            val finalText = if (pendingPrefix != null) {
                val combined = "$pendingPrefix\u00A0$raw"
                pendingPrefix = null
                combined
            } else raw
            result.add(MushafWordToken(text = finalText, verseKey = vk))
        }
    }
    if (pendingPrefix != null && result.isNotEmpty()) {
        val last = result.removeAt(result.lastIndex)
        result.add(last.copy(text = "${last.text}\u00A0$pendingPrefix"))
    }
    return result
}

private fun buildQcfMadaniSlots(
    corpus: QuranCorpus,
    pageNumber: Int,
    qcfLines: List<QcfLine>
): List<MadaniSlot> {
    if (qcfLines.isEmpty()) return emptyList()
    val slots = ArrayList<MadaniSlot>(15)
    val seenSurahStart = HashSet<Int>()

    for (line in qcfLines) {
        var startingSurah: QuranSurah? = null
        for (seg in line.segments) {
            val parts = seg.verseKey.split(":")
            val sNum = parts.getOrNull(0)?.toIntOrNull() ?: continue
            val aNum = parts.getOrNull(1)?.toIntOrNull() ?: continue
            val surah = corpus.surah(sNum)
            if (aNum == 1 && seenSurahStart.add(sNum) && surah != null) {
                startingSurah = surah
            }
        }
        if (startingSurah != null && pageNumber > 2) {
            val hasBismillah = startingSurah.number != 1 && startingSurah.number != 9
            if (line.lineNumber == 2 && hasBismillah) {
                slots.add(MadaniSlot.Bismillah)
            } else {
                slots.add(MadaniSlot.SurahHeader(startingSurah))
                if (hasBismillah) slots.add(MadaniSlot.Bismillah)
            }
        }
        slots.add(MadaniSlot.QcfVerseLine(line))
    }

    if (pageNumber in 3..603 && qcfLines.lastOrNull()?.lineNumber == 14) {
        val nextFirst = corpus.qcfLinesForPage(pageNumber + 1).firstOrNull()
        if (nextFirst != null && nextFirst.lineNumber == 2) {
            val parts = nextFirst.segments.firstOrNull()?.verseKey.orEmpty().split(":")
            val nextSurahNum = parts.getOrNull(0)?.toIntOrNull()
            val nextAyahNum = parts.getOrNull(1)?.toIntOrNull()
            if (nextSurahNum != null && nextAyahNum == 1 && nextSurahNum != 9) {
                corpus.surah(nextSurahNum)?.let { slots.add(MadaniSlot.SurahHeader(it)) }
            }
        }
    }
    return slots
}

private fun buildFallbackMadaniSlots(
    corpus: QuranCorpus,
    pageNumber: Int,
    lines: List<MushafLine>
): List<MadaniSlot> {
    if (lines.isEmpty()) return emptyList()
    val slots = ArrayList<MadaniSlot>(15)
    val seenSurahStart = HashSet<Int>()

    for (line in lines) {
        var startingSurah: QuranSurah? = null
        var endsSurahOnThisLine = false
        for ((vk, segTxt) in line.segments) {
            val parts = vk.split(":")
            val sNum = parts.getOrNull(0)?.toIntOrNull() ?: continue
            val aNum = parts.getOrNull(1)?.toIntOrNull() ?: continue
            val surah = corpus.surah(sNum)
            if (aNum == 1 && seenSurahStart.add(sNum) && surah != null) {
                startingSurah = surah
            }
            if (surah != null && aNum == surah.ayahCount && segTxt.any { it in '\u0660'..'\u0669' }) {
                endsSurahOnThisLine = true
            }
        }
        if (startingSurah != null && pageNumber > 2) {
            val hasBismillah = startingSurah.number != 1 && startingSurah.number != 9
            if (line.lineNumber == 2 && hasBismillah) {
                slots.add(MadaniSlot.Bismillah)
            } else {
                slots.add(MadaniSlot.SurahHeader(startingSurah))
                if (hasBismillah) slots.add(MadaniSlot.Bismillah)
            }
        }
        val tokens = tokenizeMushafLine(line.segments)
        if (tokens.isNotEmpty()) {
            slots.add(MadaniSlot.FallbackVerseLine(line, tokens, endsSurahOnThisLine))
        }
    }
    if (pageNumber in 3..603 && lines.lastOrNull()?.lineNumber == 14) {
        val nextFirst = corpus.linesForPage(pageNumber + 1).firstOrNull()
        if (nextFirst != null && nextFirst.lineNumber == 2) {
            val parts = nextFirst.segments.firstOrNull()?.first.orEmpty().split(":")
            val nextSurahNum = parts.getOrNull(0)?.toIntOrNull()
            val nextAyahNum = parts.getOrNull(1)?.toIntOrNull()
            if (nextSurahNum != null && nextAyahNum == 1 && nextSurahNum != 9) {
                corpus.surah(nextSurahNum)?.let { slots.add(MadaniSlot.SurahHeader(it)) }
            }
        }
    }
    return slots
}

private fun toEasternArabicDigits(number: Int): String =
    number.toString().map { ch ->
        if (ch in '0'..'9') ('\u0660'.code + (ch - '0')).toChar() else ch
    }.joinToString("")

@Composable
private fun RealMadaniMushafPage(
    corpus: QuranCorpus,
    pageNumber: Int,
    fontScale: MushafFontScale,
    palette: MushafPalette,
    selectedAyahKey: String?,
    lang: AppLanguage,
    arNums: Boolean,
    chromeVisible: Boolean,
    audioBarActive: Boolean = false,
    isLandscapeOrShort: Boolean = false,
    allowInternalScroll: Boolean = true,
    onTapAyah: (QuranAyah) -> Unit,
    onTapEmpty: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val qcfLines = remember(pageNumber) { corpus.qcfLinesForPage(pageNumber) }
    val fallbackLines = remember(pageNumber) { corpus.linesForPage(pageNumber) }
    val isCenteredOpeningPage = pageNumber == 1 || pageNumber == 2

    var pageQcfFont by remember(pageNumber) {
        mutableStateOf(MushafFontCache.getMemoryCached(pageNumber))
    }
    var isRenderingPage by remember(pageNumber) {
        mutableStateOf(pageQcfFont == null && qcfLines.isNotEmpty())
    }

    LaunchedEffect(pageNumber) {
        if (pageQcfFont == null && qcfLines.isNotEmpty()) {
            isRenderingPage = true
            pageQcfFont = MushafFontCache.loadOrDownload(appContext, pageNumber)
            isRenderingPage = false
        }
        // Concurrently prefetch surrounding pages on IO for instant page turns
        MushafFontCache.prefetchWindow(appContext, pageNumber, this)
    }

    val useQcf = pageQcfFont != null && qcfLines.isNotEmpty()
    val slots = remember(pageNumber, useQcf, qcfLines, fallbackLines) {
        if (useQcf) buildQcfMadaniSlots(corpus, pageNumber, qcfLines)
        else buildFallbackMadaniSlots(corpus, pageNumber, fallbackLines)
    }

    val textMeasurer = rememberTextMeasurer(cacheSize = 64)
    val density = LocalDensity.current
    val pageNumText = remember(pageNumber, lang, arNums) {
        if (lang == AppLanguage.ARABIC || arNums) toEasternArabicDigits(pageNumber)
        else toEasternArabicDigits(pageNumber) // Authentic Arabic-Indic numeral at Mushaf page footer
    }

    BoxWithConstraints(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .background(palette.bg)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onTapEmpty
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
    ) {
        val config = LocalConfiguration.current
        val rawWidthDp = if (constraints.hasBoundedWidth) maxWidth.value else config.screenWidthDp.toFloat()
        val rawHeightDp = if (constraints.hasBoundedHeight) maxHeight.value else config.screenHeightDp.toFloat()
        val effectiveScrollLayout = isLandscapeOrShort || !constraints.hasBoundedHeight

        // Keep top/bottom padding constant regardless of chromeVisible so hiding/showing controls
        // never stretches or shifts the verses on the page.
        val topPad = if (effectiveScrollLayout) 68.dp else 74.dp
        val bottomPad = when {
            audioBarActive -> 136.dp
            effectiveScrollLayout -> 78.dp
            else -> 84.dp
        }
        val sidePad = if (rawWidthDp < 360f) 12.dp else 16.dp

        val pageWidthDp = if (effectiveScrollLayout) {
            minOf(rawWidthDp - sidePad.value * 2f, 640f).coerceAtLeast(220f)
        } else {
            minOf(rawWidthDp - sidePad.value * 2f, rawHeightDp * 0.68f, 540f).coerceAtLeast(220f)
        }
        val availHeightDp = (rawHeightDp - topPad.value - bottomPad.value).coerceAtLeast(180f)
        val availWidthPx = with(density) { pageWidthDp.dp.toPx() }.coerceAtLeast(120f)

        if (isRenderingPage || slots.isEmpty()) {
            CircularProgressIndicator(
                color = palette.mutedInk,
                trackColor = palette.barDivider,
                strokeWidth = 2.dp,
                modifier = Modifier
                    .size(28.dp)
                    .align(Alignment.Center)
            )
            return@BoxWithConstraints
        }

        val activeFont = pageQcfFont ?: UthmanicHafsFontFamily
        val targetSp = when {
            effectiveScrollLayout -> {
                (pageWidthDp / if (isCenteredOpeningPage) 13.5f else 15.0f).coerceIn(20f, 34f) * fontScale.scaleFactor
            }
            isCenteredOpeningPage -> {
                (pageWidthDp / 12.6f).coerceIn(20f, 30f) * fontScale.scaleFactor
            }
            else -> {
                minOf(pageWidthDp / 15.6f, (availHeightDp - 24f) / 22.8f).coerceIn(15f, 26f) * fontScale.scaleFactor
            }
        }

        // Measure EVERY verse line at targetSp and derive ONE UNIFORM font size for the whole page.
        // Because QCF V1 glyphs carry Uthman Taha's exact Madani Mushaf widths, every line aligns
        // edge-to-edge with identical letter/word sizing and tight calligraphic spacing.
        val pageMetrics = remember(slots, availWidthPx, availHeightDp, targetSp, activeFont, useQcf, effectiveScrollLayout) {
            val probeStyle = TextStyle(
                fontFamily = activeFont,
                fontSize = targetSp.sp,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                textDirection = TextDirection.Rtl
            )
            var maxLineRatio = 1f
            val fallbackWidths = HashMap<Int, Float>(slots.size)
            val minGapPx = with(density) { (targetSp * 0.18f).dp.toPx() }

            for (slot in slots) {
                when (slot) {
                    is MadaniSlot.QcfVerseLine -> {
                        val fullLineText = buildString {
                            for (seg in slot.qcfLine.segments) {
                                append(seg.wordsGlyphs)
                                append(seg.endGlyph)
                            }
                        }
                        val measured = textMeasurer.measure(
                            text = AnnotatedString(fullLineText),
                            style = probeStyle,
                            maxLines = 1,
                            softWrap = false
                        )
                        val ratio = measured.size.width.toFloat() / (availWidthPx * 0.985f)
                        if (ratio > maxLineRatio) maxLineRatio = ratio
                    }

                    is MadaniSlot.FallbackVerseLine -> {
                        var sumW = 0f
                        for (tok in slot.tokens) {
                            sumW += textMeasurer.measure(
                                text = AnnotatedString(tok.text),
                                style = probeStyle,
                                maxLines = 1,
                                softWrap = false
                            ).size.width.toFloat()
                        }
                        val totalMin = sumW + minGapPx * (slot.tokens.size - 1).coerceAtLeast(0)
                        fallbackWidths[slot.line.lineNumber] = totalMin
                        val ratio = totalMin / (availWidthPx * 0.985f)
                        if (ratio > maxLineRatio) maxLineRatio = ratio
                    }

                    else -> Unit
                }
            }
            var uniformSp = (targetSp / maxLineRatio).coerceIn(13f, 34f)
            if (!effectiveScrollLayout && !isCenteredOpeningPage && slots.isNotEmpty()) {
                val maxSpForHeight = ((availHeightDp - 24f) / (slots.size * 1.48f)).coerceAtLeast(13f)
                if (uniformSp > maxSpForHeight) uniformSp = maxSpForHeight
            }
            val scale = uniformSp / targetSp
            Pair(uniformSp, fallbackWidths.mapValues { (_, w) -> w * scale })
        }

        val uniformPageSp = pageMetrics.first
        val fallbackLineWidths = pageMetrics.second

        val scrollModifier = if (effectiveScrollLayout && allowInternalScroll) {
            Modifier.verticalScroll(rememberScrollState())
        } else {
            Modifier
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = when {
                effectiveScrollLayout -> Arrangement.spacedBy((uniformPageSp * 0.38f).dp)
                isCenteredOpeningPage -> Arrangement.Center
                else -> Arrangement.SpaceBetween
            },
            modifier = Modifier
                .width(pageWidthDp.dp)
                .then(if (effectiveScrollLayout) Modifier else Modifier.fillMaxHeight())
                .then(scrollModifier)
                .padding(top = topPad, bottom = bottomPad)
        ) {
            if (isCenteredOpeningPage) {
                val openingSurah = corpus.surah(if (pageNumber == 1) 1 else 2)
                if (openingSurah != null) {
                    MushafCalligraphicSurahTitle(
                        surahNumber = openingSurah.number,
                        palette = palette,
                        fontSizeSp = (uniformPageSp * 1.48f),
                        modifier = Modifier.padding(bottom = if (pageNumber == 1) 20.dp else 12.dp)
                    )
                    if (pageNumber == 2) {
                        MushafCalligraphicBismillah(
                            palette = palette,
                            heightDp = (uniformPageSp * 1.38f).coerceIn(26f, 40f),
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (pageNumber == 1) 10.dp else 8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    slots.forEach { slot ->
                        when (slot) {
                            is MadaniSlot.QcfVerseLine -> {
                                QcfMushafLineText(
                                    qcfLine = slot.qcfLine,
                                    pageFont = activeFont,
                                    corpus = corpus,
                                    uniformFontSizeSp = uniformPageSp,
                                    palette = palette,
                                    selectedAyahKey = selectedAyahKey,
                                    onTapAyah = onTapAyah,
                                    onTapEmpty = onTapEmpty
                                )
                            }

                            is MadaniSlot.FallbackVerseLine -> {
                                FallbackJustifiedLineRow(
                                    tokens = slot.tokens,
                                    corpus = corpus,
                                    uniformFontSizeSp = uniformPageSp,
                                    palette = palette,
                                    selectedAyahKey = selectedAyahKey,
                                    centered = true,
                                    onTapAyah = onTapAyah,
                                    onTapEmpty = onTapEmpty
                                )
                            }

                            else -> Unit
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = pageNumText,
                    color = palette.mutedInk,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
            } else if (effectiveScrollLayout) {
                // Landscape / short-screen reading layout: crisp, full-size scrollable lines with zero overlap
                slots.forEach { slot ->
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                    ) {
                        when (slot) {
                            is MadaniSlot.SurahHeader -> {
                                MushafCalligraphicSurahTitle(
                                    surahNumber = slot.surah.number,
                                    palette = palette,
                                    fontSizeSp = (uniformPageSp * 1.38f)
                                )
                            }

                            MadaniSlot.Bismillah -> {
                                MushafCalligraphicBismillah(
                                    palette = palette,
                                    heightDp = (uniformPageSp * 1.24f).coerceIn(24f, 40f)
                                )
                            }

                            is MadaniSlot.QcfVerseLine -> {
                                QcfMushafLineText(
                                    qcfLine = slot.qcfLine,
                                    pageFont = activeFont,
                                    corpus = corpus,
                                    uniformFontSizeSp = uniformPageSp,
                                    palette = palette,
                                    selectedAyahKey = selectedAyahKey,
                                    onTapAyah = onTapAyah,
                                    onTapEmpty = onTapEmpty
                                )
                            }

                            is MadaniSlot.FallbackVerseLine -> {
                                val naturalW = fallbackLineWidths[slot.line.lineNumber] ?: availWidthPx
                                val shouldCenter = slot.tokens.size <= 3 ||
                                    (slot.endsSurah && naturalW < availWidthPx * 0.72f) ||
                                    naturalW < availWidthPx * 0.54f
                                FallbackJustifiedLineRow(
                                    tokens = slot.tokens,
                                    corpus = corpus,
                                    uniformFontSizeSp = uniformPageSp,
                                    palette = palette,
                                    selectedAyahKey = selectedAyahKey,
                                    centered = shouldCenter,
                                    onTapAyah = onTapAyah,
                                    onTapEmpty = onTapEmpty
                                )
                            }
                        }
                    }
                }

                Text(
                    text = pageNumText,
                    color = palette.mutedInk,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp)
                )
            } else {
                // Standard Portrait 15-Line King Fahd Madani Mushaf Page — uniform font size, authentic QCF calligraphy
                Column(
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    slots.forEach { slot ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            when (slot) {
                                is MadaniSlot.SurahHeader -> {
                                    MushafCalligraphicSurahTitle(
                                        surahNumber = slot.surah.number,
                                        palette = palette,
                                        fontSizeSp = (uniformPageSp * 1.38f)
                                    )
                                }

                                MadaniSlot.Bismillah -> {
                                    MushafCalligraphicBismillah(
                                        palette = palette,
                                        heightDp = (uniformPageSp * 1.24f).coerceIn(22f, 34f)
                                    )
                                }

                                is MadaniSlot.QcfVerseLine -> {
                                    QcfMushafLineText(
                                        qcfLine = slot.qcfLine,
                                        pageFont = activeFont,
                                        corpus = corpus,
                                        uniformFontSizeSp = uniformPageSp,
                                        palette = palette,
                                        selectedAyahKey = selectedAyahKey,
                                        onTapAyah = onTapAyah,
                                        onTapEmpty = onTapEmpty
                                    )
                                }

                                is MadaniSlot.FallbackVerseLine -> {
                                    val naturalW = fallbackLineWidths[slot.line.lineNumber] ?: availWidthPx
                                    val shouldCenter = slot.tokens.size <= 3 ||
                                        (slot.endsSurah && naturalW < availWidthPx * 0.72f) ||
                                        naturalW < availWidthPx * 0.54f
                                    FallbackJustifiedLineRow(
                                        tokens = slot.tokens,
                                        corpus = corpus,
                                        uniformFontSizeSp = uniformPageSp,
                                        palette = palette,
                                        selectedAyahKey = selectedAyahKey,
                                        centered = shouldCenter,
                                        onTapAyah = onTapAyah,
                                        onTapEmpty = onTapEmpty
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = pageNumText,
                    color = palette.mutedInk,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

/**
 * Pure calligraphic Surah title (NO box/border) using the official Quran.com `sura_names.ttf` font.
 * In LTR direction, `"001surah"`..`"114surah"` ligates into authentic Thuluth calligraphy (`سُورَةُ الْفَاتِحَةِ`).
 */
@Composable
private fun MushafCalligraphicSurahTitle(
    surahNumber: Int,
    palette: MushafPalette,
    fontSizeSp: Float,
    modifier: Modifier = Modifier
) {
    val ligatureCode = remember(surahNumber) {
        "${surahNumber.toString().padStart(3, '0')}surah"
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
            text = ligatureCode,
            color = palette.mutedInk,
            fontFamily = SurahNamesFontFamily,
            fontSize = fontSizeSp.sp,
            lineHeight = (fontSizeSp * 1.15f).sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
            style = TextStyle(
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                textDirection = TextDirection.Ltr
            ),
            modifier = modifier
        )
    }
}

/**
 * Pure calligraphic Bismillah rendered from the official King Fahd Bismillah vector path.
 */
@Composable
private fun MushafCalligraphicBismillah(
    palette: MushafPalette,
    heightDp: Float,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = R.drawable.ic_bismillah),
        contentDescription = "Bismillah",
        colorFilter = ColorFilter.tint(palette.mutedInk),
        contentScale = ContentScale.Fit,
        modifier = modifier
            .height(heightDp.dp)
            .fillMaxWidth(0.56f)
    )
}

/**
 * Renders a single QCF V1 Madani Mushaf line with:
 * - Uniform page-wide font size
 * - Muted monochrome verse-end medallions matching the reference screenshots
 * - Continuous per-ayah highlight spanning smoothly across the line when selected
 */
@Composable
private fun QcfMushafLineText(
    qcfLine: QcfLine,
    pageFont: FontFamily,
    corpus: QuranCorpus,
    uniformFontSizeSp: Float,
    palette: MushafPalette,
    selectedAyahKey: String?,
    onTapAyah: (QuranAyah) -> Unit,
    onTapEmpty: () -> Unit
) {
    val annotated = remember(qcfLine, selectedAyahKey, palette) {
        buildAnnotatedString {
            for (seg in qcfLine.segments) {
                val isSel = seg.verseKey == selectedAyahKey
                val segStart = length
                if (seg.wordsGlyphs.isNotEmpty()) {
                    withStyle(
                        SpanStyle(
                            color = palette.ink,
                            background = if (isSel) palette.highlight else Color.Transparent
                        )
                    ) {
                        append(seg.wordsGlyphs)
                    }
                }
                if (seg.endGlyph.isNotEmpty()) {
                    withStyle(
                        SpanStyle(
                            color = palette.mutedInk,
                            background = if (isSel) palette.highlight else Color.Transparent
                        )
                    ) {
                        append(seg.endGlyph)
                    }
                }
                addStringAnnotation("AYAH", seg.verseKey, segStart, length)
            }
        }
    }

    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Text(
            text = annotated,
            fontFamily = pageFont,
            fontSize = uniformFontSizeSp.sp,
            lineHeight = (uniformFontSizeSp * 1.44f).sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
            style = TextStyle(
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                textDirection = TextDirection.Rtl
            ),
            onTextLayout = { layoutResult = it },
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(annotated) {
                    detectTapGestures(
                        onTap = { onTapEmpty() },
                        onLongPress = { offset ->
                            val pos = layoutResult?.getOffsetForPosition(offset) ?: return@detectTapGestures
                            val hit = annotated.getStringAnnotations("AYAH", pos, pos).firstOrNull()?.item
                            val held = hit?.let { corpus.ayahByKey(it) }
                            if (held != null) onTapAyah(held)
                        }
                    )
                }
        )
    }
}

@Composable
private fun FallbackJustifiedLineRow(
    tokens: List<MushafWordToken>,
    corpus: QuranCorpus,
    uniformFontSizeSp: Float,
    palette: MushafPalette,
    selectedAyahKey: String?,
    centered: Boolean,
    onTapAyah: (QuranAyah) -> Unit,
    onTapEmpty: () -> Unit = {}
) {
    val wordStyle = remember(uniformFontSizeSp, palette.ink) {
        TextStyle(
            color = palette.ink,
            fontFamily = UthmanicHafsFontFamily,
            fontSize = uniformFontSizeSp.sp,
            lineHeight = (uniformFontSizeSp * 1.42f).sp,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
            textDirection = TextDirection.Rtl
        )
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            horizontalArrangement = if (centered) {
                Arrangement.spacedBy((uniformFontSizeSp * 0.28f).dp, Alignment.CenterHorizontally)
            } else {
                Arrangement.SpaceBetween
            },
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            tokens.forEach { token ->
                val isSelected = token.verseKey == selectedAyahKey
                Text(
                    text = token.text,
                    style = wordStyle,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                    modifier = Modifier
                        .then(
                            if (isSelected) {
                                Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(palette.highlight)
                            } else Modifier
                        )
                        .pointerInput(token.verseKey) {
                            detectTapGestures(
                                onTap = { onTapEmpty() },
                                onLongPress = {
                                    corpus.ayahByKey(token.verseKey)?.let(onTapAyah)
                                }
                            )
                        }
                )
            }
        }
    }
}

/**
 * Complete Mushaf Settings Sheet matching Screenshot 3 (omitting Recitation Speed since audio is excluded).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MushafSettingsSheet(
    progress: QuranProgressState,
    selectedReciter: QuranReciter,
    settings: UserSettings,
    onDismiss: () -> Unit,
    onOpenReciterPicker: () -> Unit,
    onSelectNavMode: (MushafNavMode) -> Unit,
    onSelectFontScale: (MushafFontScale) -> Unit,
    onSelectControlsMode: (MushafControlsMode) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onToggleHaptic: (Boolean) -> Unit,
    onSelectTheme: (MushafTheme) -> Unit
) {
    val strings = QuranLocalization.strings(settings.language)
    var activePicker by remember { mutableStateOf<String?>(null) }

    val navLabel = when (progress.navMode) {
        MushafNavMode.HORIZONTAL -> strings.mushafNavHorizontal
        MushafNavMode.VERTICAL -> strings.mushafNavVertical
    }
    val fontLabel = when (progress.fontScale) {
        MushafFontScale.SMALL -> strings.mushafFontSmall
        MushafFontScale.MEDIUM -> strings.mushafFontMedium
        MushafFontScale.LARGE -> strings.mushafFontLarge
    }
    val controlsLabel = when (progress.controlsMode) {
        MushafControlsMode.ON_TAP -> strings.mushafControlsOnTap
        MushafControlsMode.ALWAYS_VISIBLE -> strings.mushafControlsAlways
    }
    val themeLabel = when (progress.mushafTheme) {
        MushafTheme.DARK -> strings.mushafThemeDark
        MushafTheme.SEPIA -> strings.mushafThemeSepia
        MushafTheme.LIGHT -> strings.mushafThemeLight
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF121212),
        contentColor = DimensionTokens.SnowWhite
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = strings.mushafSettingsTitle,
                    color = DimensionTokens.SnowWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.Center)
                )
                Icon(
                    painter = painterResource(id = SakinahIcons.Close),
                    contentDescription = null,
                    tint = DimensionTokens.Bone,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(22.dp)
                        .clickable(onClick = onDismiss)
                )
            }

            // Audio section
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.quranAudioSection,
                    color = DimensionTokens.Ash,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                val cardShape = RoundedCornerShape(18.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(SheetCard)
                        .border(1.dp, SheetBorder, cardShape)
                        .padding(horizontal = 16.dp)
                ) {
                    MushafSelectRow(
                        title = strings.quranReciterLabel,
                        value = selectedReciter.displayName(settings.language),
                        onClick = onOpenReciterPicker
                    )
                }
            }

            // Reading section
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.mushafReadingSection,
                    color = DimensionTokens.Ash,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                val cardShape = RoundedCornerShape(18.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(SheetCard)
                        .border(1.dp, SheetBorder, cardShape)
                        .padding(horizontal = 16.dp)
                ) {
                    MushafSelectRow(
                        title = strings.mushafNavModeTitle,
                        value = navLabel,
                        onClick = { activePicker = "NAV" }
                    )
                    HorizontalDivider(thickness = 1.dp, color = SheetDivider)
                    MushafSelectRow(
                        title = strings.mushafFontSizeTitle,
                        value = fontLabel,
                        onClick = { activePicker = "FONT" }
                    )
                    HorizontalDivider(thickness = 1.dp, color = SheetDivider)
                    MushafSelectRow(
                        title = strings.mushafControlsTitle,
                        value = controlsLabel,
                        onClick = { activePicker = "CONTROLS" }
                    )
                    HorizontalDivider(thickness = 1.dp, color = SheetDivider)
                    MushafToggleRow(
                        title = strings.mushafKeepScreenOnTitle,
                        subtitle = strings.mushafKeepScreenOnSub,
                        checked = progress.keepScreenOn,
                        onToggle = { onToggleKeepScreenOn(!progress.keepScreenOn) }
                    )
                    HorizontalDivider(thickness = 1.dp, color = SheetDivider)
                    MushafToggleRow(
                        title = strings.mushafHapticTitle,
                        subtitle = strings.mushafHapticSub,
                        checked = progress.hapticPageTurn,
                        onToggle = { onToggleHaptic(!progress.hapticPageTurn) }
                    )
                }
            }

            // Appearance section
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.mushafAppearanceSection,
                    color = DimensionTokens.Ash,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                val cardShape = RoundedCornerShape(18.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(SheetCard)
                        .border(1.dp, SheetBorder, cardShape)
                        .padding(horizontal = 16.dp)
                ) {
                    MushafSelectRow(
                        title = strings.mushafThemeTitle,
                        value = themeLabel,
                        onClick = { activePicker = "THEME" }
                    )
                }
                Text(
                    text = strings.mushafThemeFootnote,
                    color = DimensionTokens.Ash,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    when (activePicker) {
        "NAV" -> RadioPickerDialog(
            title = strings.mushafNavModeTitle,
            options = listOf(
                MushafNavMode.HORIZONTAL to strings.mushafNavHorizontal,
                MushafNavMode.VERTICAL to strings.mushafNavVertical
            ),
            selected = progress.navMode,
            cancelLabel = strings.cancelLabel,
            onSelect = { onSelectNavMode(it); activePicker = null },
            onDismiss = { activePicker = null }
        )
        "FONT" -> RadioPickerDialog(
            title = strings.mushafFontSizeTitle,
            options = listOf(
                MushafFontScale.SMALL to strings.mushafFontSmall,
                MushafFontScale.MEDIUM to strings.mushafFontMedium,
                MushafFontScale.LARGE to strings.mushafFontLarge
            ),
            selected = progress.fontScale,
            cancelLabel = strings.cancelLabel,
            onSelect = { onSelectFontScale(it); activePicker = null },
            onDismiss = { activePicker = null }
        )
        "CONTROLS" -> RadioPickerDialog(
            title = strings.mushafControlsTitle,
            options = listOf(
                MushafControlsMode.ON_TAP to strings.mushafControlsOnTap,
                MushafControlsMode.ALWAYS_VISIBLE to strings.mushafControlsAlways
            ),
            selected = progress.controlsMode,
            cancelLabel = strings.cancelLabel,
            onSelect = { onSelectControlsMode(it); activePicker = null },
            onDismiss = { activePicker = null }
        )
        "THEME" -> RadioPickerDialog(
            title = strings.mushafThemeTitle,
            options = listOf(
                MushafTheme.DARK to strings.mushafThemeDark,
                MushafTheme.SEPIA to strings.mushafThemeSepia,
                MushafTheme.LIGHT to strings.mushafThemeLight
            ),
            selected = progress.mushafTheme,
            cancelLabel = strings.cancelLabel,
            onSelect = { onSelectTheme(it); activePicker = null },
            onDismiss = { activePicker = null }
        )
    }
}

/**
 * New Khatmah Setup Sheet with dedicated radio pickers (Screenshots 5 & 6),
 * real calendar Start Date picker (Screenshot 4), and Khatmah Reminder -> Alarms jump!
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewKhatmahSheet(
    progress: QuranProgressState,
    todayDate: LocalDate,
    settings: UserSettings,
    schedule: PrayerSchedule?,
    onDismiss: () -> Unit,
    onEnsureMasterNotifications: () -> Unit,
    onUpdateAlarmPreferences: ((AlarmPreferences) -> AlarmPreferences) -> Unit,
    onStartKhatmah: (startPage: Int, durationDays: Int, startDate: LocalDate) -> Unit
) {
    val lang = settings.language
    val arNums = settings.useArabicNumerals
    val strings = QuranLocalization.strings(lang)
    val alarmStrings = AlarmLocalization.strings(lang)

    var fromExisting by remember { mutableStateOf(false) }
    var durationDays by remember { mutableIntStateOf(progress.khatmahTargetDays.coerceIn(1, 365)) }
    var startDate by remember { mutableStateOf(todayDate) }

    var showStartPointPicker by remember { mutableStateOf(false) }
    var showDurationPicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showCustomDaysInput by remember { mutableStateOf(false) }
    var showKhatmahReminderSheet by remember { mutableStateOf(false) }
    var customDaysText by remember { mutableStateOf("45") }

    val startPage = if (fromExisting) progress.lastPage else 1
    val remainingPages = (604 - startPage + 1).coerceAtLeast(1)
    val minDaily = (remainingPages / durationDays).coerceAtLeast(1)
    val maxDaily = ((remainingPages + durationDays - 1) / durationDays).coerceAtLeast(1)
    val endDate = startDate.plusDays(durationDays.toLong() - 1L)
    val dateFmt = DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.US)
    val endFmt = if (lang == AppLanguage.ARABIC) {
        DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("ar"))
    } else {
        DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF121212),
        contentColor = DimensionTokens.SnowWhite
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = strings.quranNewKhatmahTitle,
                    color = DimensionTokens.SnowWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.Center)
                )
                Icon(
                    painter = painterResource(id = SakinahIcons.Close),
                    contentDescription = null,
                    tint = DimensionTokens.Bone,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(22.dp)
                        .clickable(onClick = onDismiss)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.quranPlanSection,
                    color = DimensionTokens.Ash,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                val cardShape = RoundedCornerShape(18.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(SheetCard)
                        .border(1.dp, SheetBorder, cardShape)
                        .padding(horizontal = 16.dp)
                ) {
                    // Starting Point -> Radio Dialog (Screenshot 5)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showStartPointPicker = true }
                            .padding(vertical = 14.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.quranStartingPoint, color = DimensionTokens.SnowWhite, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (fromExisting) strings.quranContinueExistingKhatmah else strings.quranFromMushafStart,
                                color = DimensionTokens.Bone.copy(alpha = 0.78f),
                                fontSize = 12.5.sp
                            )
                        }
                        Icon(painter = painterResource(id = SakinahIcons.CaretDown), contentDescription = null, tint = DimensionTokens.Ash, modifier = Modifier.size(20.dp))
                    }

                    HorizontalDivider(thickness = 1.dp, color = SheetDivider)

                    // Duration -> Radio Dialog (Screenshot 6)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showDurationPicker = true }
                            .padding(vertical = 14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            MonochromeIconBadge(SakinahIcons.CalendarDots, sizeDp = 36)
                            Column {
                                Text(strings.quranKhatmahDuration, color = DimensionTokens.SnowWhite, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = SakinahLocalization.digits(strings.quranDurationDaysLabel(durationDays), lang, arNums),
                                    color = DimensionTokens.Bone.copy(alpha = 0.78f),
                                    fontSize = 12.5.sp
                                )
                            }
                        }
                        Icon(painter = painterResource(id = SakinahIcons.CaretDown), contentDescription = null, tint = DimensionTokens.Ash, modifier = Modifier.size(20.dp))
                    }

                    HorizontalDivider(thickness = 1.dp, color = SheetDivider)

                    // Start Date -> Calendar Date Picker (Screenshot 4)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showDatePicker = true }
                            .padding(vertical = 14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            MonochromeIconBadge(SakinahIcons.CalendarDots, sizeDp = 36)
                            Column {
                                Text(strings.quranStartDateLabel, color = DimensionTokens.SnowWhite, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = SakinahLocalization.digits(startDate.format(dateFmt), lang, arNums),
                                    color = DimensionTokens.Bone.copy(alpha = 0.78f),
                                    fontSize = 12.5.sp
                                )
                            }
                        }
                        Icon(painter = painterResource(id = SakinahIcons.CaretRight), contentDescription = null, tint = DimensionTokens.Ash, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Plan Summary
            val summaryShape = RoundedCornerShape(18.dp)
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(summaryShape)
                    .background(SheetCard)
                    .border(1.dp, SheetBorder, summaryShape)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Text(strings.quranPlanSummaryTitle, color = DimensionTokens.SnowWhite, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = SakinahLocalization.digits(
                        strings.quranPlanSummaryBody(minDaily, maxDaily, endDate.format(endFmt)),
                        lang,
                        arNums
                    ),
                    color = DimensionTokens.Ash,
                    fontSize = 13.sp
                )
            }

            // Khatmah Reminder -> Opens inline Khatmah Reminder sheet right inside Khatmah settings
            val alarmPrefs = settings.alarmPreferences
            val reminderStatus = if (settings.notificationsEnabled && alarmPrefs.khatmahReminderEnabled) {
                val dummy = ZonedDateTime.of(
                    todayDate,
                    LocalTime.of(alarmPrefs.khatmahReminderHour.coerceIn(0, 23), alarmPrefs.khatmahReminderMinute.coerceIn(0, 59)),
                    settings.selectedLocation.zone
                )
                SakinahLocalization.formatTime(dummy, settings.use24HourFormat, lang, arNums)
            } else {
                alarmStrings.statusOff
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(summaryShape)
                    .background(SheetCard)
                    .border(1.dp, SheetBorder, summaryShape)
                    .clickable { showKhatmahReminderSheet = true }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    MonochromeIconBadge(SakinahIcons.Bell, sizeDp = 36)
                    Column {
                        Text(strings.quranKhatmahReminder, color = DimensionTokens.SnowWhite, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                        Text(reminderStatus, color = DimensionTokens.Ash, fontSize = 12.sp)
                    }
                }
                Icon(painter = painterResource(id = SakinahIcons.CaretRight), contentDescription = null, tint = DimensionTokens.Ash, modifier = Modifier.size(18.dp))
            }

            // Start Khatmah CTA
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(DimensionTokens.SnowWhite)
                    .clickable { onStartKhatmah(startPage, durationDays, startDate) }
                    .padding(vertical = 14.dp)
            ) {
                Text(strings.quranBeginKhatmahCta, color = DimensionTokens.Graphite, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    if (showKhatmahReminderSheet && schedule != null) {
        KhatmahReminderModalSheet(
            settings = settings,
            schedule = schedule,
            onDismiss = { showKhatmahReminderSheet = false },
            onEnsureMasterOn = onEnsureMasterNotifications,
            onUpdatePrefs = onUpdateAlarmPreferences
        )
    }

    if (showStartPointPicker) {
        RadioPickerDialog(
            title = strings.quranStartingPoint,
            options = listOf(
                false to strings.quranFromMushafStart,
                true to strings.quranContinueExistingKhatmah
            ),
            selected = fromExisting,
            cancelLabel = strings.cancelLabel,
            onSelect = { fromExisting = it; showStartPointPicker = false },
            onDismiss = { showStartPointPicker = false }
        )
    }

    if (showDurationPicker) {
        val presets = listOf(7, 10, 15, 30, 60)
        RadioPickerDialog(
            title = strings.quranKhatmahDuration,
            options = presets.map { d -> d to SakinahLocalization.digits(strings.quranDurationDaysLabel(d), lang, arNums) } +
                (-1 to strings.quranCustomDuration),
            selected = if (durationDays in presets) durationDays else -1,
            cancelLabel = strings.cancelLabel,
            onSelect = { choice ->
                showDurationPicker = false
                if (choice == -1) {
                    customDaysText = durationDays.toString()
                    showCustomDaysInput = true
                } else {
                    durationDays = choice
                }
            },
            onDismiss = { showDurationPicker = false }
        )
    }

    if (showCustomDaysInput) {
        Dialog(onDismissRequest = { showCustomDaysInput = false }) {
            val shape = RoundedCornerShape(24.dp)
            val parsedDays = (customDaysText.toIntOrNull() ?: durationDays).coerceIn(1, 365)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(SheetSurface)
                    .border(1.dp, SheetBorder, shape)
                    .padding(horizontal = 20.dp, vertical = 22.dp)
            ) {
                Text(
                    text = strings.quranCustomDuration,
                    color = DimensionTokens.SnowWhite,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1D1D1D))
                            .border(1.dp, SheetBorder, CircleShape)
                            .clickable {
                                customDaysText = (parsedDays - 1).coerceAtLeast(1).toString()
                            }
                    ) {
                        Icon(
                            painter = painterResource(id = SakinahIcons.Minus),
                            contentDescription = null,
                            tint = DimensionTokens.SnowWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .width(96.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0E0E0E))
                            .border(1.dp, SheetBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 10.dp, vertical = 12.dp)
                    ) {
                        BasicTextField(
                            value = customDaysText,
                            onValueChange = { customDaysText = it.filter { ch -> ch.isDigit() }.take(3) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            textStyle = TextStyle(
                                color = DimensionTokens.SnowWhite,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            ),
                            cursorBrush = SolidColor(DimensionTokens.SnowWhite),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1D1D1D))
                            .border(1.dp, SheetBorder, CircleShape)
                            .clickable {
                                customDaysText = (parsedDays + 1).coerceAtMost(365).toString()
                            }
                    ) {
                        Icon(
                            painter = painterResource(id = SakinahIcons.Plus),
                            contentDescription = null,
                            tint = DimensionTokens.SnowWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF1C1C1C))
                            .border(1.dp, SheetBorder, RoundedCornerShape(14.dp))
                            .clickable { showCustomDaysInput = false }
                            .padding(vertical = 12.dp)
                    ) {
                        Text(
                            text = strings.cancelLabel,
                            color = DimensionTokens.Bone,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(DimensionTokens.SnowWhite)
                            .clickable {
                                customDaysText.toIntOrNull()?.coerceIn(1, 365)?.let { durationDays = it }
                                showCustomDaysInput = false
                            }
                            .padding(vertical = 12.dp)
                    ) {
                        Text(
                            text = strings.doneLabel,
                            color = DimensionTokens.Graphite,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        MonochromeCalendarDialog(
            title = strings.quranStartDateLabel,
            initialDate = startDate,
            lang = lang,
            arNums = arNums,
            cancelLabel = strings.cancelLabel,
            doneLabel = strings.doneLabel,
            onConfirm = { picked -> startDate = picked; showDatePicker = false },
            onDismiss = { showDatePicker = false }
        )
    }
}

@Composable
private fun MonochromeCalendarDialog(
    title: String,
    initialDate: LocalDate,
    lang: AppLanguage,
    arNums: Boolean,
    cancelLabel: String,
    doneLabel: String,
    onConfirm: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    var displayedMonth by remember { mutableStateOf(YearMonth.from(initialDate)) }
    var selectedDate by remember { mutableStateOf(initialDate) }
    val monthFmt = remember(lang) {
        DateTimeFormatter.ofPattern("MMMM yyyy", if (lang == AppLanguage.ARABIC) Locale("ar") else Locale.US)
    }
    val dayHeaders = if (lang == AppLanguage.ARABIC) {
        listOf("أ", "إ", "ث", "أ", "خ", "ج", "س")
    } else {
        listOf("S", "M", "T", "W", "T", "F", "S")
    }

    Dialog(onDismissRequest = onDismiss) {
        val shape = RoundedCornerShape(24.dp)
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(SheetSurface)
                .border(1.dp, SheetBorder, shape)
                .padding(20.dp)
        ) {
            Text(
                text = title,
                color = DimensionTokens.SnowWhite,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    painter = painterResource(id = SakinahIcons.CaretLeft),
                    contentDescription = null,
                    tint = DimensionTokens.Bone,
                    modifier = Modifier
                        .size(28.dp)
                        .clickable { displayedMonth = displayedMonth.minusMonths(1) }
                )
                Text(
                    text = SakinahLocalization.digits(displayedMonth.atDay(1).format(monthFmt), lang, arNums),
                    color = DimensionTokens.SnowWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
                Icon(
                    painter = painterResource(id = SakinahIcons.CaretRight),
                    contentDescription = null,
                    tint = DimensionTokens.Bone,
                    modifier = Modifier
                        .size(28.dp)
                        .clickable { displayedMonth = displayedMonth.plusMonths(1) }
                )
            }

            // Weekday row
            Row(modifier = Modifier.fillMaxWidth()) {
                dayHeaders.forEach { d ->
                    Text(
                        text = d,
                        color = DimensionTokens.Ash,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Days grid (6 rows × 7 cols)
            val firstDay = displayedMonth.atDay(1)
            val startOffset = firstDay.dayOfWeek.value % 7 // Sun = 0
            val gridStart = firstDay.minusDays(startOffset.toLong())
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (row in 0 until 6) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (col in 0 until 7) {
                            val cellDate = gridStart.plusDays((row * 7 + col).toLong())
                            val inMonth = cellDate.month == displayedMonth.month
                            val isSelected = cellDate == selectedDate
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) DimensionTokens.SnowWhite else Color.Transparent)
                                    .clickable {
                                        selectedDate = cellDate
                                        displayedMonth = YearMonth.from(cellDate)
                                    }
                            ) {
                                Text(
                                    text = SakinahLocalization.digits(cellDate.dayOfMonth.toString(), lang, arNums),
                                    color = when {
                                        isSelected -> DimensionTokens.Graphite
                                        inMonth -> DimensionTokens.SnowWhite
                                        else -> DimensionTokens.Slate
                                    },
                                    fontSize = 13.5.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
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
                    modifier = Modifier
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(DimensionTokens.SnowWhite)
                        .clickable { onConfirm(selectedDate) }
                        .padding(horizontal = 20.dp, vertical = 9.dp)
                ) {
                    Text(doneLabel, color = DimensionTokens.Graphite, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun <T> RadioPickerDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    cancelLabel: String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        val shape = RoundedCornerShape(24.dp)
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(SheetSurface)
                .border(1.dp, SheetBorder, shape)
                .padding(18.dp)
        ) {
            Text(
                text = title,
                color = DimensionTokens.SnowWhite,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp)
            )
            options.forEach { (value, label) ->
                val isSel = value == selected
                val optShape = RoundedCornerShape(14.dp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(optShape)
                        .background(SheetCard)
                        .border(1.dp, if (isSel) DimensionTokens.HairlineStrong else SheetBorder, optShape)
                        .clickable { onSelect(value) }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = label,
                        color = DimensionTokens.SnowWhite,
                        fontSize = 14.5.sp,
                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .border(
                                width = if (isSel) 2.dp else 1.5.dp,
                                color = if (isSel) DimensionTokens.SnowWhite else DimensionTokens.Slate,
                                shape = CircleShape
                            )
                    ) {
                        if (isSel) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(DimensionTokens.SnowWhite)
                            )
                        }
                    }
                }
            }
            Text(
                text = cancelLabel,
                color = DimensionTokens.Ash,
                fontSize = 14.sp,
                modifier = Modifier
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun MushafSelectRow(
    title: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = DimensionTokens.SnowWhite, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(2.dp))
            Text(value, color = DimensionTokens.Bone.copy(alpha = 0.75f), fontSize = 12.5.sp)
        }
        Icon(painter = painterResource(id = SakinahIcons.CaretDown), contentDescription = null, tint = DimensionTokens.Ash, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun MushafToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(vertical = 14.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = DimensionTokens.SnowWhite, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, color = DimensionTokens.Ash, fontSize = 12.sp, lineHeight = 16.sp)
        }
        DimensionCompactToggle(checked = checked, onToggle = onToggle)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MushafTafsirSheet(
    corpus: QuranCorpus,
    repository: QuranRepository,
    ayah: QuranAyah,
    settings: UserSettings,
    onDismiss: () -> Unit
) {
    val lang = settings.language
    val isAr = lang == AppLanguage.ARABIC
    val arNums = settings.useArabicNumerals
    val strings = QuranLocalization.strings(lang)
    val surah = corpus.surah(ayah.surahNumber)
    val context = LocalContext.current
    val quranRepo = remember(context) { QuranPreferencesRepository(context.applicationContext) }
    val savedProgress by quranRepo.progressFlow.collectAsStateWithLifecycle(initialValue = QuranProgressState())
    val sheetScope = rememberCoroutineScope()

    var selectedBook by remember(savedProgress.selectedTafsirBook) {
        mutableStateOf(savedProgress.selectedTafsirBook)
    }
    var showTafsirPicker by remember { mutableStateOf(false) }
    var tafsirText by remember(ayah.key, selectedBook, lang) { mutableStateOf<String?>(null) }
    var loading by remember(ayah.key, selectedBook, lang) { mutableStateOf(true) }
    var hasError by remember(ayah.key, selectedBook, lang) { mutableStateOf(false) }
    var retryTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(ayah.key, selectedBook, lang, retryTick) {
        loading = true
        hasError = false
        val res = repository.fetchTafsir(ayah.surahNumber, ayah.numberInSurah, selectedBook, lang)
        loading = false
        res.onSuccess { tafsirText = it }.onFailure { hasError = true }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SheetSurface,
        contentColor = DimensionTokens.SnowWhite
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp)
        ) {
            val surahTitle = if (isAr) surah?.basicArabicName else surah?.englishName

            // Centered header: Surah · Ayah label + sleek Tafsir book selector pill
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = SakinahLocalization.digits("$surahTitle · ${ayah.surahNumber}:${ayah.numberInSurah}", lang, arNums),
                    color = DimensionTokens.Ash,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(DimensionTokens.RadiusPill))
                        .background(Color.White.copy(alpha = 0.09f))
                        .border(1.dp, SheetBorder, RoundedCornerShape(DimensionTokens.RadiusPill))
                        .clickable { showTafsirPicker = !showTafsirPicker }
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Icon(
                        painter = painterResource(id = SakinahIcons.BookOpenText),
                        contentDescription = null,
                        tint = DimensionTokens.SnowWhite,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = selectedBook.localizedName(lang),
                        color = DimensionTokens.SnowWhite,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        painter = painterResource(
                            id = if (showTafsirPicker) SakinahIcons.CaretUp else SakinahIcons.CaretDown
                        ),
                        contentDescription = null,
                        tint = DimensionTokens.Ash,
                        modifier = Modifier.size(14.dp)
                    )
                }

                AnimatedVisibility(visible = showTafsirPicker) {
                    val otherBooks = TafsirBook.entries.filter { it != selectedBook }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .border(0.75.dp, SheetBorder, RoundedCornerShape(16.dp))
                    ) {
                        otherBooks.forEachIndexed { idx, book ->
                            if (idx > 0) {
                                HorizontalDivider(thickness = 0.75.dp, color = SheetDivider)
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedBook = book
                                        showTafsirPicker = false
                                        sheetScope.launch { quranRepo.setSelectedTafsirBook(book) }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = book.localizedName(lang),
                                    color = DimensionTokens.Bone,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // Framed Quran Ayah card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.045f))
                    .border(0.75.dp, SheetBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = QuranTextNormalizer.formatUthmaniAyahForFont(ayah.arabicText, ayah.numberInSurah),
                        color = DimensionTokens.SnowWhite,
                        fontFamily = UthmanicHafsFontFamily,
                        fontSize = 21.sp,
                        lineHeight = 38.sp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            when {
                loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = DimensionTokens.SnowWhite,
                            strokeWidth = 1.8.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(strings.quranTafsirLoading, color = DimensionTokens.Ash, fontSize = 13.sp)
                    }
                }

                hasError -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(strings.quranTafsirOfflineError, color = DimensionTokens.Ash, fontSize = 13.sp, lineHeight = 19.sp)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(DimensionTokens.RadiusPill))
                                .border(1.dp, SheetBorder, RoundedCornerShape(DimensionTokens.RadiusPill))
                                .clickable { retryTick += 1 }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Icon(painter = painterResource(id = SakinahIcons.ArrowsClockwise), contentDescription = null, tint = DimensionTokens.SnowWhite, modifier = Modifier.size(15.dp))
                            Text(strings.quranRetry, color = DimensionTokens.SnowWhite, fontSize = 12.5.sp)
                        }
                    }
                }

                else -> {
                    CompositionLocalProvider(
                        LocalLayoutDirection provides if (isAr) LayoutDirection.Rtl else LayoutDirection.Ltr
                    ) {
                        Text(
                            text = tafsirText.orEmpty(),
                            color = DimensionTokens.Bone,
                            fontSize = if (isAr) 15.5.sp else 14.5.sp,
                            lineHeight = if (isAr) 29.sp else 24.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuranSearchSheet(
    corpus: QuranCorpus,
    repository: QuranRepository,
    settings: UserSettings,
    onDismiss: () -> Unit,
    onSelectPage: (Int) -> Unit,
    onSelectAyah: (Int, Int) -> Unit
) {
    val lang = settings.language
    val arNums = settings.useArabicNumerals
    val strings = QuranLocalization.strings(lang)

    var query by remember { mutableStateOf("") }
    var result by remember { mutableStateOf(QuranSearchResult()) }

    LaunchedEffect(query) {
        if (query.isBlank()) {
            result = QuranSearchResult()
        } else {
            delay(120)
            result = repository.searchOffline(query)
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SheetSurface,
        contentColor = DimensionTokens.SnowWhite
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 6.dp)
        ) {
            val fieldShape = RoundedCornerShape(14.dp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(fieldShape)
                    .background(Color(0xFF101010))
                    .border(1.dp, SheetBorder, fieldShape)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Icon(painter = painterResource(id = SakinahIcons.MagnifyingGlass), contentDescription = null, tint = DimensionTokens.Ash, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = strings.quranSearchPlaceholder,
                            color = DimensionTokens.Ash.copy(alpha = 0.7f),
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = DimensionTokens.SnowWhite, fontSize = 14.sp),
                        cursorBrush = SolidColor(DimensionTokens.SnowWhite),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotEmpty()) {
                    Icon(
                        painter = painterResource(id = SakinahIcons.Close),
                        contentDescription = null,
                        tint = DimensionTokens.Ash,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { query = "" }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
            ) {
                if (result.directAyahJump != null || result.directPageJump != null) {
                    item(key = "direct_jump") {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(bottom = 10.dp)
                        ) {
                            result.directAyahJump?.let { (s, a) ->
                                QuickPill(
                                    label = SakinahLocalization.digits(strings.quranJumpToAyah(s, a), lang, arNums),
                                    selected = true,
                                    onClick = { onSelectAyah(s, a) }
                                )
                            }
                            result.directPageJump?.let { p ->
                                QuickPill(
                                    label = SakinahLocalization.digits(strings.quranJumpToPage(p), lang, arNums),
                                    selected = result.directAyahJump == null,
                                    onClick = { onSelectPage(p) }
                                )
                            }
                        }
                    }
                }

                itemsIndexed(result.matchingSurahs, key = { _, s -> "s_${s.number}" }) { idx, surah ->
                    BasicSurahRow(
                        surah = surah,
                        lang = lang,
                        arNums = arNums,
                        onClick = { onSelectPage(surah.startPage) }
                    )
                    if (idx < result.matchingSurahs.lastIndex) {
                        HorizontalDivider(thickness = 1.dp, color = SheetDivider)
                    }
                }

                itemsIndexed(result.matchingAyahs, key = { _, a -> "a_${a.key}" }) { _, ayah ->
                    val s = corpus.surah(ayah.surahNumber)
                    val sName = if (lang == AppLanguage.ARABIC) s?.basicArabicName else s?.englishName
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectAyah(ayah.surahNumber, ayah.numberInSurah) }
                            .padding(vertical = 10.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(sName.orEmpty(), color = DimensionTokens.Bone, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                            Text(
                                SakinahLocalization.digits("${ayah.surahNumber}:${ayah.numberInSurah}", lang, arNums),
                                color = DimensionTokens.Ash,
                                fontSize = 11.5.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = ayah.arabicText,
                                color = DimensionTokens.SnowWhite,
                                fontFamily = UthmanicHafsFontFamily,
                                fontSize = 18.sp,
                                lineHeight = 30.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = SheetDivider)
                }

                if (query.isNotBlank() &&
                    result.matchingSurahs.isEmpty() &&
                    result.matchingAyahs.isEmpty() &&
                    result.directPageJump == null &&
                    result.directAyahJump == null
                ) {
                    item(key = "empty") {
                        Text(
                            text = strings.quranNoResults,
                            color = DimensionTokens.Ash,
                            fontSize = 13.5.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionEyebrow(text: String) {
    Text(
        text = text,
        color = DimensionTokens.Ash,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun MonochromeIconBadge(
    @DrawableRes icon: Int,
    sizeDp: Int = 40
) {
    val shape = RoundedCornerShape(11.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.10f))
            .border(1.dp, DimensionTokens.HairlineBorder, shape)
    ) {
        Icon(
            painter = painterResource(id = icon),
            contentDescription = null,
            tint = DimensionTokens.SnowWhite,
            modifier = Modifier.size((sizeDp * 0.48f).dp)
        )
    }
}

/** Clean text-only Quick Access button (no icons or clutter). */
@Composable
private fun QuickAccessTextSegment(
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
private fun BasicSurahRow(
    surah: QuranSurah,
    lang: AppLanguage,
    arNums: Boolean,
    onClick: () -> Unit
) {
    val strings = QuranLocalization.strings(lang)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f)
        ) {
            SurahNumberBadge(SakinahLocalization.digits(surah.number.toString(), lang, arNums))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (lang == AppLanguage.ARABIC) surah.basicArabicName else surah.englishName,
                    color = DimensionTokens.SnowWhite,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = SakinahLocalization.digits(
                        "${strings.quranAyahsCount(surah.ayahCount)} · ${strings.quranPageNumber(surah.startPage)}",
                        lang,
                        arNums
                    ),
                    color = DimensionTokens.Ash,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
        }
        Icon(
            painter = painterResource(id = SakinahIcons.CaretRight),
            contentDescription = null,
            tint = DimensionTokens.Ash,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SurahNumberBadge(text: String) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(36.dp)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.09f))
            .border(1.dp, DimensionTokens.HairlineBorder, shape)
    ) {
        Text(
            text = text,
            color = DimensionTokens.SnowWhite,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun MushafContextRow(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp)
    ) {
        Icon(painter = painterResource(id = icon), contentDescription = null, tint = DimensionTokens.Bone, modifier = Modifier.size(19.dp))
        Text(label, color = DimensionTokens.SnowWhite, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun MushafBottomIconButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Icon(painter = painterResource(id = icon), contentDescription = contentDescription, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun QuickPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(DimensionTokens.RadiusPill)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) DimensionTokens.SnowWhite else Color.Transparent)
            .border(1.dp, if (selected) DimensionTokens.SnowWhite else SheetBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = if (selected) DimensionTokens.Graphite else DimensionTokens.Bone,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun DimensionCompactToggle(
    checked: Boolean,
    onToggle: () -> Unit
) {
    val trackShape = RoundedCornerShape(DimensionTokens.RadiusPill)
    Box(
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
        modifier = Modifier
            .width(46.dp)
            .height(26.dp)
            .clip(trackShape)
            .background(if (checked) DimensionTokens.SnowWhite else Color.White.copy(alpha = 0.14f))
            .border(1.dp, if (checked) DimensionTokens.SnowWhite else SheetBorder, trackShape)
            .clickable(onClick = onToggle)
            .padding(3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(if (checked) DimensionTokens.Graphite else DimensionTokens.Bone)
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun buildAyahShareText(surah: QuranSurah?, ayah: QuranAyah): String {
    val header = if (surah != null) "${surah.englishName} (${surah.basicArabicName}) ${ayah.surahNumber}:${ayah.numberInSurah}" else "${ayah.surahNumber}:${ayah.numberInSurah}"
    return "${ayah.arabicText}\n\n\"${ayah.englishText}\"\n— $header"
}
