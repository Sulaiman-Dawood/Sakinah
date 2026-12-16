package com.sakinah.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakinah.app.ui.theme.DimensionTokens
import com.sakinah.app.ui.theme.InterDisplayFontFamily
import com.sakinah.app.ui.theme.LocalAdaptiveMetrics
import com.sakinah.app.ui.theme.adaptiveContentWidth

private val SettingsPillShape = RoundedCornerShape(DimensionTokens.RadiusPill)
private val SettingsIconBadgeShape = RoundedCornerShape(10.dp)
private val SettingsCardShape = RoundedCornerShape(DimensionTokens.RadiusCard)

/**
 * Unified lazy scrollable container for every Settings sub-page (Prayer, Quran, Language,
 * Location, Notifications, Offline Assets, About, Privacy, Sources).
 */
@Composable
internal fun SettingsSubPageScaffold(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit
) {
    val metrics = LocalAdaptiveMetrics.current
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .adaptiveContentWidth(metrics.contentMaxWidth)
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(
                top = if (metrics.isCompactHeight) 16.dp else 22.dp,
                bottom = 32.dp,
                start = metrics.horizontalPadding,
                end = metrics.horizontalPadding
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item(key = "subpage_header") {
                SettingsSubPageHeader(
                    title = title,
                    subtitle = subtitle,
                    onBack = onBack,
                    trailing = trailing
                )
            }
            content()
        }
    }
}

/**
 * Consistent sub-page header: 38dp frosted circular back button + 24sp title + optional subtitle.
 */
@Composable
internal fun SettingsSubPageHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp)
    ) {
        if (onBack != null) {
            SettingsBackButton(onClick = onBack)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = DimensionTokens.SnowWhite,
                fontFamily = InterDisplayFontFamily,
                fontSize = 24.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = DimensionTokens.Ash,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
internal fun SettingsBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(38.dp)
            .clip(SettingsPillShape)
            .background(DimensionTokens.Graphite.copy(alpha = 0.56f))
            .border(1.dp, DimensionTokens.HairlineBorder, SettingsPillShape)
            .clickable(onClick = onClick)
    ) {
        Icon(
            painter = painterResource(id = SakinahIcons.CaretLeft),
            contentDescription = null,
            tint = DimensionTokens.SnowWhite,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
internal fun SettingsSectionEyebrow(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        color = DimensionTokens.Ash,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.sp,
        modifier = modifier.padding(horizontal = 6.dp)
    )
}

/**
 * Unified grouped section: section eyebrow + frosted achromatic card + optional explanatory footer.
 */
@Composable
internal fun SettingsGroupCard(
    title: String? = null,
    footer: String? = null,
    isRaining: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        if (!title.isNullOrBlank()) {
            SettingsSectionEyebrow(text = title)
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SettingsCardShape)
                .background(DimensionTokens.GlassCardComposite)
                .border(1.dp, DimensionTokens.HairlineBorder, SettingsCardShape)
                .padding(horizontal = 18.dp, vertical = 6.dp),
            content = content
        )
        if (!footer.isNullOrBlank()) {
            Text(
                text = footer,
                color = DimensionTokens.Ash,
                fontSize = 11.5.sp,
                lineHeight = 17.sp,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
    }
}

@Composable
internal fun SettingsRowDivider() {
    HorizontalDivider(
        thickness = 0.75.dp,
        color = DimensionTokens.HairlineDivider
    )
}

@Composable
internal fun SettingsIconBadge(
    @DrawableRes iconRes: Int,
    emphasized: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(34.dp)
            .clip(SettingsIconBadgeShape)
            .background(Color.White.copy(alpha = if (emphasized) 0.14f else 0.07f))
            .border(
                width = 0.75.dp,
                color = if (emphasized) DimensionTokens.HairlineStrong else DimensionTokens.HairlineDivider,
                shape = SettingsIconBadgeShape
            )
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = if (emphasized) DimensionTokens.SnowWhite else DimensionTokens.Bone,
            modifier = Modifier.size(16.dp)
        )
    }
}

/**
 * Unified navigation row with consistent icon badge, typography, optional status pill, and chevron.
 */
