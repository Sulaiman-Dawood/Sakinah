package com.sakinah.app.ui.components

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakinah.app.data.quran.QuranAudioState
import com.sakinah.app.domain.model.AppLanguage
import com.sakinah.app.domain.model.AudioRepeatMode
import com.sakinah.app.domain.model.QuranCorpus
import com.sakinah.app.domain.model.QuranReciter
import com.sakinah.app.domain.model.QuranReciterCatalog
import com.sakinah.app.domain.model.QuranTextNormalizer
import com.sakinah.app.domain.model.RecitationStyle
import com.sakinah.app.domain.model.UserSettings
import com.sakinah.app.ui.theme.DimensionTokens
import com.sakinah.app.ui.theme.InterDisplayFontFamily
import com.sakinah.app.ui.theme.InterFontFamily
import com.sakinah.app.ui.theme.QuranLocalization
import com.sakinah.app.ui.theme.SakinahLocalization

private val ReciterSheetSurface = Color(0xFF121212)
private val ReciterSheetCard = Color(0xFF1E1E1E)
private val ReciterSheetBorder = Color(0xFF2D2D2D)
private val ReciterSheetDivider = Color(0xFF262626)

internal fun QuranReciter.displayName(lang: AppLanguage): String =
    if (lang == AppLanguage.ARABIC) arabicName else englishName

internal fun QuranReciter.styleLabel(lang: AppLanguage): String {
    val strings = QuranLocalization.strings(lang)
    return when (style) {
        RecitationStyle.MURATTAL -> strings.quranStyleMurattal
        RecitationStyle.MUJAWWAD -> strings.quranStyleMujawwad
    }
}

private fun formatSpeedLabel(speed: Float): String = when {
    speed < 0.9f -> "0.75×"
    speed < 1.15f -> "1×"
    speed < 1.4f -> "1.25×"
    else -> "1.5×"
}

/**
 * Dedicated monochrome Reciters & Surah Listening Screen opened from the Quran tab.
 */
