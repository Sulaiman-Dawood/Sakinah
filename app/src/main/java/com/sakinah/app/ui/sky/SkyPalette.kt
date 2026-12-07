package com.sakinah.app.ui.sky

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.sakinah.app.domain.model.SkyCondition
import com.sakinah.app.domain.model.SkyMomentState
import kotlin.math.abs

data class SkyPalette(
    val zenith: Color,
    val upperSky: Color,
    val lowerSky: Color,
    val horizon: Color,
    val horizonGlow: Color,
    val cloudHighlight: Color,
    val cloudShadow: Color,
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassBorderTop: Color,
    val accent: Color
) {
    fun lerpTo(other: SkyPalette, fraction: Float): SkyPalette {
        val t = fraction.coerceIn(0f, 1f)
        return SkyPalette(
            zenith = lerp(zenith, other.zenith, t),
            upperSky = lerp(upperSky, other.upperSky, t),
            lowerSky = lerp(lowerSky, other.lowerSky, t),
            horizon = lerp(horizon, other.horizon, t),
            horizonGlow = lerp(horizonGlow, other.horizonGlow, t),
            cloudHighlight = lerp(cloudHighlight, other.cloudHighlight, t),
            cloudShadow = lerp(cloudShadow, other.cloudShadow, t),
            glassSurface = lerp(glassSurface, other.glassSurface, t),
            glassSurfaceElevated = lerp(glassSurfaceElevated, other.glassSurfaceElevated, t),
            glassBorderTop = lerp(glassBorderTop, other.glassBorderTop, t),
            accent = lerp(accent, other.accent, t)
        )
    }

    val gradientColors: List<Color>
        get() = listOf(zenith, upperSky, lowerSky, horizon)
}

/**
 * Resolves continuously interpolated Apple Weather-inspired atmospheric palettes
 * driven purely by local solar elevation, morning/evening direction, and clear/cloudy/rain sky state.
 */
object SkyPaletteResolver {

    val deepNightClear = SkyPalette(
        zenith = Color(0xFF040814),
        upperSky = Color(0xFF0A142B),
        lowerSky = Color(0xFF132242),
        horizon = Color(0xFF1D3158),
        horizonGlow = Color(0x22385B94),
        cloudHighlight = Color(0x3D49638E),
        cloudShadow = Color(0x4D0D172B),
        glassSurface = Color(0x52121E38),
        glassSurfaceElevated = Color(0x78182747),
        glassBorderTop = Color(0x36FFFFFF),
        accent = Color(0xFF9AC5FF)
    )

    val fajrDawnClear = SkyPalette(
        zenith = Color(0xFF0E1B3E),
        upperSky = Color(0xFF283D6F),
        lowerSky = Color(0xFF6B658E),
        horizon = Color(0xFFD99581),
        horizonGlow = Color(0x88F4AE8A),
        cloudHighlight = Color(0x88F7C6AE),
        cloudShadow = Color(0x5536436E),
        glassSurface = Color(0x4D1D294D),
        glassSurfaceElevated = Color(0x73273661),
        glassBorderTop = Color(0x42FFFFFF),
        accent = Color(0xFFF6C29F)
    )

    val sunriseClear = SkyPalette(
        zenith = Color(0xFF1A4B88),
        upperSky = Color(0xFF457BB6),
        lowerSky = Color(0xFF9AB4CE),
        horizon = Color(0xFFF2BC88),
        horizonGlow = Color(0x99FFD59E),
        cloudHighlight = Color(0xCCFFF2E0),
        cloudShadow = Color(0x557590B3),
        glassSurface = Color(0x471B4272),
        glassSurfaceElevated = Color(0x6E225088),
        glassBorderTop = Color(0x4DFFFFFF),
        accent = Color(0xFFFFD89E)
    )

    val middayClear = SkyPalette(
        zenith = Color(0xFF155AA2),
        upperSky = Color(0xFF2A78C4),
        lowerSky = Color(0xFF539BE0),
        horizon = Color(0xFF8CC1EE),
        horizonGlow = Color(0x55D6ECFF),
        cloudHighlight = Color(0xDDFFFFFF),
        cloudShadow = Color(0x4D7CA7D6),
        glassSurface = Color(0x4214457A),
        glassSurfaceElevated = Color(0x66195391),
        glassBorderTop = Color(0x52FFFFFF),
        accent = Color(0xFFFFE59D)
    )

    val asrAfternoonClear = SkyPalette(
        zenith = Color(0xFF1F5D9E),
        upperSky = Color(0xFF3E7CB8),
        lowerSky = Color(0xFF7CA7CE),
        horizon = Color(0xFFDDC19E),
        horizonGlow = Color(0x77FFE0B2),
        cloudHighlight = Color(0xDDFDF3E4),
        cloudShadow = Color(0x526D8DB5),
        glassSurface = Color(0x451D4A78),
        glassSurfaceElevated = Color(0x6B24588E),
        glassBorderTop = Color(0x4DFFFFFF),
        accent = Color(0xFFFFD794)
    )

    val maghribSunsetClear = SkyPalette(
        zenith = Color(0xFF182C5C),
        upperSky = Color(0xFF4D477B),
        lowerSky = Color(0xFFA95C6E),
        horizon = Color(0xFFEB8A52),
        horizonGlow = Color(0xAAFF9F5A),
        cloudHighlight = Color(0xAAFFB682),
        cloudShadow = Color(0x6649355C),
        glassSurface = Color(0x4F25264A),
        glassSurfaceElevated = Color(0x7532325F),
        glassBorderTop = Color(0x45FFFFFF),
        accent = Color(0xFFFFB784)
    )

