package com.sakinah.app.ui.theme

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Responsive screen width buckets covering compact phones, standard/large phones,
 * unfolded foldables / landscape phones, and tablets.
 */
enum class ScreenWidthClass {
    SMALL,    // < 360dp (compact phones or high display zoom)
    STANDARD, // 360dp..599dp (standard & large portrait phones)
    MEDIUM,   // 600dp..839dp (unfolded foldables, small tablets, landscape phones)
    EXPANDED  // >= 840dp (large tablets, desktop)
}

@Immutable
data class AdaptiveLayoutMetrics(
    val widthClass: ScreenWidthClass = ScreenWidthClass.STANDARD,
    val screenWidthDp: Int = 411,
    val screenHeightDp: Int = 891,
    val isCompactHeight: Boolean = false,
    val horizontalPadding: Dp = 18.dp,
    val contentMaxWidth: Dp = Dp.Unspecified,
    val gridContentMaxWidth: Dp = Dp.Unspecified,
    val navBarMaxWidth: Dp = Dp.Unspecified,
    val gridColumns: Int = 2,
    val heroCountdownSp: TextUnit = 68.sp,
    val pageTitleSp: TextUnit = 42.sp,
    val compassDialSize: Dp = 268.dp,
    val rosaryRingSize: Dp = 236.dp
) {
    val isSmallPhone: Boolean get() = widthClass == ScreenWidthClass.SMALL
    val isWideScreen: Boolean get() = widthClass == ScreenWidthClass.MEDIUM || widthClass == ScreenWidthClass.EXPANDED
}

val LocalAdaptiveMetrics = staticCompositionLocalOf { AdaptiveLayoutMetrics() }

@Composable
fun rememberAdaptiveLayoutMetrics(): AdaptiveLayoutMetrics {
    val config = LocalConfiguration.current
    val widthDp = config.screenWidthDp
    val heightDp = config.screenHeightDp

    return remember(widthDp, heightDp) {
        val widthClass = when {
            widthDp < 360 -> ScreenWidthClass.SMALL
            widthDp < 600 -> ScreenWidthClass.STANDARD
            widthDp < 840 -> ScreenWidthClass.MEDIUM
            else -> ScreenWidthClass.EXPANDED
        }
        val isCompactHeight = heightDp < 640

        AdaptiveLayoutMetrics(
            widthClass = widthClass,
            screenWidthDp = widthDp,
            screenHeightDp = heightDp,
            isCompactHeight = isCompactHeight,
            horizontalPadding = when (widthClass) {
                ScreenWidthClass.SMALL -> 14.dp
                ScreenWidthClass.STANDARD -> 18.dp
                ScreenWidthClass.MEDIUM -> 24.dp
                ScreenWidthClass.EXPANDED -> 32.dp
            },
            contentMaxWidth = when (widthClass) {
                ScreenWidthClass.SMALL, ScreenWidthClass.STANDARD -> Dp.Unspecified
                ScreenWidthClass.MEDIUM -> 620.dp
                ScreenWidthClass.EXPANDED -> 700.dp
            },
            gridContentMaxWidth = when (widthClass) {
                ScreenWidthClass.SMALL, ScreenWidthClass.STANDARD -> Dp.Unspecified
                ScreenWidthClass.MEDIUM -> 720.dp
                ScreenWidthClass.EXPANDED -> 880.dp
            },
            navBarMaxWidth = when (widthClass) {
                ScreenWidthClass.SMALL, ScreenWidthClass.STANDARD -> Dp.Unspecified
                ScreenWidthClass.MEDIUM, ScreenWidthClass.EXPANDED -> 520.dp
            },
            gridColumns = when (widthClass) {
                ScreenWidthClass.SMALL, ScreenWidthClass.STANDARD -> 2
                ScreenWidthClass.MEDIUM -> 3
                ScreenWidthClass.EXPANDED -> 4
            },
            heroCountdownSp = when {
                widthClass == ScreenWidthClass.SMALL -> 52.sp
                isCompactHeight -> 56.sp
                widthClass == ScreenWidthClass.STANDARD -> 68.sp
                else -> 76.sp
            },
            pageTitleSp = when {
                widthClass == ScreenWidthClass.SMALL -> 34.sp
                isCompactHeight -> 34.sp
                widthClass == ScreenWidthClass.STANDARD -> 42.sp
                else -> 46.sp
            },
            compassDialSize = when {
                widthClass == ScreenWidthClass.SMALL || isCompactHeight -> 220.dp
                widthClass == ScreenWidthClass.STANDARD -> 268.dp
                else -> 304.dp
            },
            rosaryRingSize = when {
                widthClass == ScreenWidthClass.SMALL || isCompactHeight -> 196.dp
                widthClass == ScreenWidthClass.STANDARD -> 236.dp
                else -> 268.dp
            }
        )
    }
}

/**
 * Constrains content to a comfortable maximum width on wide screens (foldables, tablets, landscape)
 * while filling available width on phones. Pair with `Alignment.TopCenter` / `Alignment.CenterHorizontally`.
 */
fun Modifier.adaptiveContentWidth(maxWidth: Dp): Modifier =
    if (maxWidth != Dp.Unspecified) {
        this.widthIn(max = maxWidth).fillMaxWidth()
    } else {
        this.fillMaxWidth()
    }
