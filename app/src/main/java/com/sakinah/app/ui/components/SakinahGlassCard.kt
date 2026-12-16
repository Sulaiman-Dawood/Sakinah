package com.sakinah.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.annotation.DrawableRes
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakinah.app.ui.theme.DimensionTokens

/**
 * Pure achromatic Dimension Frosted Glass Feature Card:
 * - 24dp card radius, zero drop shadow (depth comes purely from translucency + 1dp hairline border)
 * - Layered Void Canvas dark veil + 10% #d4d4d4 frosted glass overlay
 * - Clean glass surface with zero interior rain splashes (rain stays strictly in the background sky)
 */
private val GlassCardShape = RoundedCornerShape(DimensionTokens.RadiusCard)

@Composable
fun SakinahGlassCard(
    @Suppress("UNUSED_PARAMETER") isRaining: Boolean = false,
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    @DrawableRes titleIcon: Int? = null,
    headerTrailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 22.dp, vertical = 20.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(GlassCardShape)
                .background(DimensionTokens.GlassCardComposite)
                .border(
                    width = 1.dp,
                    color = DimensionTokens.HairlineBorder,
                    shape = GlassCardShape
                )
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(contentPadding)
        ) {
            if (title != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (titleIcon != null) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(DimensionTokens.RadiusIcon))
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(0.75.dp, DimensionTokens.HairlineDivider, RoundedCornerShape(DimensionTokens.RadiusIcon))
                        ) {
                            Icon(
                                painter = painterResource(id = titleIcon),
                                contentDescription = null,
                                tint = DimensionTokens.Bone,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            color = DimensionTokens.Bone,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.sp
                        )
                        if (subtitle != null) {
                            Text(
                                text = subtitle,
                                color = DimensionTokens.Ash,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Normal,
                                letterSpacing = 0.sp
                            )
                        }
                    }
                    if (headerTrailing != null) {
                        headerTrailing()
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
            content()
        }
    }
}

/**
 * Dimension White Pill CTA — the only filled button in the system (#ffffff fill, #161616 text, 9999dp radius).
 */
@Composable
fun DimensionWhitePillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes leadingIcon: Int? = null
) {
    val shape = RoundedCornerShape(DimensionTokens.RadiusPill)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(shape)
            .background(DimensionTokens.SnowWhite)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                painter = painterResource(id = leadingIcon),
                contentDescription = null,
                tint = DimensionTokens.Graphite,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            color = DimensionTokens.Graphite,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.sp
        )
    }
}

/**
 * Dimension Ghost Nav Button — transparent fill, #ffffff@85% text, 1dp #e5e5e5 hairline, 9999dp pill.
 */
@Composable
fun DimensionGhostPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes leadingIcon: Int? = null
) {
    val shape = RoundedCornerShape(DimensionTokens.RadiusPill)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(shape)
            .background(DimensionTokens.Graphite.copy(alpha = 0.42f))
            .border(1.dp, DimensionTokens.HairlineBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                painter = painterResource(id = leadingIcon),
                contentDescription = null,
                tint = DimensionTokens.SnowWhite.copy(alpha = 0.85f),
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            color = DimensionTokens.SnowWhite.copy(alpha = 0.85f),
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.sp
        )
    }
}

/**
 * Dimension Hairline Ghost Tag — 10dp radius (distinguished from pill buttons), 1dp hairline border.
 */
@Composable
fun DimensionHairlineChip(
    text: String,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(DimensionTokens.RadiusUi)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(shape)
            .background(
                if (isActive) DimensionTokens.SnowWhite else Color.Transparent
            )
            .border(
                width = 1.dp,
                color = if (isActive) DimensionTokens.SnowWhite else DimensionTokens.HairlineBorder,
                shape = shape
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            color = if (isActive) DimensionTokens.Graphite else DimensionTokens.Smoke,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.sp
        )
    }
}
