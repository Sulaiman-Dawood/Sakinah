package com.sakinah.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.annotation.DrawableRes
import androidx.compose.foundation.verticalScroll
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
import com.sakinah.app.domain.model.AthkarCatalog
import com.sakinah.app.domain.model.AthkarCollection
import com.sakinah.app.domain.model.AthkarGroup
import com.sakinah.app.domain.model.UserSettings
import com.sakinah.app.ui.theme.DimensionTokens
import com.sakinah.app.ui.theme.InterDisplayFontFamily
import com.sakinah.app.ui.theme.LocalAdaptiveMetrics
import com.sakinah.app.ui.theme.SakinahLocalization
import com.sakinah.app.ui.theme.adaptiveContentWidth

/**
 * Khairah-inspired Athkar experience styled in Sakinah's pure achromatic Dimension frosted glass:
 * - Index view: category filter tabs (All / Daily / Places / Occasions / Remembrance),
 *   live search, and clean frosted collection cards with entry counts.
 * - Reader view: focused dhikr-by-dhikr card with vocalized Arabic text, verified source,
 *   remaining repetition counter, Count Repetition primary action with auto-advance,
 *   and Previous / Next dhikr navigation.
 */
@Composable
fun AthkarPage(
    settings: UserSettings,
    isRaining: Boolean,
    isActive: Boolean = true,
    resetToRootTrigger: Int = 0,
    openCollectionIdRequest: String? = null,
    openCollectionTrigger: Int = 0,
    returnOnSubPageBack: Boolean = false,
    onExitToPreviousTab: () -> Unit = {},
    onSubPageOpenChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var openCollectionId by remember {
        mutableStateOf(if (openCollectionTrigger > 0) openCollectionIdRequest else null)
    }
    var openedViaShortcut by remember {
        mutableStateOf(openCollectionTrigger > 0 && openCollectionIdRequest != null && returnOnSubPageBack)
    }
    var lastCollectionTrigger by remember { mutableIntStateOf(openCollectionTrigger) }
    var lastResetTrigger by remember { mutableIntStateOf(resetToRootTrigger) }

    if (resetToRootTrigger != lastResetTrigger) {
        lastResetTrigger = resetToRootTrigger
        if (resetToRootTrigger > 0) {
            openCollectionId = null
            openedViaShortcut = false
        }
    }

    if (openCollectionTrigger != lastCollectionTrigger) {
        lastCollectionTrigger = openCollectionTrigger
        if (openCollectionTrigger > 0 && openCollectionIdRequest != null) {
            openCollectionId = openCollectionIdRequest
            openedViaShortcut = returnOnSubPageBack
        }
    }

    // Persistent remaining-count map per dhikr ID across the session
    val remainingMap = remember { mutableStateMapOf<String, Int>() }
    // Remember current dhikr index per collection
    val indexMap = remember { mutableStateMapOf<String, Int>() }
    // Track completion state per collection
    val completedMap = remember { mutableStateMapOf<String, Boolean>() }

    val openCollection = remember(openCollectionId) {
        AthkarCatalog.collections.firstOrNull { it.id == openCollectionId }
    }

    androidx.compose.runtime.LaunchedEffect(isActive, openCollection) {
        onSubPageOpenChange(isActive && openCollection != null)
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { onSubPageOpenChange(false) }
    }

    fun handleCollectionBack() {
        val shouldExit = openedViaShortcut
        openedViaShortcut = false
        openCollectionId = null
        if (shouldExit) {
            onExitToPreviousTab()
        }
    }

    BackHandler(enabled = isActive && openCollection != null) {
        handleCollectionBack()
    }

    Box(modifier = modifier.fillMaxSize()) {
        val activeCollection = openCollection
        if (activeCollection == null) {
            AthkarIndexView(
                language = settings.language,
                useArabicNumerals = settings.useArabicNumerals,
                isRaining = isRaining,
                searchQuery = searchQuery,
                onSearchChange = { searchQuery = it },
                onOpenCollection = { col ->
                    if (completedMap[col.id] == true) {
                        col.items.forEach { remainingMap[it.id] = it.repeatCount }
                        indexMap[col.id] = 0
                        completedMap[col.id] = false
                    }
                    openedViaShortcut = false
                    openCollectionId = col.id
                }
            )
        } else {
            val currentIdx = (indexMap[activeCollection.id] ?: 0)
                .coerceIn(0, (activeCollection.items.size - 1).coerceAtLeast(0))
            val isCompleted = completedMap[activeCollection.id] == true
            AthkarReaderView(
                collection = activeCollection,
                currentIndex = currentIdx,
                isCompleted = isCompleted,
                language = settings.language,
                useArabicNumerals = settings.useArabicNumerals,
                isRaining = isRaining,
                remainingForItem = { item -> remainingMap[item.id] ?: item.repeatCount },
                onTapCard = {
                    val item = activeCollection.items[currentIdx]
                    val current = remainingMap[item.id] ?: item.repeatCount
                    if (item.repeatCount > 1 && current > 1) {
                        remainingMap[item.id] = current - 1
                    } else {
                        remainingMap[item.id] = 0
                        if (currentIdx < activeCollection.items.lastIndex) {
                            indexMap[activeCollection.id] = currentIdx + 1
                        } else {
                            completedMap[activeCollection.id] = true
                        }
                    }
                },
                onNext = {
                    if (currentIdx < activeCollection.items.lastIndex) {
                        indexMap[activeCollection.id] = currentIdx + 1
                    } else {
                        completedMap[activeCollection.id] = true
                    }
                },
                onPrevious = {
                    if (currentIdx > 0) {
                        val prevIdx = currentIdx - 1
                        val prevItem = activeCollection.items[prevIdx]
                        if ((remainingMap[prevItem.id] ?: prevItem.repeatCount) <= 0) {
                            remainingMap[prevItem.id] = prevItem.repeatCount
                        }
                        indexMap[activeCollection.id] = prevIdx
                    }
                },
                onResetCollection = {
                    activeCollection.items.forEach { item ->
                        remainingMap[item.id] = item.repeatCount
                    }
                    indexMap[activeCollection.id] = 0
                    completedMap[activeCollection.id] = false
                },
                onDoneAndBack = {
                    activeCollection.items.forEach { item ->
                        remainingMap[item.id] = item.repeatCount
                    }
                    indexMap[activeCollection.id] = 0
                    completedMap[activeCollection.id] = false
                    handleCollectionBack()
                },
                onBack = ::handleCollectionBack
            )
        }
    }
}

