package com.sakinah.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sakinah.app.data.preferences.QuranPreferencesRepository
import com.sakinah.app.data.quran.QuranRepository
import com.sakinah.app.domain.model.AppLanguage
import com.sakinah.app.domain.model.QuranAyah
import com.sakinah.app.domain.model.QuranCorpus
import com.sakinah.app.domain.model.QuranProgressState
import com.sakinah.app.domain.model.QuranSurah
import com.sakinah.app.domain.model.QuranTextNormalizer
import com.sakinah.app.domain.model.TafsirBook
import com.sakinah.app.domain.model.UserSettings
import com.sakinah.app.ui.theme.DimensionTokens
import com.sakinah.app.ui.theme.QuranLocalization
import com.sakinah.app.ui.theme.SakinahLocalization
import com.sakinah.app.ui.theme.UthmanicHafsFontFamily
import kotlinx.coroutines.launch

/**
 * Standalone Tafsir browser accessible from the More tab.
 * Lets users browse all 114 Surahs and read any of the 5 Tafsir books
 * (Al-Muyassar, Al-Mukhtasar, Ibn Kathir, Al-Sa'di, Al-Tabari) in the app's language.
 */
@Composable
internal fun TafsirStandalonePage(
    settings: UserSettings,
    isRaining: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val repository = remember(appContext) { QuranRepository(appContext) }
    val quranRepo = remember(appContext) { QuranPreferencesRepository(appContext) }
    val quranProgress by quranRepo.progressFlow.collectAsStateWithLifecycle(initialValue = QuranProgressState())
    val scope = rememberCoroutineScope()

    var corpus by remember { mutableStateOf(QuranRepository.peekCachedCorpus()) }
    LaunchedEffect(Unit) {
        if (corpus == null) {
            corpus = QuranRepository.preload(appContext)
        }
    }

    var selectedSurahNumber by remember { mutableStateOf<Int?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedBook by remember(quranProgress.selectedTafsirBook) {
        mutableStateOf(quranProgress.selectedTafsirBook)
    }

    BackHandler(enabled = selectedSurahNumber != null) {
        selectedSurahNumber = null
    }

    val loadedCorpus = corpus
    if (loadedCorpus == null) {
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

    val activeSurah = selectedSurahNumber?.let { loadedCorpus.surah(it) }
    if (activeSurah == null) {
        TafsirSurahIndexView(
            corpus = loadedCorpus,
            selectedBook = selectedBook,
            searchQuery = searchQuery,
            settings = settings,
            isRaining = isRaining,
            onSearchChange = { searchQuery = it },
            onSelectBook = { book ->
                selectedBook = book
                scope.launch { quranRepo.setSelectedTafsirBook(book) }
            },
            onOpenSurah = { surahNum -> selectedSurahNumber = surahNum },
            onBack = onBack,
            modifier = modifier
        )
    } else {
        TafsirSurahReaderView(
            surah = activeSurah,
            ayahs = loadedCorpus.ayahsForSurah(activeSurah.number),
            repository = repository,
            selectedBook = selectedBook,
            settings = settings,
            isRaining = isRaining,
            onSelectBook = { book ->
                selectedBook = book
                scope.launch { quranRepo.setSelectedTafsirBook(book) }
            },
            onBack = { selectedSurahNumber = null },
            modifier = modifier
        )
    }
}

@Composable
private fun TafsirBookSelectorCard(
    selectedBook: TafsirBook,
    language: AppLanguage,
    isRaining: Boolean,
    onSelectBook: (TafsirBook) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val badgeShape = RoundedCornerShape(12.dp)

    SakinahGlassCard(isRaining = isRaining) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(vertical = 4.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(badgeShape)
                        .background(Color.White.copy(alpha = 0.09f))
                        .border(1.dp, DimensionTokens.HairlineBorder, badgeShape)
                ) {
                    Icon(
                        painter = painterResource(id = SakinahIcons.BookOpenText),
                        contentDescription = null,
                        tint = DimensionTokens.SnowWhite,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedBook.localizedName(language),
                        color = DimensionTokens.SnowWhite,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = selectedBook.localizedDescription(language),
                        color = DimensionTokens.Ash,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    painter = painterResource(
                        id = if (expanded) SakinahIcons.CaretUp else SakinahIcons.CaretDown
                    ),
                    contentDescription = null,
                    tint = DimensionTokens.Ash,
                    modifier = Modifier.size(16.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                val otherBooks = TafsirBook.entries.filter { it != selectedBook }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                ) {
                    otherBooks.forEach { book ->
                        HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    expanded = false
                                    onSelectBook(book)
                                }
                                .padding(vertical = 11.dp)
                        ) {
                            Text(
                                text = book.localizedName(language),
                                color = DimensionTokens.SnowWhite,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = book.localizedDescription(language),
                                color = DimensionTokens.Ash,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TafsirSurahIndexView(
    corpus: QuranCorpus,
    selectedBook: TafsirBook,
    searchQuery: String,
    settings: UserSettings,
    isRaining: Boolean,
    onSearchChange: (String) -> Unit,
    onSelectBook: (TafsirBook) -> Unit,
    onOpenSurah: (Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = settings.language
    val isAr = lang == AppLanguage.ARABIC
    val arNums = settings.useArabicNumerals
    fun dig(s: String): String = SakinahLocalization.digits(s, lang, arNums)

    val filteredSurahs = remember(corpus, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            corpus.surahs
        } else {
            val normQ = QuranTextNormalizer.normalizeArabic(q)
            corpus.surahs.filter { s ->
                s.englishName.lowercase().contains(q) ||
                    s.englishMeaning.lowercase().contains(q) ||
                    s.searchArabicNormalized.contains(normQ) ||
                    s.number.toString() == q
            }
        }
    }

    SettingsSubPageScaffold(
        title = if (isAr) "التفسير" else "Tafsir",
        subtitle = null,
        onBack = onBack,
        modifier = modifier
    ) {
        item(key = "tafsir_book_card") {
            TafsirBookSelectorCard(
                selectedBook = selectedBook,
                language = lang,
                isRaining = isRaining,
                onSelectBook = onSelectBook
            )
        }

        item(key = "tafsir_search") {
            SakinahSearchBar(
                query = searchQuery,
                onQueryChange = onSearchChange,
                placeholder = if (isAr) "ابحث عن سورة أو رقمها…" else "Search surah or number…"
            )
        }

        item(key = "tafsir_surah_list") {
            SakinahGlassCard(
                isRaining = isRaining,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                filteredSurahs.forEachIndexed { idx, surah ->
                    if (idx > 0) {
                        HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                    }
                    val revelationLabel = if (surah.isMeccan) {
                        if (isAr) "مكية" else "Meccan"
                    } else {
                        if (isAr) "مدنية" else "Medinan"
                    }
                    val ayahLabel = if (isAr) {
                        "${dig(surah.ayahCount.toString())} آية"
                    } else {
                        "${surah.ayahCount} ayahs"
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenSurah(surah.number) }
                            .padding(vertical = 13.dp)
                    ) {
                        Text(
                            text = dig(surah.number.toString()),
                            color = DimensionTokens.Ash,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.width(26.dp)
                        )
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (isAr) surah.basicArabicName else surah.englishName,
                                color = DimensionTokens.SnowWhite,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$revelationLabel · $ayahLabel",
                                color = DimensionTokens.Ash,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            painter = painterResource(id = SakinahIcons.CaretRight),
                            contentDescription = null,
                            tint = DimensionTokens.Ash,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TafsirSurahReaderView(
    surah: QuranSurah,
    ayahs: List<QuranAyah>,
    repository: QuranRepository,
    selectedBook: TafsirBook,
    settings: UserSettings,
    isRaining: Boolean,
    onSelectBook: (TafsirBook) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = settings.language
    val isAr = lang == AppLanguage.ARABIC
    val arNums = settings.useArabicNumerals
    fun dig(s: String): String = SakinahLocalization.digits(s, lang, arNums)
    var showBookPickerSheet by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        SettingsSubPageScaffold(
            title = if (isAr) "سورة ${surah.basicArabicName}" else surah.englishName,
            subtitle = if (isAr) "${dig(surah.ayahCount.toString())} آية" else "${surah.englishMeaning} · ${surah.ayahCount} ayahs",
            onBack = onBack,
            modifier = Modifier.fillMaxSize()
        ) {
            items(
                items = ayahs,
                key = { it.key }
            ) { ayah ->
                TafsirAyahCard(
                    ayah = ayah,
                    repository = repository,
                    book = selectedBook,
                    language = lang,
                    useArabicNumerals = arNums,
                    isRaining = isRaining
                )
            }

            item(key = "reader_bottom_spacer") {
                Spacer(modifier = Modifier.height(64.dp))
            }
        }

        // Always-accessible floating Tafsir book switcher while scrolled anywhere in the Surah
        val pillShape = RoundedCornerShape(DimensionTokens.RadiusPill)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
                .clip(pillShape)
                .background(Color(0xEB141414))
                .border(1.dp, DimensionTokens.HairlineStrong, pillShape)
                .clickable { showBookPickerSheet = true }
                .padding(horizontal = 18.dp, vertical = 11.dp)
        ) {
            Icon(
                painter = painterResource(id = SakinahIcons.BookOpenText),
                contentDescription = null,
                tint = DimensionTokens.SnowWhite,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = selectedBook.localizedName(lang),
                color = DimensionTokens.SnowWhite,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                painter = painterResource(id = SakinahIcons.CaretUp),
                contentDescription = null,
                tint = DimensionTokens.Ash,
                modifier = Modifier.size(14.dp)
            )
        }
    }

    if (showBookPickerSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showBookPickerSheet = false },
            sheetState = sheetState,
            containerColor = Color(0xFF141414),
            contentColor = DimensionTokens.SnowWhite
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = if (isAr) "اختر كتاب التفسير" else "Select Tafsir Book",
                    color = DimensionTokens.SnowWhite,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
                TafsirBook.entries.forEachIndexed { idx, book ->
                    if (idx > 0) {
                        HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                    }
                    val isSelected = book == selectedBook
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) Color.White.copy(alpha = 0.08f) else Color.Transparent)
                            .clickable {
                                showBookPickerSheet = false
                                onSelectBook(book)
                            }
                            .padding(horizontal = 12.dp, vertical = 13.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = book.localizedName(lang),
                                color = DimensionTokens.SnowWhite,
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            )
                            Text(
                                text = book.localizedDescription(lang),
                                color = DimensionTokens.Ash,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isSelected) {
                            Icon(
                                painter = painterResource(id = SakinahIcons.Check),
                                contentDescription = null,
                                tint = DimensionTokens.SnowWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TafsirAyahCard(
    ayah: QuranAyah,
    repository: QuranRepository,
    book: TafsirBook,
    language: AppLanguage,
    useArabicNumerals: Boolean,
    isRaining: Boolean
) {
    val isAr = language == AppLanguage.ARABIC
    val qStrings = QuranLocalization.strings(language)
    fun dig(s: String): String = SakinahLocalization.digits(s, language, useArabicNumerals)

    var tafsirText by remember(ayah.key, book, language) { mutableStateOf<String?>(null) }
    var loading by remember(ayah.key, book, language) { mutableStateOf(true) }
    var hasError by remember(ayah.key, book, language) { mutableStateOf(false) }
    var retryTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(ayah.key, book, language, retryTick) {
        loading = true
        hasError = false
        val res = repository.fetchTafsir(ayah.surahNumber, ayah.numberInSurah, book, language)
        loading = false
        res.onSuccess { tafsirText = it }.onFailure { hasError = true }
    }

    SakinahGlassCard(
        isRaining = isRaining,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 18.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            // Subtle Ayah reference label (no heavy pill or repeated book name)
            Text(
                text = dig("${ayah.surahNumber}:${ayah.numberInSurah}"),
                color = DimensionTokens.Ash,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )

            // Clean unboxed Uthmanic Ayah text
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = QuranTextNormalizer.formatUthmaniAyahForFont(ayah.arabicText, ayah.numberInSurah),
                    color = DimensionTokens.SnowWhite,
                    fontFamily = UthmanicHafsFontFamily,
                    fontSize = 22.sp,
                    lineHeight = 40.sp,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)

            when {
                loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        CircularProgressIndicator(
                            color = DimensionTokens.SnowWhite,
                            strokeWidth = 1.8.dp,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = qStrings.quranTafsirLoading,
                            color = DimensionTokens.Ash,
                            fontSize = 13.sp
                        )
                    }
                }

                hasError -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = qStrings.quranTafsirOfflineError,
                            color = DimensionTokens.Ash,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        val pillShape = RoundedCornerShape(DimensionTokens.RadiusPill)
                        Box(
                            modifier = Modifier
                                .clip(pillShape)
                                .border(1.dp, DimensionTokens.HairlineBorder, pillShape)
                                .clickable { retryTick += 1 }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = qStrings.quranRetry,
                                color = DimensionTokens.SnowWhite,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                else -> {
                    TafsirRichText(
                        text = tafsirText.orEmpty(),
                        isArabic = isAr,
                        collapsible = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
