package com.sakinah.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.annotation.DrawableRes
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.ZonedDateTime
import com.sakinah.app.domain.model.ActivePrayerInfo
import com.sakinah.app.domain.model.AppLanguage
import com.sakinah.app.domain.model.PrayerName
import com.sakinah.app.domain.model.PrayerSchedule
import com.sakinah.app.ui.theme.DimensionTokens
import com.sakinah.app.ui.theme.SakinahLocalization

@DrawableRes
fun prayerIcon(prayer: PrayerName): Int = when (prayer) {
    PrayerName.FAJR -> SakinahIcons.SunHorizon
    PrayerName.SUNRISE -> SakinahIcons.SunHorizon
    PrayerName.DHUHR -> SakinahIcons.Sun
    PrayerName.ASR -> SakinahIcons.Sun
    PrayerName.MAGHRIB -> SakinahIcons.SunHorizon
    PrayerName.ISHA -> SakinahIcons.MoonStars
}

/**
 * Pure achromatic Dimension prayer schedule with full RTL localization, optional Today / Tomorrow
 * switcher, optional supererogatory prayer times (rendered in a balanced 2-column grid so all 11
 * times fit cleanly without tall single-column scrolling), and dimmed passed prayers.
 */
@Composable
fun PrayerScheduleCard(
    schedule: PrayerSchedule,
    now: ZonedDateTime,
    activeInfo: ActivePrayerInfo,
    language: AppLanguage,
    use24HourFormat: Boolean,
    useArabicNumerals: Boolean,
    notificationsEnabled: Boolean,
    enabledAlerts: Set<PrayerName>,
    isRaining: Boolean,
    onToggleAlert: (PrayerName) -> Unit,
    modifier: Modifier = Modifier,
    isnaSchedule: PrayerSchedule? = null,
    showTomorrowToggle: Boolean = false,
    viewingTomorrow: Boolean = false,
    onSelectTomorrow: (Boolean) -> Unit = {},
    tomorrowHijriLabel: String? = null,
    showSupererogatory: Boolean = false,
    showNotificationControls: Boolean = false,
    compactLevel: Int = 0
) {
    val strings = SakinahLocalization.strings(language)
    val isAr = language == AppLanguage.ARABIC
    val tnumStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
    val cardInnerPadding = when (compactLevel) {
        2 -> androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        1 -> androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 12.dp)
        else -> androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 16.dp)
    }

    SakinahGlassCard(
        isRaining = isRaining,
        contentPadding = cardInnerPadding,
        modifier = modifier
    ) {
        if (showTomorrowToggle) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
            ) {
                DayHeaderTab(
                    label = strings.todayTab,
                    selected = !viewingTomorrow,
                    onClick = { onSelectTomorrow(false) }
                )
                DayHeaderTab(
                    label = strings.tomorrowTab,
                    selected = viewingTomorrow,
                    onClick = { onSelectTomorrow(true) }
                )
            }
            HorizontalDivider(thickness = 1.dp, color = DimensionTokens.HairlineDivider)
            Spacer(modifier = Modifier.height(6.dp))
        }

        if (showSupererogatory) {
            val witrStart = SakinahLocalization.formatTime(
                schedule.isha.plusMinutes(30),
                use24HourFormat,
                language,
                useArabicNumerals
            )
            val witrEnd = SakinahLocalization.formatTime(
                schedule.nextDayFajr,
                use24HourFormat,
                language,
                useArabicNumerals
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                // Start column: 6 Primary Prayers (Obligatory + Sunrise)
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    schedule.entries.forEachIndexed { index, entry ->
                        val isNext = !viewingTomorrow && entry.name == activeInfo.nextPrayerName
                        val isPassed = !viewingTomorrow && !isNext && !entry.time.isAfter(now)
                        val alertOn = notificationsEnabled && entry.name in enabledAlerts
                        val rowShape = RoundedCornerShape(10.dp)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .clip(rowShape)
                                .background(
                                    if (isNext) Color.White.copy(alpha = 0.12f) else Color.Transparent
                                )
                                .then(
                                    if (isNext) Modifier.border(1.dp, DimensionTokens.HairlineStrong, rowShape)
                                    else Modifier
                                )
                                .then(
                                    if (showNotificationControls) Modifier.clickable { onToggleAlert(entry.name) }
                                    else Modifier
                                )
                                .padding(horizontal = 7.dp, vertical = 7.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = entry.name.localizedName(language),
                                        color = when {
                                            isNext -> DimensionTokens.SnowWhite
                                            isPassed -> DimensionTokens.Bone.copy(alpha = 0.44f)
                                            else -> DimensionTokens.Bone
                                        },
                                        fontSize = 13.5.sp,
                                        fontWeight = if (isNext) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (showNotificationControls) {
                                        Icon(
                                            painter = painterResource(
                                                id = if (alertOn) SakinahIcons.Bell else SakinahIcons.BellSlash
                                            ),
                                            contentDescription = null,
                                            tint = when {
                                                isPassed -> DimensionTokens.Bone.copy(alpha = 0.28f)
                                                alertOn -> DimensionTokens.SnowWhite.copy(alpha = 0.72f)
                                                else -> DimensionTokens.Slate.copy(alpha = 0.65f)
                                            },
                                            modifier = Modifier.size(10.5.dp)
                                        )
                                    }
                                }
                                if (isnaSchedule != null && (entry.name == PrayerName.FAJR || entry.name == PrayerName.ISHA)) {
                                    Text(
                                        text = "ISNA · ${SakinahLocalization.formatTime(isnaSchedule.timeOf(entry.name), use24HourFormat, language, useArabicNumerals)}",
                                        color = DimensionTokens.Bone.copy(alpha = if (isPassed) 0.34f else 0.58f),
                                        fontSize = 9.5.sp,
                                        style = tnumStyle,
                                        maxLines = 1
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = SakinahLocalization.formatTime(entry.time, use24HourFormat, language, useArabicNumerals),
                                color = when {
                                    isNext -> DimensionTokens.SnowWhite
                                    isPassed -> DimensionTokens.Bone.copy(alpha = 0.44f)
                                    else -> DimensionTokens.Bone
                                },
                                fontSize = 12.5.sp,
                                fontWeight = if (isNext) FontWeight.SemiBold else FontWeight.Medium,
                                style = tnumStyle,
                                maxLines = 1
                            )
                        }

                        if (index < schedule.entries.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.75.dp,
                                color = DimensionTokens.HairlineDivider
                            )
                        }
                    }
                }

                // Subtle vertical hairline divider between Primary and Supererogatory columns
                Box(
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .width(0.75.dp)
                        .fillMaxHeight()
                        .background(DimensionTokens.HairlineDivider)
                )

                // End column: 5 Supererogatory / Sunnah Prayer Times
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Text(
                        text = if (isAr) "النوافل" else "Sunnah",
                        color = DimensionTokens.Ash.copy(alpha = 0.8f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.sp,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                    CompactSupererogatoryCell(
                        title = strings.duhaRowTitle,
                        timeText = "≈ ${SakinahLocalization.formatTime(schedule.duhaStart, use24HourFormat, language, useArabicNumerals)}"
                    )
                    HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                    CompactSupererogatoryCell(
                        title = strings.firstThirdRowTitle,
                        timeText = "≈ ${SakinahLocalization.formatTime(schedule.firstThirdOfNight, use24HourFormat, language, useArabicNumerals)}"
                    )
                    HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                    CompactSupererogatoryCell(
                        title = strings.midnightRowTitle,
                        timeText = "≈ ${SakinahLocalization.formatTime(schedule.islamicMidnight, use24HourFormat, language, useArabicNumerals)}"
                    )
                    HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                    CompactSupererogatoryCell(
                        title = strings.qiyamRowTitle,
                        timeText = "≈ ${SakinahLocalization.formatTime(schedule.lastThirdOfNight, use24HourFormat, language, useArabicNumerals)}"
                    )
                    HorizontalDivider(thickness = 0.75.dp, color = DimensionTokens.HairlineDivider)
                    CompactSupererogatoryCell(
                        title = strings.witrRowTitle,
                        timeText = "≈ $witrStart – $witrEnd",
                        stacked = true
                    )
                }
            }
        } else {
            schedule.entries.forEachIndexed { index, entry ->
                val isNext = !viewingTomorrow && entry.name == activeInfo.nextPrayerName
                val isPassed = !viewingTomorrow && !isNext && !entry.time.isAfter(now)
                val alertOn = notificationsEnabled && entry.name in enabledAlerts
                val rowShape = RoundedCornerShape(DimensionTokens.RadiusUi)
                val rowMinHeight = when (compactLevel) {
                    2 -> 36.dp
                    1 -> 46.dp
                    else -> 54.dp
                }
                val rowVertPad = when (compactLevel) {
                    2 -> 5.dp
                    1 -> 8.dp
                    else -> 12.dp
                }
                val prayerTextSp = when (compactLevel) {
                    2 -> 14.sp
                    1 -> 15.sp
                    else -> 16.sp
                }
                val timeTextSp = when (compactLevel) {
                    2 -> 13.5.sp
                    1 -> 14.5.sp
                    else -> 15.sp
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = rowMinHeight)
                            .clip(rowShape)
                            .background(
                                if (isNext) Color.White.copy(alpha = 0.11f) else Color.Transparent
                            )
                            .then(
                                if (isNext) {
                                    Modifier.border(1.dp, DimensionTokens.HairlineStrong, rowShape)
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 12.dp, vertical = rowVertPad)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(DimensionTokens.RadiusIcon))
                                .background(
                                    when {
                                        isNext -> DimensionTokens.SnowWhite
                                        isPassed -> Color.White.copy(alpha = 0.04f)
                                        else -> Color.White.copy(alpha = 0.07f)
                                    }
                                )
                        ) {
                            Icon(
                                painter = painterResource(id = prayerIcon(entry.name)),
                                contentDescription = entry.name.localizedName(language),
                                tint = when {
                                    isNext -> DimensionTokens.InkBlack
                                    isPassed -> DimensionTokens.Bone.copy(alpha = 0.40f)
                                    else -> DimensionTokens.Bone
                                },
                                modifier = Modifier.size(13.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.name.localizedName(language),
                                color = when {
                                    isNext -> DimensionTokens.SnowWhite
                                    isPassed -> DimensionTokens.Bone.copy(alpha = 0.44f)
                                    else -> DimensionTokens.Bone
                                },
                                fontSize = prayerTextSp,
                                fontWeight = if (isNext) FontWeight.SemiBold else FontWeight.Medium
                            )

                            if (isnaSchedule != null && (entry.name == PrayerName.FAJR || entry.name == PrayerName.ISHA)) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "ISNA · ${SakinahLocalization.formatTime(isnaSchedule.timeOf(entry.name), use24HourFormat, language, useArabicNumerals)}",
                                    color = DimensionTokens.Bone.copy(alpha = if (isPassed) 0.34f else 0.62f),
                                    fontSize = 11.sp,
                                    style = tnumStyle
                                )
                            }
                        }

                        Text(
                            text = SakinahLocalization.formatTime(entry.time, use24HourFormat, language, useArabicNumerals),
                            color = when {
                                isNext -> DimensionTokens.SnowWhite
                                isPassed -> DimensionTokens.Bone.copy(alpha = 0.44f)
                                else -> DimensionTokens.Bone
                            },
                            fontSize = timeTextSp,
                            fontWeight = if (isNext) FontWeight.SemiBold else FontWeight.Medium,
                            style = tnumStyle
                        )

                        if (showNotificationControls) {
                            Spacer(modifier = Modifier.width(10.dp))

                            val bellShape = RoundedCornerShape(DimensionTokens.RadiusUi)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(bellShape)
                                    .background(
                                        when {
                                            alertOn && !isPassed -> Color.White.copy(alpha = 0.08f)
                                            else -> Color.Transparent
                                        }
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = when {
                                            isPassed -> DimensionTokens.HairlineDivider.copy(alpha = 0.70f)
                                            alertOn -> DimensionTokens.HairlineStrong
                                            else -> DimensionTokens.HairlineDivider
                                        },
                                        shape = bellShape
                                    )
                                    .clickable { onToggleAlert(entry.name) }
                            ) {
                                Icon(
                                    painter = painterResource(
                                        id = if (alertOn) SakinahIcons.Bell else SakinahIcons.BellSlash
                                    ),
                                    contentDescription = entry.name.localizedName(language),
                                    tint = when {
                                        isPassed -> DimensionTokens.Bone.copy(alpha = 0.38f)
                                        alertOn -> DimensionTokens.SnowWhite
                                        else -> DimensionTokens.Slate
                                    },
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    if (index < schedule.entries.lastIndex) {
                        HorizontalDivider(
                            thickness = 0.75.dp,
                            color = DimensionTokens.HairlineDivider
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactSupererogatoryCell(
    title: String,
    timeText: String,
    stacked: Boolean = false
) {
    val tnumStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
    if (stacked) {
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            Text(
                text = title,
                color = DimensionTokens.Bone.copy(alpha = 0.72f),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = timeText,
                color = DimensionTokens.Bone.copy(alpha = 0.68f),
                fontSize = 11.sp,
                style = tnumStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    } else {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp)
                .padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            Text(
                text = title,
                color = DimensionTokens.Bone.copy(alpha = 0.72f),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = timeText,
                color = DimensionTokens.Bone.copy(alpha = 0.72f),
                fontSize = 11.5.sp,
                style = tnumStyle,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DayHeaderTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.Start,
        modifier = Modifier
            .width(IntrinsicSize.Max)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = if (selected) DimensionTokens.SnowWhite else DimensionTokens.Ash.copy(alpha = 0.65f),
            fontSize = 18.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            letterSpacing = 0.sp,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .clip(RoundedCornerShape(DimensionTokens.RadiusPill))
                .background(if (selected) DimensionTokens.SnowWhite else Color.Transparent)
        )
    }
}

@Composable
private fun SupererogatoryRow(
    title: String,
    subtitle: String?,
    timeText: String
) {
    val tnumStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = title,
                color = DimensionTokens.Bone.copy(alpha = 0.66f),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "· $subtitle",
                    color = DimensionTokens.Bone.copy(alpha = 0.44f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal
                )
            }
        }
        Text(
            text = timeText,
            color = DimensionTokens.Bone.copy(alpha = 0.66f),
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Normal,
            style = tnumStyle
        )
    }
}