@Composable
internal fun QuranRecitersScreen(
    corpus: QuranCorpus,
    selectedReciter: QuranReciter,
    audioState: QuranAudioState,
    settings: UserSettings,
    isRaining: Boolean,
    onBack: () -> Unit,
    onSelectReciter: (QuranReciter) -> Unit,
    onPlaySurah: (Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onOpenInMushaf: (Int, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = settings.language
    val arNums = settings.useArabicNumerals
    val strings = QuranLocalization.strings(lang)
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Reciters, 1 = Surahs
    var query by remember { mutableStateOf("") }

    val filteredReciters = remember(query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) {
            QuranReciterCatalog.reciters
        } else {
            val normQ = QuranTextNormalizer.normalizeArabic(q)
            QuranReciterCatalog.reciters.filter { r ->
                r.englishName.lowercase().contains(q) ||
                    QuranTextNormalizer.normalizeArabic(r.arabicName).contains(normQ)
            }
        }
    }

    val filteredSurahs = remember(query, corpus) {
        val q = query.trim().lowercase()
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

    LazyColumn(
        contentPadding = PaddingValues(
            top = 24.dp,
            bottom = if (audioState.isActive) 210.dp else 132.dp,
            start = 20.dp,
            end = 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        // Header row
        item(key = "reciters_header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, DimensionTokens.HairlineBorder, CircleShape)
                        .clickable(onClick = onBack)
                ) {
                    Icon(
                        painter = painterResource(id = SakinahIcons.ArrowLeft),
                        contentDescription = null,
                        tint = DimensionTokens.SnowWhite,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Text(
                    text = strings.quranRecitersTitle,
                    color = DimensionTokens.SnowWhite,
                    fontFamily = InterDisplayFontFamily,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.4).sp
                )
            }
        }

        // Active reciter summary card
        item(key = "active_reciter_banner") {
            SakinahGlassCard(isRaining = isRaining, modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.10f))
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
                                text = strings.quranReciterLabel,
                                color = DimensionTokens.Ash,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = selectedReciter.displayName(lang),
                                color = DimensionTokens.SnowWhite,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = selectedReciter.styleLabel(lang),
                                color = DimensionTokens.Ash,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(DimensionTokens.SnowWhite)
                            .clickable {
                                if (audioState.isActive && audioState.reciter.id == selectedReciter.id) {
                                    onTogglePlayPause()
                                } else {
                                    onPlaySurah(audioState.currentAyah?.surahNumber ?: 1)
                                }
                            }
                    ) {
                        if (audioState.isBuffering) {
                            CircularProgressIndicator(
                                color = DimensionTokens.Graphite,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(
                                painter = painterResource(
                                    id = if (audioState.isPlaying) SakinahIcons.PauseFill else SakinahIcons.PlayFill
                                ),
                                contentDescription = strings.quranPlayAction,
                                tint = DimensionTokens.Graphite,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Two-tab segmented pill: Reciters | Surahs
        item(key = "reciters_tabs") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val tabs = listOf(
                    0 to strings.quranRecitersTitle,
                    1 to strings.quranListenTabSurahs
                )
                tabs.forEach { (idx, label) ->
                    val selected = activeTab == idx
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (selected) DimensionTokens.SnowWhite else Color.White.copy(alpha = 0.08f)
                            )
                            .border(
                                1.dp,
                                if (selected) DimensionTokens.SnowWhite else DimensionTokens.HairlineBorder,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                activeTab = idx
                                query = ""
                            }
                            .padding(vertical = 10.dp)
                    ) {
                        Text(
                            text = label,
                            color = if (selected) DimensionTokens.Graphite else DimensionTokens.Bone,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Search input
        item(key = "reciters_search") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, DimensionTokens.HairlineBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 11.dp)
            ) {
                Icon(
                    painter = painterResource(id = SakinahIcons.MagnifyingGlass),
                    contentDescription = null,
                    tint = DimensionTokens.Ash,
                    modifier = Modifier.size(16.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = if (activeTab == 0) strings.quranRecitersSearchHint else strings.quranSearchPlaceholder,
                            color = DimensionTokens.Ash,
                            fontSize = 13.5.sp
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = DimensionTokens.SnowWhite,
                            fontFamily = InterFontFamily,
                            fontSize = 14.sp
                        ),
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
                            .size(15.dp)
                            .clickable { query = "" }
                    )
                }
            }
        }

        // Content card: Reciters or Surahs
        if (activeTab == 0) {
            item(key = "reciters_list_card") {
                SakinahGlassCard(isRaining = isRaining, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        filteredReciters.forEachIndexed { idx, reciter ->
                            val isSelected = reciter.id == selectedReciter.id
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectReciter(reciter)
                                        activeTab = 1
                                        query = ""
                                    }
                                    .padding(vertical = 12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = reciter.displayName(lang),
                                        color = DimensionTokens.SnowWhite,
                                        fontSize = 15.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = reciter.styleLabel(lang),
                                        color = DimensionTokens.Ash,
                                        fontSize = 12.sp
                                    )
                                }
                                if (isSelected) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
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
                                    Icon(
                                        painter = painterResource(id = SakinahIcons.CaretRight),
                                        contentDescription = null,
                                        tint = DimensionTokens.Ash,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            if (idx < filteredReciters.lastIndex) {
                                HorizontalDivider(thickness = 1.dp, color = DimensionTokens.HairlineDivider)
                            }
                        }
                    }
                }
            }
        } else {
            item(key = "reciter_surahs_list_card") {
                SakinahGlassCard(isRaining = isRaining, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        filteredSurahs.forEachIndexed { idx, surah ->
                            val isCurrentSurah = audioState.isActive && audioState.currentAyah?.surahNumber == surah.number
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (isCurrentSurah) onTogglePlayPause() else onPlaySurah(surah.number)
                                    }
                                    .padding(vertical = 11.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (isCurrentSurah) DimensionTokens.SnowWhite
                                                else Color.White.copy(alpha = 0.09f)
                                            )
                                            .border(1.dp, DimensionTokens.HairlineBorder, RoundedCornerShape(10.dp))
                                    ) {
                                        Text(
                                            text = SakinahLocalization.digits(surah.number.toString(), lang, arNums),
                                            color = if (isCurrentSurah) DimensionTokens.Graphite else DimensionTokens.SnowWhite,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (lang == AppLanguage.ARABIC) surah.basicArabicName else surah.englishName,
                                            color = DimensionTokens.SnowWhite,
                                            fontSize = 15.sp,
                                            fontWeight = if (isCurrentSurah) FontWeight.SemiBold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = SakinahLocalization.digits(
                                                "${strings.quranAyahsCount(surah.ayahCount)} · ${strings.quranPageNumber(surah.startPage)}",
                                                lang,
                                                arNums
                                            ),
                                            color = DimensionTokens.Ash,
                                            fontSize = 12.sp
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.08f))
                                            .clickable { onOpenInMushaf(surah.startPage, null) }
                                    ) {
                                        Icon(
                                            painter = painterResource(id = SakinahIcons.BookOpenText),
                                            contentDescription = strings.quranOpenInMushaf,
                                            tint = DimensionTokens.Bone,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isCurrentSurah) DimensionTokens.SnowWhite
                                                else Color.White.copy(alpha = 0.12f)
                                            )
                                            .clickable {
                                                if (isCurrentSurah) onTogglePlayPause() else onPlaySurah(surah.number)
                                            }
                                    ) {
                                        Icon(
                                            painter = painterResource(
                                                id = if (isCurrentSurah && audioState.isPlaying) SakinahIcons.PauseFill else SakinahIcons.PlayFill
                                            ),
                                            contentDescription = strings.quranPlayAction,
                                            tint = if (isCurrentSurah) DimensionTokens.Graphite else DimensionTokens.SnowWhite,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                            if (idx < filteredSurahs.lastIndex) {
                                HorizontalDivider(thickness = 1.dp, color = DimensionTokens.HairlineDivider)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Searchable monochrome bottom sheet to switch reciters from Mushaf Settings or the Mini-Player.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReciterPickerSheet(
    selectedReciterId: String,
    settings: UserSettings,
    onSelectReciter: (QuranReciter) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = settings.language
    val strings = QuranLocalization.strings(lang)
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) QuranReciterCatalog.reciters
        else {
            val normQ = QuranTextNormalizer.normalizeArabic(q)
            QuranReciterCatalog.reciters.filter { r ->
                r.englishName.lowercase().contains(q) ||
                    QuranTextNormalizer.normalizeArabic(r.arabicName).contains(normQ)
            }
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ReciterSheetSurface,
        contentColor = DimensionTokens.SnowWhite
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = strings.quranRecitersTitle,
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
                        .size(21.dp)
                        .clickable(onClick = onDismiss)
                )
            }

            // Search box
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ReciterSheetCard)
                    .border(1.dp, ReciterSheetBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Icon(
                    painter = painterResource(id = SakinahIcons.MagnifyingGlass),
                    contentDescription = null,
                    tint = DimensionTokens.Ash,
                    modifier = Modifier.size(16.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = strings.quranRecitersSearchHint,
                            color = DimensionTokens.Ash,
                            fontSize = 13.5.sp
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = DimensionTokens.SnowWhite,
                            fontFamily = InterFontFamily,
                            fontSize = 14.sp
                        ),
                        cursorBrush = SolidColor(DimensionTokens.SnowWhite),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            val listShape = RoundedCornerShape(18.dp)
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp)
                    .clip(listShape)
                    .background(ReciterSheetCard)
                    .border(1.dp, ReciterSheetBorder, listShape),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
            ) {
                itemsIndexed(filtered, key = { _, r -> r.id }) { idx, reciter ->
                    val isSelected = reciter.id == selectedReciterId
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectReciter(reciter)
                                onDismiss()
                            }
                            .padding(vertical = 13.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = reciter.displayName(lang),
                                color = DimensionTokens.SnowWhite,
                                fontSize = 14.5.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = reciter.styleLabel(lang),
                                color = DimensionTokens.Ash,
                                fontSize = 12.sp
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
                    if (idx < filtered.lastIndex) {
                        HorizontalDivider(thickness = 1.dp, color = ReciterSheetDivider)
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

/**
 * Slim monochrome Quran audio mini-player docked above the Mushaf bottom bar or floating above
 * the main bottom nav bar on Quran Home / Reciters.
 */
@Composable
internal fun QuranMiniPlayerBar(
    corpus: QuranCorpus,
    audioState: QuranAudioState,
    settings: UserSettings,
    surfaceColor: Color = Color(0xF0171717),
    borderColor: Color = Color(0xFF2C2C2C),
    inkColor: Color = DimensionTokens.SnowWhite,
    mutedInkColor: Color = DimensionTokens.Ash,
    showOpenMushafAction: Boolean = false,
    onOpenReciterPicker: () -> Unit,
    onOpenInMushaf: ((Int, String?) -> Unit)? = null,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onCycleSpeed: () -> Unit,
    onCycleRepeat: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = settings.language
    val arNums = settings.useArabicNumerals
    val strings = QuranLocalization.strings(lang)
    val ayah = audioState.currentAyah ?: return
    val surah = corpus.surah(ayah.surahNumber)
    val surahTitle = if (lang == AppLanguage.ARABIC) {
        surah?.basicArabicName ?: ""
    } else {
        surah?.englishName ?: ""
    }
    val ayahText = SakinahLocalization.digits(
        "$surahTitle · ${strings.quranAyahLabel(ayah.numberInSurah)}",
        lang,
        arNums
    )
    val repeatBadge = when (audioState.repeatMode) {
        AudioRepeatMode.OFF -> null
        AudioRepeatMode.AYAH -> SakinahLocalization.digits("1", lang, arNums)
        AudioRepeatMode.PAGE -> if (lang == AppLanguage.ARABIC) "ص" else "P"
    }

    val shape = RoundedCornerShape(20.dp)
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(surfaceColor)
            .border(1.dp, borderColor, shape)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        // Top row: Reciter selector + Surah/Ayah + optional Open Mushaf + Close
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenReciterPicker)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = audioState.reciter.displayName(lang),
                        color = inkColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        painter = painterResource(id = SakinahIcons.CaretDown),
                        contentDescription = null,
                        tint = mutedInkColor,
                        modifier = Modifier.size(12.dp)
                    )
                }
                Text(
                    text = if (audioState.hasError) strings.quranAudioOfflineError else ayahText,
                    color = mutedInkColor,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (showOpenMushafAction && onOpenInMushaf != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(inkColor.copy(alpha = 0.09f))
                            .clickable { onOpenInMushaf(ayah.page, ayah.key) }
                    ) {
                        Icon(
                            painter = painterResource(id = SakinahIcons.BookOpenText),
                            contentDescription = strings.quranOpenInMushaf,
                            tint = inkColor,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClose)
                ) {
                    Icon(
                        painter = painterResource(id = SakinahIcons.Close),
                        contentDescription = null,
                        tint = mutedInkColor,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        // Bottom row: Repeat · Prev · Play/Pause · Next · Speed
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Repeat mode
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (audioState.repeatMode != AudioRepeatMode.OFF) inkColor.copy(alpha = 0.14f)
                        else Color.Transparent
                    )
                    .clickable(onClick = onCycleRepeat)
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        painter = painterResource(id = SakinahIcons.Repeat),
                        contentDescription = null,
                        tint = if (audioState.repeatMode != AudioRepeatMode.OFF) inkColor else mutedInkColor,
                        modifier = Modifier.size(16.dp)
                    )
                    if (repeatBadge != null) {
                        Text(
                            text = repeatBadge,
                            color = inkColor,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Transport: Prev / Play-Pause / Next
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onPrevious)
                ) {
                    Icon(
                        painter = painterResource(id = SakinahIcons.SkipBackFill),
                        contentDescription = null,
                        tint = inkColor,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(inkColor)
                        .clickable(onClick = onTogglePlayPause)
                ) {
                    if (audioState.isBuffering) {
                        CircularProgressIndicator(
                            color = surfaceColor.copy(alpha = 1f),
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            painter = painterResource(
                                id = if (audioState.isPlaying) SakinahIcons.PauseFill else SakinahIcons.PlayFill
                            ),
                            contentDescription = strings.quranPlayAction,
                            tint = surfaceColor.copy(alpha = 1f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onNext)
                ) {
                    Icon(
                        painter = painterResource(id = SakinahIcons.SkipForwardFill),
                        contentDescription = null,
                        tint = inkColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Playback speed chip
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (audioState.speed != 1.0f) inkColor.copy(alpha = 0.14f)
                        else Color.Transparent
                    )
                    .clickable(onClick = onCycleSpeed)
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text(
                    text = SakinahLocalization.digits(formatSpeedLabel(audioState.speed), lang, arNums),
                    color = if (audioState.speed != 1.0f) inkColor else mutedInkColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