    val ishaDuskClear = SkyPalette(
        zenith = Color(0xFF09132E),
        upperSky = Color(0xFF182752),
        lowerSky = Color(0xFF343B69),
        horizon = Color(0xFF5E4C6C),
        horizonGlow = Color(0x448E6582),
        cloudHighlight = Color(0x55756B94),
        cloudShadow = Color(0x5A1C2342),
        glassSurface = Color(0x54131D3B),
        glassSurfaceElevated = Color(0x781A274D),
        glassBorderTop = Color(0x3AFFFFFF),
        accent = Color(0xFFCBB8FF)
    )

    // Authentic moody Apple Weather-inspired rain palettes
    val rainNight = SkyPalette(
        zenith = Color(0xFF0A101B),
        upperSky = Color(0xFF131D2D),
        lowerSky = Color(0xFF1C293D),
        horizon = Color(0xFF28384F),
        horizonGlow = Color(0x22465B75),
        cloudHighlight = Color(0x45495C73),
        cloudShadow = Color(0x7A0E1624),
        glassSurface = Color(0x5E121C2C),
        glassSurfaceElevated = Color(0x8218253A),
        glassBorderTop = Color(0x36FFFFFF),
        accent = Color(0xFF9AC3E8)
    )

    val rainTwilight = SkyPalette(
        zenith = Color(0xFF1A2436),
        upperSky = Color(0xFF303D52),
        lowerSky = Color(0xFF4B586B),
        horizon = Color(0xFF6B6F7C),
        horizonGlow = Color(0x3A9C8E8C),
        cloudHighlight = Color(0x667C899C),
        cloudShadow = Color(0x75263142),
        glassSurface = Color(0x57202B3D),
        glassSurfaceElevated = Color(0x7D2A384F),
        glassBorderTop = Color(0x3DFFFFFF),
        accent = Color(0xFFD5C4B8)
    )

    val rainDay = SkyPalette(
        zenith = Color(0xFF2A3D52),
        upperSky = Color(0xFF3F546B),
        lowerSky = Color(0xFF5B7187),
        horizon = Color(0xFF7B8FA3),
        horizonGlow = Color(0x33B0C2D4),
        cloudHighlight = Color(0x809EB0C2),
        cloudShadow = Color(0x6E384B5E),
        glassSurface = Color(0x5423364A),
        glassSurfaceElevated = Color(0x7A2C445C),
        glassBorderTop = Color(0x45FFFFFF),
        accent = Color(0xFFC8E0F5)
    )

    fun resolve(moment: SkyMomentState): SkyPalette {
        val clearPalette = resolveClearPalette(
            solarAlt = moment.solarAltitudeDegrees,
            isMorning = moment.minuteOfDay < 750f
        )

        val rainPalette = resolveRainPalette(moment.solarAltitudeDegrees)

        return when (moment.skyCondition) {
            SkyCondition.CLEAR -> clearPalette
            SkyCondition.PARTLY_CLOUDY -> clearPalette.lerpTo(rainPalette, 0.34f)
            SkyCondition.RAIN -> clearPalette.lerpTo(rainPalette, 0.88f)
        }
    }

    private fun resolveClearPalette(solarAlt: Double, isMorning: Boolean): SkyPalette {
        return if (isMorning) {
            when {
                solarAlt <= -14.0 -> deepNightClear
                solarAlt <= -6.0 -> deepNightClear.lerpTo(fajrDawnClear, norm(solarAlt, -14.0, -6.0))
                solarAlt <= 2.0 -> fajrDawnClear.lerpTo(sunriseClear, norm(solarAlt, -6.0, 2.0))
                solarAlt <= 18.0 -> sunriseClear.lerpTo(middayClear, norm(solarAlt, 2.0, 18.0))
                else -> middayClear
            }
        } else {
            when {
                solarAlt >= 28.0 -> middayClear
                solarAlt >= 12.0 -> middayClear.lerpTo(asrAfternoonClear, norm(28.0 - solarAlt, 0.0, 16.0))
                solarAlt >= -1.0 -> asrAfternoonClear.lerpTo(maghribSunsetClear, norm(12.0 - solarAlt, 0.0, 13.0))
                solarAlt >= -9.0 -> maghribSunsetClear.lerpTo(ishaDuskClear, norm(-1.0 - solarAlt, 0.0, 8.0))
                solarAlt >= -16.0 -> ishaDuskClear.lerpTo(deepNightClear, norm(-9.0 - solarAlt, 0.0, 7.0))
                else -> deepNightClear
            }
        }
    }

    private fun resolveRainPalette(solarAlt: Double): SkyPalette = when {
        solarAlt <= -10.0 -> rainNight
        solarAlt <= 2.0 -> rainNight.lerpTo(rainTwilight, norm(solarAlt, -10.0, 2.0))
        solarAlt <= 14.0 -> rainTwilight.lerpTo(rainDay, norm(solarAlt, 2.0, 14.0))
        else -> rainDay
    }

    private fun norm(value: Double, min: Double, max: Double): Float {
        if (abs(max - min) < 1e-6) return 0f
        return ((value - min) / (max - min)).toFloat().coerceIn(0f, 1f)
    }
}
