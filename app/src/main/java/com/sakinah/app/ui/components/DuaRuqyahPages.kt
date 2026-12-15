package com.sakinah.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakinah.app.domain.model.AppLanguage
import com.sakinah.app.domain.model.DuaCategory
import com.sakinah.app.domain.model.DuaRuqyahCatalog
import com.sakinah.app.domain.model.DuaSectionGroup
import com.sakinah.app.domain.model.RuqyahCollection
import com.sakinah.app.domain.model.SupplicationEntry
import com.sakinah.app.ui.theme.DimensionTokens
import com.sakinah.app.ui.theme.InterDisplayFontFamily
import com.sakinah.app.ui.theme.SakinahLocalization

@DrawableRes
private fun duaRuqyahIcon(key: String): Int = when (key) {
    "heart" -> SakinahIcons.Heart
    "book" -> SakinahIcons.BookOpenText
    "users" -> SakinahIcons.Users
    "compass" -> SakinahIcons.Compass
    "refresh" -> SakinahIcons.ArrowsClockwise
    "shield" -> SakinahIcons.ShieldCheck
    "heartbeat" -> SakinahIcons.Heartbeat
    "prayer" -> SakinahIcons.HandsPraying
    else -> SakinahIcons.Heart
}

/**
 * Categorized Dua directory & Athkar-style tappable card reader in Sakinah monochrome frosted glass.
 */