@Composable
private fun AthkarIndexView(
    language: AppLanguage,
    useArabicNumerals: Boolean,
    isRaining: Boolean,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onOpenCollection: (AthkarCollection) -> Unit
) {
    val strings = SakinahLocalization.strings(language)
    fun dig(s: String): String = SakinahLocalization.digits(s, language, useArabicNumerals)
    val tnumStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")

    val sections = remember(searchQuery, language) {
        val q = searchQuery.trim().lowercase()
        val orderedGroups = listOf(
            AthkarGroup.DAILY to strings.athkarGroupDaily,
            AthkarGroup.PLACES to strings.athkarGroupPlaces,
            AthkarGroup.OCCASIONS to strings.athkarGroupOccasions,
            AthkarGroup.REMEMBRANCE to strings.athkarGroupRemembrance
        )
        orderedGroups.mapNotNull { (group, label) ->
            val matched = AthkarCatalog.collections.filter { col ->
                col.group == group && (
                    q.isEmpty() ||
                        col.titleEn.lowercase().contains(q) ||
                        col.titleAr.contains(q) ||
                        label.lowercase().contains(q) ||
                        col.items.any { it.textAr.contains(q) }
                    )
            }
            if (matched.isEmpty()) null else label to matched
        }
    }

    val metrics = LocalAdaptiveMetrics.current
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier.fillMaxSize()
    ) {
    LazyColumn(
        modifier = Modifier
            .adaptiveContentWidth(metrics.contentMaxWidth)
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
        item(key = "athkar_header") {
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
                    text = strings.athkarTitle,
                    color = DimensionTokens.SnowWhite,
                    fontFamily = InterDisplayFontFamily,
                    fontSize = metrics.pageTitleSp,
                    lineHeight = metrics.pageTitleSp * 1.06f,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.sp
                )
            }
        }

        // Frosted monochrome search input
        item(key = "athkar_search") {
            val searchShape = RoundedCornerShape(DimensionTokens.RadiusUi)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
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
                            text = strings.athkarSearchPlaceholder,
                            color = DimensionTokens.Slate,
                            fontSize = 14.sp
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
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
            }
        }

        if (sections.isEmpty()) {
            item(key = "athkar_empty") {
                SakinahGlassCard(isRaining = isRaining) {
                    Text(
                        text = strings.athkarNoResults,
                        color = DimensionTokens.Ash,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp)
                    )
                }
            }
        } else {
            items(items = sections, key = { it.first }) { (sectionTitle, items) ->
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = sectionTitle,
                        color = DimensionTokens.Ash,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.sp,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    SakinahGlassCard(isRaining = isRaining) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            items.forEachIndexed { idx, col ->
                                if (idx > 0) {
                                    HorizontalDivider(
                                        thickness = 1.dp,
                                        color = DimensionTokens.HairlineDivider
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenCollection(col) }
                                        .padding(vertical = 13.dp)
                                ) {
                                    val badgeShape = RoundedCornerShape(12.dp)
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(badgeShape)
                                            .background(Color.White.copy(alpha = 0.06f))
                                            .border(1.dp, DimensionTokens.HairlineDivider, badgeShape)
                                    ) {
                                        Icon(
                                            painter = painterResource(id = athkarIcon(col.iconKey)),
                                            contentDescription = null,
                                            tint = DimensionTokens.Bone,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (language == AppLanguage.ARABIC) col.titleAr else col.titleEn,
                                            color = DimensionTokens.SnowWhite,
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        painter = painterResource(id = SakinahIcons.CaretRight),
                                        contentDescription = null,
                                        tint = DimensionTokens.Bone,
                                        modifier = Modifier.size(16.dp)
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
}

@Composable
private fun AthkarReaderView(
    collection: AthkarCollection,
    currentIndex: Int,
    isCompleted: Boolean,
    language: AppLanguage,
    useArabicNumerals: Boolean,
    isRaining: Boolean,
    remainingForItem: (com.sakinah.app.domain.model.DhikrItem) -> Int,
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

    val item = collection.items[currentIndex]
    val hasRepeats = item.repeatCount > 1
    val remaining = if (hasRepeats) remainingForItem(item).coerceAtLeast(1) else 1
    val totalCount = collection.items.size
    val progress = if (isCompleted) 1f else ((currentIndex + 1).toFloat() / totalCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 220),
        label = "athkar_reader_progress"
    )
    val textScrollState = rememberScrollState()
    androidx.compose.runtime.LaunchedEffect(item.id) {
        textScrollState.scrollTo(0)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(top = 24.dp, bottom = 24.dp, start = 18.dp, end = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Minimal < back header + Collection Title + Reset
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            val backShape = RoundedCornerShape(DimensionTokens.RadiusPill)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(backShape)
                    .background(DimensionTokens.Graphite.copy(alpha = 0.55f))
                    .border(1.dp, DimensionTokens.HairlineBorder, backShape)
                    .clickable(onClick = onBack)
            ) {
                Icon(
                    painter = painterResource(id = SakinahIcons.CaretLeft),
                    contentDescription = strings.athkarTitle,
                    tint = DimensionTokens.SnowWhite,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = if (language == AppLanguage.ARABIC) collection.titleAr else collection.titleEn,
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
            if (collection.items.any { it.repeatCount > 1 } || isCompleted) {
                Spacer(modifier = Modifier.width(8.dp))
                val resetShape = RoundedCornerShape(DimensionTokens.RadiusPill)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(resetShape)
                        .background(DimensionTokens.Graphite.copy(alpha = 0.55f))
                        .border(1.dp, DimensionTokens.HairlineBorder, resetShape)
                        .clickable(onClick = onResetCollection)
                ) {
                    Icon(
                        painter = painterResource(id = SakinahIcons.ArrowsClockwise),
                        contentDescription = strings.athkarResetAll,
                        tint = DimensionTokens.SnowWhite,
                        modifier = Modifier.size(16.dp)
                    )
                }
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
                                        "أتممت قراءة ${collection.titleAr}"
                                    } else {
                                        "${collection.titleEn} Completed"
                                    },
                                    color = DimensionTokens.SnowWhite,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = if (language == AppLanguage.ARABIC) {
                                        "تقبل الله منك."
                                    } else {
                                        "May Allah accept it from you."
                                    },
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
                                    text = if (language == AppLanguage.ARABIC) "قراءة الورد مجدداً" else "Read Again",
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
                Box(
                    contentAlignment = Alignment.CenterEnd,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(textScrollState)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = item.textAr,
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
                            text = if (language == AppLanguage.ARABIC) {
                                dig(item.sourceAr)
                            } else {
                                item.sourceEn
                            },
                            color = DimensionTokens.Bone,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            style = tnumStyle
                        )
                    }

                    if (hasRepeats) {
                        Spacer(modifier = Modifier.width(12.dp))
                        val counterPillShape = RoundedCornerShape(DimensionTokens.RadiusPill)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(counterPillShape)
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
                val navBtnShape = RoundedCornerShape(DimensionTokens.RadiusUi)
                val canPrev = currentIndex > 0

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(navBtnShape)
                        .background(DimensionTokens.Graphite.copy(alpha = if (canPrev) 0.56f else 0.28f))
                        .border(
                            1.dp,
                            if (canPrev) DimensionTokens.HairlineBorder else DimensionTokens.HairlineDivider,
                            navBtnShape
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
                        .clip(navBtnShape)
                        .background(DimensionTokens.Graphite.copy(alpha = 0.56f))
                        .border(1.dp, DimensionTokens.HairlineBorder, navBtnShape)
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

@DrawableRes
private fun athkarIcon(key: String): Int = when (key) {
    "sunrise" -> SakinahIcons.SunHorizon
    "moon" -> SakinahIcons.MoonStars
    "sparkle" -> SakinahIcons.Sun
    "bed" -> SakinahIcons.Bed
    "prayer" -> SakinahIcons.HandsPraying
    "water" -> SakinahIcons.Drop
    "home" -> SakinahIcons.House
    "mosque" -> SakinahIcons.Mosque
    "food" -> SakinahIcons.ForkKnife
    "travel" -> SakinahIcons.Compass
    "heart" -> SakinahIcons.Heart
    "book" -> SakinahIcons.Heartbeat
    "shield" -> SakinahIcons.ShieldCheck
    "weather" -> SakinahIcons.CloudRain
    "gathering" -> SakinahIcons.Users
    else -> SakinahIcons.CirclesFour
}
