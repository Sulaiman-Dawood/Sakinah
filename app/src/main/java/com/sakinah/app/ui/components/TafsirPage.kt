package com.sakinah.app.ui.components

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.SolidColor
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
private fun TafsirBookSelectorRow(
    selectedBook: TafsirBook,
    language: AppLanguage,
    onSelectBook: (TafsirBook) -> Unit
) {
    val pillShape = RoundedCornerShape(DimensionTokens.RadiusPill)
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(TafsirBook.entries, key = { it.id }) { book ->
            val selected = book == selectedBook
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(pillShape)
                    .background(if (selected) DimensionTokens.SnowWhite else DimensionTokens.GlassCardComposite)
                    .border(
                        width = 1.dp,
                        color = if (selected) DimensionTokens.SnowWhite else DimensionTokens.HairlineBorder,
                        shape = pillShape
                    )
                    .clickable { onSelectBook(book) }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = book.localizedName(language),
                    color = if (selected) DimensionTokens.Graphite else DimensionTokens.Bone,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun EnglishTafsirWarningBanner() {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DimensionTokens.GlassCardComposite)
            .border(1.dp, DimensionTokens.HairlineBorder, shape)
            .padding(horizontal = 14.dp, vertical = 11.dp)
    ) {
        Text(
            text = TafsirBook.ENGLISH_DISCLAIMER,
            color = DimensionTokens.Ash,
            fontSize = 12.sp,
            lineHeight = 18.sp
        )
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
                    s.searchArabicNormalized.contains(normQ) ||
                    s.number.toString() == q
            }
        }
    }

    SettingsSubPageScaffold(
        title = if (isAr) "التفسير" else "Tafsir",
        subtitle = selectedBook.localizedName(lang),
        onBack = onBack,
        modifier = modifier
    ) {
        item(key = "tafsir_books_row") {
            TafsirBookSelectorRow(
                selectedBook = selectedBook,
                language = lang,
                onSelectBook = onSelectBook
            )
        }

        if (!isAr) {
            item(key = "tafsir_en_warning") {
                EnglishTafsirWarningBanner()
            }
        }

        item(key = "tafsir_search") {
            val searchShape = RoundedCornerShape(16.dp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(searchShape)
                    .background(DimensionTokens.GlassCardComposite)
                    .border(1.dp, DimensionTokens.HairlineBorder, searchShape)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Icon(
                    painter = painterResource(id = SakinahIcons.MagnifyingGlass),
                    contentDescription = null,
                    tint = DimensionTokens.Ash,
                    modifier = Modifier.size(16.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = if (isAr) "ابحث عن سورة…" else "Search surah…",
                            color = DimensionTokens.Ash,
                            fontSize = 14.sp
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = DimensionTokens.SnowWhite,
                            fontSize = 14.sp
                        ),
                        cursorBrush = SolidColor(DimensionTokens.SnowWhite),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item(key = "tafsir_surahs_card") {
            SettingsGroupCard(
                title = if (isAr) "السور" else "Surahs",
                isRaining = isRaining
            ) {
                filteredSurahs.forEachIndexed { idx, surah ->
                    if (idx > 0) SettingsRowDivider()
                    val numShape = RoundedCornerShape(10.dp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenSurah(surah.number) }
                            .padding(vertical = 12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(numShape)
                                .background(Color.White.copy(alpha = 0.07f))
                                .border(0.75.dp, DimensionTokens.HairlineDivider, numShape)
                        ) {
                            Text(
                                text = dig(surah.number.toString()),
                                color = DimensionTokens.SnowWhite,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isAr) surah.basicArabicName else surah.englishName,
                                color = DimensionTokens.SnowWhite,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isAr) {
                                    "${dig(surah.ayahCount.toString())} آية"
                                } else {
                                    "${surah.ayahCount} ayahs"
                                },
                                color = DimensionTokens.Ash,
                                fontSize = 12.sp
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
            }
        }
    }
}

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

    SettingsSubPageScaffold(
        title = if (isAr) "سورة ${surah.basicArabicName}" else surah.englishName,
        subtitle = "${selectedBook.localizedName(lang)} · ${
            if (isAr) "${dig(surah.ayahCount.toString())} آية" else "${surah.ayahCount} ayahs"
        }",
        onBack = onBack,
        modifier = modifier
    ) {
        item(key = "reader_books_row") {
            TafsirBookSelectorRow(
                selectedBook = selectedBook,
                language = lang,
                onSelectBook = onSelectBook
            )
        }

        if (!isAr) {
            item(key = "reader_en_warning") {
                EnglishTafsirWarningBanner()
            }
        }

        items(
            items = ayahs,
            key = { "${it.key}_${selectedBook.id}_${lang.name}" }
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

    SakinahGlassCard(isRaining = isRaining) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                val badgeShape = RoundedCornerShape(DimensionTokens.RadiusPill)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(badgeShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(0.75.dp, DimensionTokens.HairlineDivider, badgeShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = dig("${ayah.surahNumber}:${ayah.numberInSurah}"),
                        color = DimensionTokens.SnowWhite,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = book.localizedName(language),
                    color = DimensionTokens.Ash,
                    fontSize = 11.5.sp
                )
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = "${ayah.arabicText} ${QuranTextNormalizer.formatAyahMedallion(ayah.numberInSurah)}",
                    color = DimensionTokens.SnowWhite,
                    fontFamily = UthmanicHafsFontFamily,
                    fontSize = 21.sp,
                    lineHeight = 36.sp,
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
                            fontSize = 12.5.sp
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
                            fontSize = 12.5.sp,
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
                    CompositionLocalProvider(
                        LocalLayoutDirection provides if (isAr) LayoutDirection.Rtl else LayoutDirection.Ltr
                    ) {
                        Text(
                            text = tafsirText.orEmpty(),
                            color = DimensionTokens.Bone,
                            fontSize = if (isAr) 15.sp else 13.5.sp,
                            lineHeight = if (isAr) 26.sp else 21.sp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