@Composable
fun DuaPage(
    language: AppLanguage,
    useArabicNumerals: Boolean,
    isRaining: Boolean,
    isActive: Boolean = true,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isAr = language == AppLanguage.ARABIC
    var searchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var openCategory by remember { mutableStateOf<DuaCategory?>(null) }

    val remainingMap = remember { mutableStateMapOf<String, Int>() }
    val indexMap = remember { mutableStateMapOf<String, Int>() }
    val completedMap = remember { mutableStateMapOf<String, Boolean>() }

    BackHandler(enabled = isActive && (openCategory != null || searchVisible)) {
        if (openCategory != null) {
            openCategory = null
        } else {
            searchVisible = false
            searchQuery = ""
        }
    }

    Crossfade(
        targetState = openCategory,
        label = "dua_crossfade",
        modifier = modifier.fillMaxSize()
    ) { active ->
        if (active == null) {
            val q = searchQuery.trim().lowercase()
            val grouped = remember(q, language) {
                DuaSectionGroup.entries.mapNotNull { grp ->
                    val groupLabel = grp.localizedTitle(language).lowercase()
                    val matched = DuaRuqyahCatalog.duaCategories.filter { cat ->
                        cat.group == grp && (
                            q.isEmpty() ||
                                cat.titleEn.lowercase().contains(q) ||
                                cat.titleAr.contains(q) ||
                                groupLabel.contains(q) ||
                                cat.items.any { it.arabicText.contains(q) }
                            )
                    }
                    if (matched.isEmpty()) null else grp to matched
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 24.dp, bottom = 122.dp, start = 18.dp, end = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header: Back + Dua + Search toggle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                ) {
                    HeaderIconCircleButton(iconRes = SakinahIcons.CaretLeft, onClick = onBack)
                    Text(
                        text = if (isAr) "الأدعية" else "Dua",
                        color = DimensionTokens.SnowWhite,
                        fontFamily = InterDisplayFontFamily,
                        fontSize = 30.sp,
                        lineHeight = 34.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.sp,
                        modifier = Modifier.weight(1f)
                    )
                    HeaderIconCircleButton(
                        iconRes = if (searchVisible) SakinahIcons.Close else SakinahIcons.MagnifyingGlass,
                        onClick = {
                            searchVisible = !searchVisible
                            if (!searchVisible) searchQuery = ""
                        }
                    )
                }

                if (searchVisible) {
                    val searchShape = RoundedCornerShape(DimensionTokens.RadiusUi)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(searchShape)
                            .background(DimensionTokens.Graphite.copy(alpha = 0.52f))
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
                                    text = if (isAr) "ابحث في الأدعية..." else "Search supplications...",
                                    color = DimensionTokens.Ash,
                                    fontSize = 14.sp
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(color = DimensionTokens.SnowWhite, fontSize = 14.sp),
                                cursorBrush = SolidColor(DimensionTokens.SnowWhite),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                grouped.forEach { (group, categories) ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = group.localizedTitle(language),
                            color = DimensionTokens.Ash,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                        SakinahGlassCard(isRaining = isRaining) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                categories.forEachIndexed { idx, cat ->
                                    if (idx > 0) {
                                        HorizontalDivider(thickness = 1.dp, color = DimensionTokens.HairlineDivider)
                                    }
                                    CategoryIconChevronRow(
                                        iconRes = duaRuqyahIcon(cat.iconKey),
                                        title = cat.localizedTitle(language),
                                        subtitle = null,
                                        onClick = {
                                            if (completedMap[cat.id] == true) {
                                                cat.items.forEach { remainingMap[it.id] = it.repeatCount }
                                                indexMap[cat.id] = 0
                                                completedMap[cat.id] = false
                                            }
                                            openCategory = cat
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val idx = (indexMap[active.id] ?: 0).coerceIn(0, active.items.lastIndex)
            val isCompleted = completedMap[active.id] == true
            SupplicationCardReaderView(
                collectionTitle = active.localizedTitle(language),
                completionSubtitle = if (isAr) "تقبل الله دعاءك." else "May Allah accept your Dua.",
                items = active.items,
                currentIndex = idx,
                isCompleted = isCompleted,
                language = language,
                useArabicNumerals = useArabicNumerals,
                isRaining = isRaining,
                remainingForItem = { entry -> remainingMap[entry.id] ?: entry.repeatCount },
                onTapCard = {
                    val entry = active.items[idx]
                    val current = remainingMap[entry.id] ?: entry.repeatCount
                    if (entry.repeatCount > 1 && current > 1) {
                        remainingMap[entry.id] = current - 1
                    } else {
                        remainingMap[entry.id] = 0
                        if (idx < active.items.lastIndex) {
                            indexMap[active.id] = idx + 1
                        } else {
                            completedMap[active.id] = true
                        }
                    }
                },
                onNext = {
                    if (idx < active.items.lastIndex) {
                        indexMap[active.id] = idx + 1
                    } else {
                        completedMap[active.id] = true
                    }
                },
                onPrevious = {
                    if (idx > 0) {
                        val prevIdx = idx - 1
                        val prevEntry = active.items[prevIdx]
                        if ((remainingMap[prevEntry.id] ?: prevEntry.repeatCount) <= 0) {
                            remainingMap[prevEntry.id] = prevEntry.repeatCount
                        }
                        indexMap[active.id] = prevIdx
                    }
                },
                onResetCollection = {
                    active.items.forEach { remainingMap[it.id] = it.repeatCount }
                    indexMap[active.id] = 0
                    completedMap[active.id] = false
                },
                onDoneAndBack = {
                    active.items.forEach { remainingMap[it.id] = it.repeatCount }
                    indexMap[active.id] = 0
                    completedMap[active.id] = false
                    openCategory = null
                },
                onBack = { openCategory = null }
            )
        }
    }
}

/**
 * Ruqyah screen matching the reference structure in Sakinah monochrome frosted glass:
 * - Resume reading card
 * - Reading section (For yourself / For others / For a child / Remembrance for pain)
 * - Quick section (Verses and duas / Sleep Athkar shortcut)
 * - Athkar-style tappable card reader for every Ruqyah collection
 */
@Composable
fun RuqyahPage(
    language: AppLanguage,
    useArabicNumerals: Boolean,
    isRaining: Boolean,
    isActive: Boolean = true,
    onOpenSleepAthkar: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isAr = language == AppLanguage.ARABIC
    var openCollection by remember { mutableStateOf<RuqyahCollection?>(null) }
    var showInfoDialog by remember { mutableStateOf(false) }

    val remainingMap = remember { mutableStateMapOf<String, Int>() }
    val indexMap = remember { mutableStateMapOf<String, Int>() }
    val completedMap = remember { mutableStateMapOf<String, Boolean>() }

    var lastReadCollectionId by remember { mutableStateOf("ruqyah_self") }
    var lastReadItemIndex by remember { mutableIntStateOf(0) }

    val resumeCollection = remember(lastReadCollectionId) {
        DuaRuqyahCatalog.ruqyahCollections.firstOrNull { it.id == lastReadCollectionId }
            ?: DuaRuqyahCatalog.ruqyahCollections.first()
    }
    val resumeItem = resumeCollection.items[lastReadItemIndex.coerceIn(0, resumeCollection.items.lastIndex)]

    BackHandler(enabled = isActive && openCollection != null) {
        openCollection = null
    }

    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            containerColor = Color(0xFF161616),
            titleContentColor = DimensionTokens.SnowWhite,
            textContentColor = DimensionTokens.Bone,
            shape = RoundedCornerShape(DimensionTokens.RadiusCard),
            title = {
                Text(
                    text = if (isAr) "آداب الرقية الشرعية" else "About Ruqyah",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(
                    text = if (isAr) {
                        "الرقية الشرعية قراءة آيات من القرآن الكريم وأدعية نبوية صحيحة بيقين وتوكل على الله وحده أنه الشافي المعافي."
                    } else {
                        "Prophetic Ruqyah consists of reciting Quranic verses and authentic Sunnah supplications with full trust that healing comes from Allah alone."
                    },
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(DimensionTokens.RadiusPill))
                        .background(DimensionTokens.SnowWhite)
                        .clickable { showInfoDialog = false }
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = if (isAr) "حسناً" else "Got it",
                        color = DimensionTokens.Graphite,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        )
    }

    Crossfade(
        targetState = openCollection,
        label = "ruqyah_crossfade",
        modifier = modifier.fillMaxSize()
    ) { active ->
        if (active == null) {
            val readingList = remember { DuaRuqyahCatalog.ruqyahCollections.take(4) }
            val versesCollection = remember { DuaRuqyahCatalog.ruqyahCollections.last() }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 24.dp, bottom = 122.dp, start = 18.dp, end = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header: Back + Ruqyah + Info
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                ) {
                    HeaderIconCircleButton(iconRes = SakinahIcons.CaretLeft, onClick = onBack)
                    Text(
                        text = if (isAr) "الرقية الشرعية" else "Ruqyah",
                        color = DimensionTokens.SnowWhite,
                        fontFamily = InterDisplayFontFamily,
                        fontSize = 30.sp,
                        lineHeight = 34.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.sp,
                        modifier = Modifier.weight(1f)
                    )
                    val infoShape = RoundedCornerShape(DimensionTokens.RadiusPill)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(infoShape)
                            .background(DimensionTokens.Graphite.copy(alpha = 0.55f))
                            .border(1.dp, DimensionTokens.HairlineBorder, infoShape)
                            .clickable { showInfoDialog = true }
                    ) {
                        Text(
                            text = "i",
                            color = DimensionTokens.SnowWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Resume reading card
                SakinahGlassCard(isRaining = isRaining) {
                    CategoryIconChevronRow(
                        iconRes = SakinahIcons.BookmarkSimple,
                        title = if (isAr) "متابعة القراءة" else "Resume reading",
                        subtitle = resumeItem.localizedTitle(language).ifBlank { resumeCollection.localizedTitle(language) },
                        onClick = {
                            if (completedMap[resumeCollection.id] == true) {
                                resumeCollection.items.forEach { remainingMap[it.id] = it.repeatCount }
                                indexMap[resumeCollection.id] = 0
                                completedMap[resumeCollection.id] = false
                            } else {
                                indexMap[resumeCollection.id] = lastReadItemIndex.coerceIn(0, resumeCollection.items.lastIndex)
                            }
                            openCollection = resumeCollection
                        }
                    )
                }

                // Reading section
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isAr) "القراءة" else "Reading",
                        color = DimensionTokens.Ash,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    SakinahGlassCard(isRaining = isRaining) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            readingList.forEachIndexed { idx, col ->
                                if (idx > 0) {
                                    HorizontalDivider(thickness = 1.dp, color = DimensionTokens.HairlineDivider)
                                }
                                CategoryIconChevronRow(
                                    iconRes = duaRuqyahIcon(col.iconKey),
                                    title = col.localizedTitle(language),
                                    subtitle = null,
                                    onClick = {
                                        if (completedMap[col.id] == true) {
                                            col.items.forEach { remainingMap[it.id] = it.repeatCount }
                                            indexMap[col.id] = 0
                                            completedMap[col.id] = false
                                        }
                                        lastReadCollectionId = col.id
                                        lastReadItemIndex = (indexMap[col.id] ?: 0).coerceIn(0, col.items.lastIndex)
                                        openCollection = col
                                    }
                                )
                            }
                        }
                    }
                }

                // Verses & Duas + Sleep Athkar
                SakinahGlassCard(isRaining = isRaining) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        CategoryIconChevronRow(
                            iconRes = SakinahIcons.BookOpenText,
                            title = versesCollection.localizedTitle(language),
                            subtitle = null,
                            onClick = {
                                if (completedMap[versesCollection.id] == true) {
                                    versesCollection.items.forEach { remainingMap[it.id] = it.repeatCount }
                                    indexMap[versesCollection.id] = 0
                                    completedMap[versesCollection.id] = false
                                }
                                lastReadCollectionId = versesCollection.id
                                lastReadItemIndex = (indexMap[versesCollection.id] ?: 0).coerceIn(0, versesCollection.items.lastIndex)
                                openCollection = versesCollection
                            }
                        )
                        HorizontalDivider(thickness = 1.dp, color = DimensionTokens.HairlineDivider)
                        CategoryIconChevronRow(
                            iconRes = SakinahIcons.MoonStars,
                            title = if (isAr) "أذكار النوم" else "Sleep Athkar",
                            subtitle = null,
                            onClick = onOpenSleepAthkar
                        )
                    }
                }
            }
        } else {
            val idx = (indexMap[active.id] ?: 0).coerceIn(0, active.items.lastIndex)
            val isCompleted = completedMap[active.id] == true
            SupplicationCardReaderView(
                collectionTitle = active.localizedTitle(language),
                completionSubtitle = if (isAr) "شفاك الله وعافاك وتقبل منك." else "May Allah grant healing and protection.",
                items = active.items,
                currentIndex = idx,
                isCompleted = isCompleted,
                language = language,
                useArabicNumerals = useArabicNumerals,
                isRaining = isRaining,
                remainingForItem = { entry -> remainingMap[entry.id] ?: entry.repeatCount },
                onTapCard = {
                    val entry = active.items[idx]
                    val current = remainingMap[entry.id] ?: entry.repeatCount
                    if (entry.repeatCount > 1 && current > 1) {
                        remainingMap[entry.id] = current - 1
                    } else {
                        remainingMap[entry.id] = 0
                        if (idx < active.items.lastIndex) {
                            indexMap[active.id] = idx + 1
                            lastReadCollectionId = active.id
                            lastReadItemIndex = idx + 1
                        } else {
                            completedMap[active.id] = true
                        }
                    }
                },
                onNext = {
                    if (idx < active.items.lastIndex) {
                        indexMap[active.id] = idx + 1
                        lastReadCollectionId = active.id
                        lastReadItemIndex = idx + 1
                    } else {
                        completedMap[active.id] = true
                    }
                },
                onPrevious = {
                    if (idx > 0) {
                        val prevIdx = idx - 1
                        val prevEntry = active.items[prevIdx]
                        if ((remainingMap[prevEntry.id] ?: prevEntry.repeatCount) <= 0) {
                            remainingMap[prevEntry.id] = prevEntry.repeatCount
                        }
                        indexMap[active.id] = prevIdx
                        lastReadCollectionId = active.id
                        lastReadItemIndex = prevIdx
                    }
                },
                onResetCollection = {
                    active.items.forEach { remainingMap[it.id] = it.repeatCount }
                    indexMap[active.id] = 0
                    completedMap[active.id] = false
                    lastReadCollectionId = active.id
                    lastReadItemIndex = 0
                },
                onDoneAndBack = {
                    active.items.forEach { remainingMap[it.id] = it.repeatCount }
                    indexMap[active.id] = 0
                    completedMap[active.id] = false
                    lastReadCollectionId = active.id
                    lastReadItemIndex = 0
                    openCollection = null
                },
                onBack = { openCollection = null }
            )
        }
    }
}