@Composable
internal fun SettingsNavItem(
    @DrawableRes iconRes: Int? = null,
    title: String,
    subtitle: String? = null,
    badgeText: String? = null,
    emphasizedIcon: Boolean = false,
    showChevron: Boolean = true,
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
        if (iconRes != null) {
            SettingsIconBadge(iconRes = iconRes, emphasized = emphasizedIcon)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = DimensionTokens.SnowWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = DimensionTokens.Ash,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!badgeText.isNullOrBlank()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(SettingsPillShape)
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(0.75.dp, DimensionTokens.HairlineDivider, SettingsPillShape)
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    text = badgeText,
                    color = DimensionTokens.Bone,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
        if (showChevron) {
            Icon(
                painter = painterResource(id = SakinahIcons.CaretRight),
                contentDescription = null,
                tint = DimensionTokens.Ash,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * Unified toggle switch row with optional leading icon badge and subtitle.
 */
@Composable
internal fun SettingsSwitchRow(
    @DrawableRes iconRes: Int? = null,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 12.dp)
    ) {
        if (iconRes != null) {
            SettingsIconBadge(iconRes = iconRes, emphasized = checked)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = DimensionTokens.SnowWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.sp
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = DimensionTokens.Ash,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
        }
        DimensionSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/**
 * Unified radio/check selection row — crisp SnowWhite check circle when selected, hairline ring when unselected.
 */
@Composable
internal fun SettingsSelectionRow(
    title: String,
    subtitle: String? = null,
    selected: Boolean,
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
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (selected) DimensionTokens.SnowWhite else DimensionTokens.Bone,
                fontSize = 15.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = DimensionTokens.Ash,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (selected) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(22.dp)
                    .clip(SettingsPillShape)
                    .background(DimensionTokens.SnowWhite)
            ) {
                Icon(
                    painter = painterResource(id = SakinahIcons.Check),
                    contentDescription = null,
                    tint = DimensionTokens.Graphite,
                    modifier = Modifier.size(13.dp)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(SettingsPillShape)
                    .border(1.2.dp, DimensionTokens.HairlineBorder, SettingsPillShape)
            )
        }
    }
}

/**
 * Unified segmented pill selector used across Time Format, Asr School, Mushaf Theme, Font Size, Speed, etc.
 */
@Composable
internal fun <T> SettingsSegmentedBlock(
    title: String,
    subtitle: String? = null,
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                color = DimensionTokens.SnowWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = DimensionTokens.Ash,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(SettingsPillShape)
                .background(Color.White.copy(alpha = 0.06f))
                .border(0.75.dp, DimensionTokens.HairlineDivider, SettingsPillShape)
                .padding(3.dp)
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(SettingsPillShape)
                        .background(if (isSelected) DimensionTokens.SnowWhite else Color.Transparent)
                        .clickable { onSelect(option) }
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                ) {
                    Text(
                        text = labelOf(option),
                        color = if (isSelected) DimensionTokens.Graphite else DimensionTokens.Bone,
                        fontSize = 12.5.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Unified numeric stepper row (Hijri offset, Iqamah duration, minute offsets, silent duration).
 */
@Composable
internal fun SettingsStepperRow(
    title: String,
    subtitle: String? = null,
    valueText: String,
    isModified: Boolean = false,
    canDecrement: Boolean,
    canIncrement: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 11.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (isModified) DimensionTokens.SnowWhite else DimensionTokens.Bone,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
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
        SettingsPillStepper(
            valueText = valueText,
            isModified = isModified,
            canDecrement = canDecrement,
            canIncrement = canIncrement,
            onDecrement = onDecrement,
            onIncrement = onIncrement
        )
    }
}

@Composable
internal fun SettingsPillStepper(
    valueText: String,
    isModified: Boolean = false,
    canDecrement: Boolean,
    canIncrement: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(SettingsPillShape)
            .background(Color.White.copy(alpha = if (isModified) 0.11f else 0.05f))
            .border(
                width = 1.dp,
                color = if (isModified) DimensionTokens.SnowWhite.copy(alpha = 0.34f) else DimensionTokens.HairlineBorder,
                shape = SettingsPillShape
            )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 34.dp, height = 32.dp)
                .clickable(enabled = canDecrement, onClick = onDecrement)
        ) {
            Icon(
                painter = painterResource(id = SakinahIcons.Minus),
                contentDescription = null,
                tint = if (canDecrement) DimensionTokens.SnowWhite else DimensionTokens.Slate,
                modifier = Modifier.size(13.dp)
            )
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(14.dp)
                .background(DimensionTokens.HairlineDivider)
        )
        Text(
            text = valueText,
            color = if (isModified) DimensionTokens.SnowWhite else DimensionTokens.Bone,
            fontSize = 12.5.sp,
            fontWeight = if (isModified) FontWeight.SemiBold else FontWeight.Medium,
            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.width(52.dp)
        )
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(14.dp)
                .background(DimensionTokens.HairlineDivider)
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 34.dp, height = 32.dp)
                .clickable(enabled = canIncrement, onClick = onIncrement)
        ) {
            Icon(
                painter = painterResource(id = SakinahIcons.Plus),
                contentDescription = null,
                tint = if (canIncrement) DimensionTokens.SnowWhite else DimensionTokens.Slate,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

/**
 * Unified permission / action status row (e.g. DND Access, Battery Optimization, Update Check).
 */
@Composable
internal fun SettingsStatusActionRow(
    @DrawableRes iconRes: Int? = null,
    title: String,
    subtitle: String? = null,
    actionLabel: String,
    isGrantedOrActive: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 12.dp)
    ) {
        if (iconRes != null) {
            SettingsIconBadge(iconRes = iconRes, emphasized = isGrantedOrActive)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = DimensionTokens.SnowWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = DimensionTokens.Ash,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .clip(SettingsPillShape)
                .background(
                    if (isGrantedOrActive) Color.White.copy(alpha = 0.12f)
                    else DimensionTokens.SnowWhite
                )
                .border(
                    width = 0.75.dp,
                    color = if (isGrantedOrActive) DimensionTokens.HairlineBorder else DimensionTokens.SnowWhite,
                    shape = SettingsPillShape
                )
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = actionLabel,
                color = if (isGrantedOrActive) DimensionTokens.SnowWhite else DimensionTokens.Graphite,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

/**
 * Unified full-width pill action button (Reset Defaults, Check for Updates, etc.).
 */
@Composable
internal fun SettingsActionButton(
    text: String,
    isPrimary: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .clip(SettingsPillShape)
            .background(
                when {
                    isPrimary && enabled -> DimensionTokens.SnowWhite
                    isPrimary -> DimensionTokens.SnowWhite.copy(alpha = 0.4f)
                    else -> DimensionTokens.Graphite.copy(alpha = 0.52f)
                }
            )
            .border(
                width = 1.dp,
                color = if (isPrimary) Color.Transparent else DimensionTokens.HairlineBorder,
                shape = SettingsPillShape
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 13.dp, horizontal = 16.dp)
    ) {
        Text(
            text = text,
            color = if (isPrimary) DimensionTokens.Graphite else DimensionTokens.SnowWhite,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
