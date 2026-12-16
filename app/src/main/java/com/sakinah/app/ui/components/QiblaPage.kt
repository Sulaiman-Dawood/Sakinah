package com.sakinah.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakinah.app.domain.model.AppLanguage
import com.sakinah.app.domain.model.PrayerLocation
import com.sakinah.app.domain.model.QiblaInfo
import com.sakinah.app.ui.theme.DimensionTokens
import com.sakinah.app.ui.theme.InterDisplayFontFamily
import com.sakinah.app.ui.theme.LocalAdaptiveMetrics
import com.sakinah.app.ui.theme.SakinahLocalization
import com.sakinah.app.ui.theme.adaptiveContentWidth
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Sophisticated precision-instrument Qibla compass rendered in Sakinah's pure achromatic
 * Dimension frosted-glass aesthetic:
 * - Top guidance line ("Point the Kaaba marker to the top" / "Facing Qibla")
 * - 72-tick degree graduation ring with rotating cardinal labels inside the dial
 * - Fixed top alignment notch + radial pointer shaft terminating in a minimalist Kaaba badge
 * - Clean floating degree readout without boxed metric containers
 */
@Composable
fun QiblaPage(
    location: PrayerLocation,
    qiblaInfo: QiblaInfo,
    language: AppLanguage,
    useArabicNumerals: Boolean,
    compassAzimuth: Float?,
    compassAvailable: Boolean = true,
    isRaining: Boolean,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isAr = language == AppLanguage.ARABIC
    val strings = SakinahLocalization.strings(language)
    val tnumStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
    val bearingDeg = qiblaInfo.bearingDegrees.roundToInt()
    val compassRotation = -(compassAzimuth ?: 0f)
    val relativeAngle = if (compassAzimuth != null) {
        ((qiblaInfo.bearingDegrees.toFloat() - compassAzimuth) % 360f + 360f) % 360f
    } else {
        qiblaInfo.bearingDegrees.toFloat()
    }
    val deltaFromStraight = abs(((relativeAngle + 180f) % 360f) - 180f)
    val isAligned = compassAzimuth != null && deltaFromStraight <= 8f

    val metrics = LocalAdaptiveMetrics.current
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
    Column(
        modifier = Modifier
            .adaptiveContentWidth(metrics.contentMaxWidth)
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(
                top = if (metrics.isCompactHeight) 16.dp else 24.dp,
                bottom = 24.dp,
                start = metrics.horizontalPadding,
                end = metrics.horizontalPadding
            ),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Minimal < back button + title
        if (onBack != null) {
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
                        contentDescription = strings.moreTitle,
                        tint = DimensionTokens.SnowWhite,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = strings.qiblaTitle,
                    color = DimensionTokens.SnowWhite,
                    fontFamily = InterDisplayFontFamily,
                    fontSize = 32.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.sp
                )
            }
        } else {
            Text(
                text = strings.qiblaTitle,
                color = DimensionTokens.SnowWhite,
                fontFamily = InterDisplayFontFamily,
                fontSize = 44.sp,
                lineHeight = 46.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.sp,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        HorizontalDivider(thickness = 1.dp, color = DimensionTokens.HairlineDivider)

        if (!compassAvailable) {
            SakinahGlassCard(
                isRaining = isRaining,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 28.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, DimensionTokens.HairlineBorder, RoundedCornerShape(16.dp))
                    ) {
                        Icon(
                            painter = painterResource(id = SakinahIcons.Compass),
                            contentDescription = null,
                            tint = DimensionTokens.Bone,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Text(
                        text = if (isAr) "البوصلة غير مدعومة على هذا الجهاز" else "Qibla Compass Not Supported",
                        color = DimensionTokens.SnowWhite,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (isAr) {
                            "لا يحتوي هاتفك على مستشعر البوصلة المغناطيسية المطلوب لتحديد اتجاه القبلة مباشرةً."
                        } else {
                            "Your phone does not have the magnetic compass sensor required to determine the live Qibla direction."
                        },
                        color = DimensionTokens.Ash,
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
            return@Column
        }

        // Precision compass frosted container
        SakinahGlassCard(
            isRaining = isRaining,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                // Guidance header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        painter = painterResource(id = SakinahIcons.ArrowUp),
                        contentDescription = null,
                        tint = if (isAligned) DimensionTokens.SnowWhite else DimensionTokens.Bone,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isAligned) strings.facingQibla else strings.qiblaPointKaabaUp,
                        color = DimensionTokens.SnowWhite,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = SakinahLocalization.formatPreciseLocation(
                        name = location.name,
                        country = location.country,
                        language = language
                    ),
                    color = DimensionTokens.Ash,
                    fontSize = 12.5.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(26.dp))

                // Sophisticated 72-tick precision compass dial with Kaaba perimeter marker
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(metrics.compassDialSize)
                ) {
                    Canvas(modifier = Modifier.size(metrics.compassDialSize)) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val outerRadius = size.minDimension / 2f - 18.dp.toPx()
                        val tickOuterRadius = outerRadius - 4.dp.toPx()
                        val labelRadius = outerRadius - 44.dp.toPx()

                        // Subtle dark precision disc backing
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF141414).copy(alpha = 0.58f),
                                    Color(0xFF0A0A0A).copy(alpha = 0.72f)
                                ),
                                center = center,
                                radius = outerRadius
                            ),
                            radius = outerRadius,
                            center = center
                        )

                        // Soft radial glow at 12 o'clock when aligned
                        if (isAligned) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        DimensionTokens.SnowWhite.copy(alpha = 0.24f),
                                        DimensionTokens.SnowWhite.copy(alpha = 0.04f),
                                        Color.Transparent
                                    ),
                                    center = Offset(center.x, center.y - outerRadius + 20.dp.toPx()),
                                    radius = outerRadius * 0.55f
                                ),
                                radius = outerRadius,
                                center = center
                            )
                        }

                        // Outer & inner precision bezel hairlines
                        drawCircle(
                            color = if (isAligned) DimensionTokens.SnowWhite.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.22f),
                            radius = outerRadius,
                            center = center,
                            style = Stroke(width = 1.dp.toPx())
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.08f),
                            radius = tickOuterRadius - 14.dp.toPx(),
                            center = center,
                            style = Stroke(width = 0.75.dp.toPx())
                        )

                        // Fixed top 12-o'clock alignment notch (sits crisply above the outer bezel)
                        val notchY = center.y - outerRadius - 14.dp.toPx()
                        val notchColor = if (isAligned) DimensionTokens.SnowWhite else DimensionTokens.Bone
                        drawRoundRect(
                            color = notchColor,
                            topLeft = Offset(center.x - 10.dp.toPx(), notchY),
                            size = Size(20.dp.toPx(), 2.5.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                        val tri = Path().apply {
                            moveTo(center.x - 4.dp.toPx(), notchY + 5.dp.toPx())
                            lineTo(center.x + 4.dp.toPx(), notchY + 5.dp.toPx())
                            lineTo(center.x, notchY + 10.dp.toPx())
                            close()
                        }
                        drawPath(path = tri, color = notchColor)

                        // Rotating 72-tick degree graduation ring (every 5°)
                        for (i in 0 until 72) {
                            val deg = i * 5f
                            val isNorth = i == 0
                            val isCardinal = i % 18 == 0
                            val isMajor = i % 6 == 0
                            rotate(degrees = deg + compassRotation, pivot = center) {
                                val tickLen = when {
                                    isNorth -> 12.dp.toPx()
                                    isCardinal -> 10.dp.toPx()
                                    isMajor -> 7.dp.toPx()
                                    else -> 3.8.dp.toPx()
                                }
                                val tickStroke = when {
                                    isNorth -> 2.1.dp.toPx()
                                    isCardinal -> 1.5.dp.toPx()
                                    isMajor -> 1.05.dp.toPx()
                                    else -> 0.75.dp.toPx()
                                }
                                val tickColor = when {
                                    isNorth -> DimensionTokens.SnowWhite
                                    isCardinal -> Color.White.copy(alpha = 0.65f)
                                    isMajor -> Color.White.copy(alpha = 0.34f)
                                    else -> Color.White.copy(alpha = 0.16f)
                                }
                                drawLine(
                                    color = tickColor,
                                    start = Offset(center.x, center.y - tickOuterRadius),
                                    end = Offset(center.x, center.y - tickOuterRadius + tickLen),
                                    strokeWidth = tickStroke,
                                    cap = StrokeCap.Round
                                )
                            }
                        }

                        // Rotating cardinal labels inside the dial (kept upright for readability)
                        val cardinals = listOf(
                            0f to strings.cardinalNorth,
                            90f to strings.cardinalEast,
                            180f to strings.cardinalSouth,
                            270f to strings.cardinalWest
                        )
                        val textPaint = android.graphics.Paint().apply {
                            isAntiAlias = true
                            textAlign = android.graphics.Paint.Align.CENTER
                            textSize = 11.5.sp.toPx()
                            typeface = android.graphics.Typeface.create(
                                android.graphics.Typeface.SANS_SERIF,
                                android.graphics.Typeface.NORMAL
                            )
                        }
                        cardinals.forEach { (deg, label) ->
                            val rad = ((deg + compassRotation - 90f) * PI / 180.0)
                            val lx = center.x + (labelRadius * cos(rad)).toFloat()
                            val ly = center.y + (labelRadius * sin(rad)).toFloat() + 4.dp.toPx()
                            textPaint.color = if (deg == 0f) {
                                android.graphics.Color.WHITE
                            } else {
                                android.graphics.Color.argb(175, 220, 220, 220)
                            }
                            textPaint.isFakeBoldText = deg == 0f
                            drawContext.canvas.nativeCanvas.drawText(label, lx, ly, textPaint)
                        }

                        // Qibla pointer shaft + minimalist Kaaba badge on outer rim
                        rotate(degrees = relativeAngle, pivot = center) {
                            val badgeCenterY = center.y - outerRadius + 8.dp.toPx()
                            val badgeSize = 28.dp.toPx()
                            val halfBadge = badgeSize / 2f

                            // Precision pointer shaft from center pivot to Kaaba badge
                            drawLine(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        DimensionTokens.SnowWhite,
                                        DimensionTokens.SnowWhite.copy(alpha = 0.45f)
                                    ),
                                    startY = badgeCenterY + halfBadge,
                                    endY = center.y - 12.dp.toPx()
                                ),
                                start = Offset(center.x, badgeCenterY + halfBadge),
                                end = Offset(center.x, center.y - 12.dp.toPx()),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round
                            )

                            // Kaaba rounded square badge
                            drawRoundRect(
                                color = Color(0xFF141414),
                                topLeft = Offset(center.x - halfBadge, badgeCenterY - halfBadge),
                                size = Size(badgeSize, badgeSize),
                                cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                            )
                            drawRoundRect(
                                color = if (isAligned) DimensionTokens.SnowWhite else Color.White.copy(alpha = 0.72f),
                                topLeft = Offset(center.x - halfBadge, badgeCenterY - halfBadge),
                                size = Size(badgeSize, badgeSize),
                                cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                                style = Stroke(width = 1.4.dp.toPx())
                            )
                            // Iconic Kiswah horizontal band
                            drawLine(
                                color = DimensionTokens.SnowWhite,
                                start = Offset(center.x - halfBadge + 3.dp.toPx(), badgeCenterY - 4.dp.toPx()),
                                end = Offset(center.x + halfBadge - 3.dp.toPx(), badgeCenterY - 4.dp.toPx()),
                                strokeWidth = 2.6.dp.toPx(),
                                cap = StrokeCap.Butt
                            )
                            // Miniature Kaaba door
                            drawRoundRect(
                                color = DimensionTokens.SnowWhite,
                                topLeft = Offset(center.x - 2.4.dp.toPx(), badgeCenterY + 2.dp.toPx()),
                                size = Size(4.8.dp.toPx(), 8.dp.toPx()),
                                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                            )
                        }

                        // Center concentric precision pivot
                        drawCircle(
                            color = Color(0xFF121212),
                            radius = 12.dp.toPx(),
                            center = center
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.28f),
                            radius = 12.dp.toPx(),
                            center = center,
                            style = Stroke(width = 1.dp.toPx())
                        )
                        drawCircle(
                            color = DimensionTokens.SnowWhite,
                            radius = 4.2.dp.toPx(),
                            center = center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Subtle caption + clean floating degree readout (no boxy containers)
                Text(
                    text = strings.qiblaApproxCaption,
                    color = DimensionTokens.Ash,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = SakinahLocalization.digits("${bearingDeg}°", language, useArabicNumerals),
                    color = DimensionTokens.SnowWhite,
                    fontFamily = InterDisplayFontFamily,
                    fontSize = 36.sp,
                    lineHeight = 40.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.sp,
                    style = tnumStyle
                )
            }
        }
    }
    }
}