@Composable
private fun HeaderIconCircleButton(
    @DrawableRes iconRes: Int,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(DimensionTokens.RadiusPill)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(36.dp)
            .clip(shape)
            .background(DimensionTokens.Graphite.copy(alpha = 0.55f))
            .border(1.dp, DimensionTokens.HairlineBorder, shape)
            .clickable(onClick = onClick)
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = DimensionTokens.SnowWhite,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun CategoryIconChevronRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String?,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp)
    ) {
        val badgeShape = RoundedCornerShape(11.dp)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(badgeShape)
                .background(Color.White.copy(alpha = 0.08f))
                .border(1.dp, DimensionTokens.HairlineBorder, badgeShape)
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = DimensionTokens.SnowWhite,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = DimensionTokens.SnowWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = DimensionTokens.Ash,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            painter = painterResource(id = SakinahIcons.CaretRight),
            contentDescription = null,
            tint = DimensionTokens.Ash,
            modifier = Modifier.size(16.dp)
        )
    }
}

/**
 * Shared viewport-fitting card reader used by both Dua and Ruqyah collections:
 * - Card fits cleanly between header and Prev/Next buttons with smooth internal text scrolling.
 * - Navigation and repetition counting happen exclusively via Previous and Next buttons.
 * - Count badge is displayed only when the active item has repeatCount > 1.
 * - Shows a monochrome completion message card when finishing the final item via Next.
 */
