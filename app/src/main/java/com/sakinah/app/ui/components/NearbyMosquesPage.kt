package com.sakinah.app.ui.components

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakinah.app.data.location.NearbyMosque
import com.sakinah.app.data.location.NearbyMosquesRepository
import com.sakinah.app.domain.model.AppLanguage
import com.sakinah.app.domain.model.PrayerLocation
import com.sakinah.app.ui.theme.DimensionTokens
import com.sakinah.app.ui.theme.InterDisplayFontFamily
import com.sakinah.app.ui.theme.LocalAdaptiveMetrics
import com.sakinah.app.ui.theme.SakinahLocalization
import com.sakinah.app.ui.theme.adaptiveContentWidth
import java.util.Locale

/**
 * Nearby Mosques screen (OpenStreetMap Overpass API) styled in Sakinah's Dimension monochrome
 * frosted-glass aesthetic with Phosphor icons, distance badges, map shortcut, and one-tap directions.
 */
@Composable
fun NearbyMosquesPage(
    location: PrayerLocation,
    language: AppLanguage,
    useArabicNumerals: Boolean,
    isRaining: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isAr = language == AppLanguage.ARABIC
    fun dig(s: String): String = SakinahLocalization.digits(s, language, useArabicNumerals)
    val tnumStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")

    var refreshNonce by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var errorOccurred by remember { mutableStateOf(false) }
    var mosques by remember { mutableStateOf<List<NearbyMosque>>(emptyList()) }

    LaunchedEffect(location.latitude, location.longitude, refreshNonce) {
        isLoading = true
        errorOccurred = false
        val result = NearbyMosquesRepository.fetchNearbyMosques(
            location = location,
            forceRefresh = refreshNonce > 0
        )
        result.onSuccess { list ->
            mosques = list
            isLoading = false
        }.onFailure {
            errorOccurred = true
            isLoading = false
        }
    }

    fun openInMapApp(geoUri: Uri, fallbackWebUrl: String) {
        val geoIntent = Intent(Intent.ACTION_VIEW, geoUri)
        val launched = runCatching {
            context.startActivity(geoIntent)
            true
        }.getOrDefault(false)
        if (!launched) {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fallbackWebUrl)))
            }
        }
    }

    fun openMosqueDirections(mosque: NearbyMosque) {
        val label = Uri.encode(mosque.localizedName(language))
        val geoUri = Uri.parse("geo:${mosque.latitude},${mosque.longitude}?q=${mosque.latitude},${mosque.longitude}($label)")
        val fallbackUrl = "https://www.google.com/maps/search/?api=1&query=${mosque.latitude},${mosque.longitude}"
        openInMapApp(geoUri, fallbackUrl)
    }

    fun openAreaMap() {
        val query = Uri.encode(if (isAr) "مسجد" else "mosque")
        val geoUri = Uri.parse("geo:${location.latitude},${location.longitude}?q=$query")
        val fallbackUrl = "https://www.google.com/maps/search/?api=1&query=$query&center=${location.latitude},${location.longitude}"
        openInMapApp(geoUri, fallbackUrl)
    }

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
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header: Back + Title + Map + Refresh
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
        ) {
            val btnShape = RoundedCornerShape(DimensionTokens.RadiusPill)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(btnShape)
                    .background(DimensionTokens.Graphite.copy(alpha = 0.55f))
                    .border(1.dp, DimensionTokens.HairlineBorder, btnShape)
                    .clickable(onClick = onBack)
            ) {
                Icon(
                    painter = painterResource(id = SakinahIcons.CaretLeft),
                    contentDescription = null,
                    tint = DimensionTokens.SnowWhite,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = if (isAr) "المساجد القريبة" else "Nearby Mosques",
                color = DimensionTokens.SnowWhite,
                fontFamily = InterDisplayFontFamily,
                fontSize = 26.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(btnShape)
                    .background(DimensionTokens.Graphite.copy(alpha = 0.55f))
                    .border(1.dp, DimensionTokens.HairlineBorder, btnShape)
                    .clickable(onClick = ::openAreaMap)
            ) {
                Icon(
                    painter = painterResource(id = SakinahIcons.MapPin),
                    contentDescription = null,
                    tint = DimensionTokens.SnowWhite,
                    modifier = Modifier.size(17.dp)
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(btnShape)
                    .background(DimensionTokens.Graphite.copy(alpha = 0.55f))
                    .border(1.dp, DimensionTokens.HairlineBorder, btnShape)
                    .clickable { refreshNonce += 1 }
            ) {
                Icon(
                    painter = painterResource(id = SakinahIcons.ArrowsClockwise),
                    contentDescription = null,
                    tint = DimensionTokens.SnowWhite,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        // OpenStreetMap attribution note (matching reference layout)
        Text(
            text = if (isAr) {
                "بيانات المساجد © مساهمو OpenStreetMap. قد تكون التفاصيل غير مكتملة؛ يُرجى التأكد قبل الزيارة."
            } else {
                "Mosque data © OpenStreetMap contributors. Details may be incomplete; confirm before visiting."
            },
            color = DimensionTokens.Ash,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .clickable {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.openstreetmap.org/copyright")))
                    }
                }
        )

        when {
            isLoading -> {
                SakinahGlassCard(isRaining = isRaining) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp)
                    ) {
                        CircularProgressIndicator(
                            color = DimensionTokens.SnowWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = if (isAr) "جارٍ البحث عن المساجد القريبة..." else "Finding nearby mosques...",
                            color = DimensionTokens.Bone,
                            fontSize = 13.5.sp
                        )
                    }
                }
            }

            errorOccurred || mosques.isEmpty() -> {
                SakinahGlassCard(isRaining = isRaining) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = SakinahIcons.Mosque),
                            contentDescription = null,
                            tint = DimensionTokens.Ash,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = if (isAr) {
                                if (errorOccurred) "تعذّر تحميل المساجد القريبة. تحقّق من الاتصال وأعد المحاولة."
                                else "لم يتم العثور على مساجد ضمن نطاق 5 كم."
                            } else {
                                if (errorOccurred) "Unable to load nearby mosques. Check your connection and retry."
                                else "No mosques found within 5 km of this location."
                            },
                            color = DimensionTokens.Bone,
                            fontSize = 13.5.sp,
                            textAlign = TextAlign.Center
                        )
                        val ctaShape = RoundedCornerShape(DimensionTokens.RadiusPill)
                        Box(
                            modifier = Modifier
                                .clip(ctaShape)
                                .background(DimensionTokens.SnowWhite)
                                .clickable { refreshNonce += 1 }
                                .padding(horizontal = 18.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = if (isAr) "إعادة المحاولة" else "Retry",
                                color = DimensionTokens.Graphite,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            else -> {
                SakinahGlassCard(isRaining = isRaining) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        mosques.forEachIndexed { idx, mosque ->
                            if (idx > 0) {
                                HorizontalDivider(thickness = 1.dp, color = DimensionTokens.HairlineDivider)
                            }
                            val distText = if (mosque.distanceKm < 1.0) {
                                val meters = (mosque.distanceKm * 1000).toInt().coerceAtLeast(10)
                                dig(if (isAr) "$meters م" else "$meters m")
                            } else {
                                val formatted = String.format(Locale.US, "%.1f", mosque.distanceKm)
                                dig(if (isAr) "$formatted كم" else "$formatted km")
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { openMosqueDirections(mosque) }
                                    .padding(vertical = 13.dp)
                            ) {
                                val badgeShape = RoundedCornerShape(11.dp)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(badgeShape)
                                        .background(Color.White.copy(alpha = 0.10f))
                                        .border(1.dp, DimensionTokens.HairlineStrong, badgeShape)
                                ) {
                                    Icon(
                                        painter = painterResource(id = SakinahIcons.Mosque),
                                        contentDescription = null,
                                        tint = DimensionTokens.SnowWhite,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mosque.localizedName(language),
                                        color = DimensionTokens.SnowWhite,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (mosque.address.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = mosque.address,
                                            color = DimensionTokens.Ash,
                                            fontSize = 12.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                val pillShape = RoundedCornerShape(DimensionTokens.RadiusPill)
                                Box(
                                    modifier = Modifier
                                        .clip(pillShape)
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .border(1.dp, DimensionTokens.HairlineBorder, pillShape)
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = distText,
                                        color = DimensionTokens.SnowWhite,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        style = tnumStyle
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
