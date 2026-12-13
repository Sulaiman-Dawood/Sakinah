package com.sakinah.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakinah.app.R

/**
 * Pure achromatic Dimension design system tokens adapted for Sakinah over the live atmospheric sky.
 * Strictly monochromatic (#0a0a0a -> #161616 -> #ededed -> #ffffff) with crisp 1dp hairlines.
 */
object DimensionTokens {
    val VoidCanvas = Color(0xFF0A0A0A)
    val Graphite = Color(0xFF161616)
    val FrostedGlassTint = Color(0xFFD4D4D4)
    val InkBlack = Color(0xFF000000)
    val SnowWhite = Color(0xFFFFFFFF)
    val Bone = Color(0xFFEDEDED)
    val Ash = Color(0xFFC2C2C2)
    val Smoke = Color(0xFFB2B2B2)
    val Slate = Color(0xFF686868)
    val Hairline = Color(0xFFE5E5E5)

    // Translucent glass panels layered over the live sky: crisp Void Canvas veil + subtle 8% #D4D4D4 frost
    val GlassCardBase = Color(0x8C0A0A0A)
    val GlassCardFrosted = FrostedGlassTint.copy(alpha = 0.08f)
    val FloatingNavSurface = Color(0xCC161616)
    val HairlineBorder = Hairline.copy(alpha = 0.22f)
    val HairlineDivider = Hairline.copy(alpha = 0.14f)
    val HairlineStrong = Hairline.copy(alpha = 0.36f)

    // Radii
    val RadiusIcon = 4.dp
    val RadiusUi = 10.dp
    val RadiusFloatingNav = 19.dp
    val RadiusCard = 24.dp
    val RadiusLargeCard = 40.dp
    val RadiusPill = 9999.dp
}

/**
 * Bundled IBM Plex Sans Arabic (covers both crisp modern Arabic and clean geometric Latin/digits,
 * offline with zero Play Services dependency) so Arabic UI looks identical across all Android devices.
 */
val InterFontFamily = FontFamily(
    Font(R.font.ibm_plex_sans_arabic_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic_semibold, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_arabic_bold, FontWeight.Bold)
)

/**
 * Display font family for hero countdown & page headers (consistent across Arabic & English).
 */
val InterDisplayFontFamily = FontFamily(
    Font(R.font.ibm_plex_sans_arabic_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic_semibold, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_arabic_bold, FontWeight.Bold)
)

/**
 * Official King Fahd Complex Uthmanic Script Hafs fallback font.
 */
val UthmanicHafsFontFamily = FontFamily(
    Font(R.font.uthmanic_hafs, FontWeight.Normal)
)

/**
 * Official calligraphic Surah title font (renders "001surah".."114surah" in LTR as authentic Surah calligraphy).
 */
val SurahNamesFontFamily = FontFamily(
    Font(R.font.sura_names, FontWeight.Normal)
)

private val DimensionDarkColorScheme = darkColorScheme(
    primary = DimensionTokens.SnowWhite,
    onPrimary = DimensionTokens.Graphite,
    secondary = DimensionTokens.Bone,
    onSecondary = DimensionTokens.VoidCanvas,
    background = DimensionTokens.VoidCanvas,
    onBackground = DimensionTokens.Bone,
    surface = DimensionTokens.Graphite,
    onSurface = DimensionTokens.Bone,
    surfaceVariant = DimensionTokens.Graphite,
    onSurfaceVariant = DimensionTokens.Ash,
    outline = DimensionTokens.HairlineBorder
)

@Suppress("DEPRECATION")
private val SakinahPlatformTextStyle = PlatformTextStyle(includeFontPadding = false)
private val SakinahLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None
)

// Editorial typography tuned for IBM Plex Sans Arabic (zero letter-spacing so Arabic cursive shaping stays intact)
private val DimensionTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = InterDisplayFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 60.sp,
        lineHeight = 68.sp,
        letterSpacing = 0.sp,
        platformStyle = SakinahPlatformTextStyle,
        lineHeightStyle = SakinahLineHeightStyle
    ),
    displayMedium = TextStyle(
        fontFamily = InterDisplayFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 40.sp,
        lineHeight = 48.sp,
        letterSpacing = 0.sp,
        platformStyle = SakinahPlatformTextStyle,
        lineHeightStyle = SakinahLineHeightStyle
    ),
    headlineLarge = TextStyle(
        fontFamily = InterDisplayFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 32.sp,
        lineHeight = 42.sp,
        letterSpacing = 0.sp,
        platformStyle = SakinahPlatformTextStyle,
        lineHeightStyle = SakinahLineHeightStyle
    ),
    headlineMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 34.sp,
        letterSpacing = 0.sp,
        platformStyle = SakinahPlatformTextStyle,
        lineHeightStyle = SakinahLineHeightStyle
    ),
    titleLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp,
        platformStyle = SakinahPlatformTextStyle,
        lineHeightStyle = SakinahLineHeightStyle
    ),
    titleMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.sp,
        platformStyle = SakinahPlatformTextStyle,
        lineHeightStyle = SakinahLineHeightStyle
    ),
    titleSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp,
        platformStyle = SakinahPlatformTextStyle,
        lineHeightStyle = SakinahLineHeightStyle
    ),
    bodyLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 25.sp,
        letterSpacing = 0.sp,
        platformStyle = SakinahPlatformTextStyle,
        lineHeightStyle = SakinahLineHeightStyle
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp,
        platformStyle = SakinahPlatformTextStyle,
        lineHeightStyle = SakinahLineHeightStyle
    ),
    bodySmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp,
        platformStyle = SakinahPlatformTextStyle,
        lineHeightStyle = SakinahLineHeightStyle
    ),
    labelLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
        platformStyle = SakinahPlatformTextStyle,
        lineHeightStyle = SakinahLineHeightStyle
    ),
    labelMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.sp,
        platformStyle = SakinahPlatformTextStyle,
        lineHeightStyle = SakinahLineHeightStyle
    ),
    labelSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp,
        platformStyle = SakinahPlatformTextStyle,
        lineHeightStyle = SakinahLineHeightStyle
    )
)

@Composable
fun SakinahTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DimensionDarkColorScheme,
        typography = DimensionTypography,
        content = content
    )
}