@Composable
private fun SupplicationCardReaderView(
    collectionTitle: String,
    completionSubtitle: String,
    items: List<SupplicationEntry>,
    currentIndex: Int,
    isCompleted: Boolean,
    language: AppLanguage,
    useArabicNumerals: Boolean,
    isRaining: Boolean,
    remainingForItem: (SupplicationEntry) -> Int,
    onTapCard: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onResetCollection: () -> Unit,
    onDoneAndBack: () -> Unit,
    onBack: () -> Unit
) {
    val strings = SakinahLocalization.strings(language)
    val haptic = LocalHapticFeedback.current
    fun dig(s: String): String = SakinahLocalization.digits(s, language, useArabicNumerals)
    val tnumStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")

    val item = items[currentIndex]
    val hasRepeats = item.repeatCount > 1
    val remaining = if (hasRepeats) remainingForItem(item).coerceAtLeast(1) else 1
    val totalCount = items.size
    val progress = if (isCompleted) 1f else ((currentIndex + 1).toFloat() / totalCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 220),
        label = "supplication_progress"
    )
    val textScrollState = rememberScrollState()
    androidx.compose.runtime.LaunchedEffect(item.id) {
        textScrollState.scrollTo(0)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 24.dp, bottom = 112.dp, start = 18.dp, end = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header: Back + Title + Reset
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            HeaderIconCircleButton(iconRes = SakinahIcons.CaretLeft, onClick = onBack)
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = collectionTitle,
                color = DimensionTokens.SnowWhite,
                fontFamily = InterDisplayFontFamily,
                fontSize = 21.sp,
                lineHeight = 25.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (items.any { it.repeatCount > 1 } || isCompleted) {
                Spacer(modifier = Modifier.width(8.dp))
                HeaderIconCircleButton(iconRes = SakinahIcons.ArrowsClockwise, onClick = onResetCollection)
            }
        }

        // Slim monochrome progress track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(DimensionTokens.RadiusPill))
                .background(Color.White.copy(alpha = 0.14f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .height(3.dp)
                    .clip(RoundedCornerShape(DimensionTokens.RadiusPill))
                    .background(DimensionTokens.SnowWhite)
            )
        }

        if (isCompleted) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                SakinahGlassCard(isRaining = isRaining) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val badgeShape = RoundedCornerShape(13.dp)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(badgeShape)
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .border(1.dp, DimensionTokens.HairlineStrong, badgeShape)
                            ) {
                                Icon(
                                    painter = painterResource(id = SakinahIcons.Check),
                                    contentDescription = null,
                                    tint = DimensionTokens.SnowWhite,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (language == AppLanguage.ARABIC) {
                                        "أتممت قراءة $collectionTitle"
                                    } else {
                                        "$collectionTitle Completed"
                                    },
                                    color = DimensionTokens.SnowWhite,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = completionSubtitle,
                                    color = DimensionTokens.Ash,
                                    fontSize = 13.5.sp
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val doneShape = RoundedCornerShape(14.dp)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(doneShape)
                                    .background(DimensionTokens.SnowWhite)
                                    .clickable(onClick = onDoneAndBack)
                                    .padding(vertical = 13.dp)
                            ) {
                                Text(
                                    text = if (language == AppLanguage.ARABIC) "إنهاء" else "Done",
                                    color = DimensionTokens.Graphite,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(doneShape)
                                    .border(1.dp, DimensionTokens.HairlineBorder, doneShape)
                                    .clickable(onClick = onResetCollection)
                                    .padding(vertical = 13.dp)
                            ) {
                                Text(
                                    text = if (language == AppLanguage.ARABIC) "قراءة مجدداً" else "Read Again",
                                    color = DimensionTokens.SnowWhite,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Viewport-fitting frosted glass card (tap to count; internal scroll for long texts)
            val cardShape = RoundedCornerShape(DimensionTokens.RadiusCard)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(DimensionTokens.GlassCardBase)
                    .background(DimensionTokens.GlassCardFrosted)
                    .border(1.dp, DimensionTokens.HairlineBorder, cardShape)
                    .clickable {
                        haptic.performHapticFeedback(
                            if (hasRepeats && remaining > 1) HapticFeedbackType.TextHandleMove else HapticFeedbackType.LongPress
                        )
                        onTapCard()
                    }
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val itemTitle = item.localizedTitle(language)
                if (itemTitle.isNotBlank()) {
                    Text(
                        text = itemTitle,
                        color = DimensionTokens.Ash,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Box(
                    contentAlignment = Alignment.CenterEnd,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(textScrollState)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = item.arabicText,
                            color = DimensionTokens.SnowWhite,
                            fontSize = 21.sp,
                            lineHeight = 38.sp,
                            fontWeight = FontWeight.Normal,
                            textAlign = TextAlign.Right,
                            style = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = DimensionTokens.HairlineDivider)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.athkarSourceLabel,
                            color = DimensionTokens.Ash,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = dig(item.localizedSource(language)),
                            color = DimensionTokens.Bone,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (hasRepeats) {
                        Spacer(modifier = Modifier.width(12.dp))
                        val badgeShape = RoundedCornerShape(DimensionTokens.RadiusPill)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(badgeShape)
                                .background(DimensionTokens.SnowWhite)
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = dig(remaining.toString()),
                                color = DimensionTokens.Graphite,
                                fontFamily = InterDisplayFontFamily,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                style = tnumStyle
                            )
                        }
                    }
                }
            }

            // ONLY Previous & Next navigation buttons (Next also decrements repeatCount > 1 items)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val navShape = RoundedCornerShape(DimensionTokens.RadiusUi)
                val canPrev = currentIndex > 0
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(navShape)
                        .background(DimensionTokens.Graphite.copy(alpha = if (canPrev) 0.56f else 0.28f))
                        .border(
                            1.dp,
                            if (canPrev) DimensionTokens.HairlineBorder else DimensionTokens.HairlineDivider,
                            navShape
                        )
                        .clickable(enabled = canPrev) { onPrevious() }
                        .padding(vertical = 13.dp, horizontal = 10.dp)
                ) {
                    Icon(
                        painter = painterResource(id = SakinahIcons.CaretLeft),
                        contentDescription = null,
                        tint = if (canPrev) DimensionTokens.SnowWhite else DimensionTokens.Slate,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (language == AppLanguage.ARABIC) "السابق" else "Previous",
                        color = if (canPrev) DimensionTokens.SnowWhite else DimensionTokens.Slate,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(navShape)
                        .background(DimensionTokens.Graphite.copy(alpha = 0.56f))
                        .border(1.dp, DimensionTokens.HairlineBorder, navShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onNext()
                        }
                        .padding(vertical = 13.dp, horizontal = 10.dp)
                ) {
                    Text(
                        text = if (language == AppLanguage.ARABIC) "التالي" else "Next",
                        color = DimensionTokens.SnowWhite,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Icon(
                        painter = painterResource(id = SakinahIcons.CaretRight),
                        contentDescription = null,
                        tint = DimensionTokens.SnowWhite,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}
