package com.sakinah.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import com.sakinah.app.R

/**
 * Official Lucide Icons (https://lucide.dev/, ISC license) bundled as crisp 24dp Android Vector Drawables.
 * Every UI icon in Sakinah comes directly from this unified human-designed Lucide icon set.
 */
object SakinahIcons {
    @DrawableRes val MoonStars: Int = R.drawable.ic_lucide_moon_star
    @DrawableRes val Download: Int = R.drawable.ic_lucide_download
    @DrawableRes val BookOpenText: Int = R.drawable.ic_lucide_book_open_text
    @DrawableRes val HandsPraying: Int = R.drawable.ic_lucide_book_heart
    @DrawableRes val FileText: Int = R.drawable.ic_lucide_file_text
    @DrawableRes val SquaresFour: Int = R.drawable.ic_lucide_layout_grid
    @DrawableRes val GearSix: Int = R.drawable.ic_lucide_settings

    @DrawableRes val Compass: Int = R.drawable.ic_lucide_compass
    @DrawableRes val Bell: Int = R.drawable.ic_lucide_bell
    @DrawableRes val CalendarDots: Int = R.drawable.ic_lucide_calendar_days
    @DrawableRes val Mosque: Int = R.drawable.ic_lucide_mosque
    @DrawableRes val SunHorizon: Int = R.drawable.ic_lucide_sunrise
    @DrawableRes val Sun: Int = R.drawable.ic_lucide_sun
    @DrawableRes val Bed: Int = R.drawable.ic_lucide_bed
    @DrawableRes val Drop: Int = R.drawable.ic_lucide_droplet
    @DrawableRes val House: Int = R.drawable.ic_lucide_house
    @DrawableRes val ForkKnife: Int = R.drawable.ic_lucide_utensils
    @DrawableRes val Heart: Int = R.drawable.ic_lucide_heart
    @DrawableRes val HeartFill: Int = R.drawable.ic_lucide_heart_fill
    @DrawableRes val Heartbeat: Int = R.drawable.ic_lucide_heart_pulse
    @DrawableRes val ShieldCheck: Int = R.drawable.ic_lucide_shield_check
    @DrawableRes val CloudRain: Int = R.drawable.ic_lucide_cloud_rain
    @DrawableRes val Users: Int = R.drawable.ic_lucide_users
    @DrawableRes val CirclesFour: Int = R.drawable.ic_lucide_graph_ring

    @DrawableRes val MagnifyingGlass: Int = R.drawable.ic_lucide_search
    @DrawableRes val BookmarkSimple: Int = R.drawable.ic_lucide_bookmark
    @DrawableRes val BookmarkSimpleFill: Int = R.drawable.ic_lucide_bookmark_fill
    @DrawableRes val ShareNetwork: Int = R.drawable.ic_lucide_share_2
    @DrawableRes val ListBullets: Int = R.drawable.ic_lucide_list
    @DrawableRes val ArrowsClockwise: Int = R.drawable.ic_lucide_rotate_cw

    @DrawableRes val CaretLeft: Int = R.drawable.ic_lucide_chevron_left
    @DrawableRes val CaretRight: Int = R.drawable.ic_lucide_chevron_right
    @DrawableRes val CaretDown: Int = R.drawable.ic_lucide_chevron_down
    @DrawableRes val CaretUp: Int = R.drawable.ic_lucide_chevron_up
    @DrawableRes val ArrowLeft: Int = R.drawable.ic_lucide_arrow_left
    @DrawableRes val ArrowUp: Int = R.drawable.ic_lucide_arrow_up
    @DrawableRes val BellSlash: Int = R.drawable.ic_lucide_bell_off

    @DrawableRes val Close: Int = R.drawable.ic_lucide_x
    @DrawableRes val Check: Int = R.drawable.ic_lucide_check
    @DrawableRes val CheckCircle: Int = R.drawable.ic_lucide_circle_check
    @DrawableRes val Plus: Int = R.drawable.ic_lucide_plus
    @DrawableRes val Minus: Int = R.drawable.ic_lucide_minus
    @DrawableRes val Play: Int = R.drawable.ic_lucide_play
    @DrawableRes val PlayFill: Int = R.drawable.ic_lucide_play_fill
    @DrawableRes val PauseFill: Int = R.drawable.ic_lucide_pause_fill
    @DrawableRes val StopFill: Int = R.drawable.ic_lucide_stop_fill
    @DrawableRes val SkipBackFill: Int = R.drawable.ic_lucide_skip_back_fill
    @DrawableRes val SkipForwardFill: Int = R.drawable.ic_lucide_skip_forward_fill
    @DrawableRes val Repeat: Int = R.drawable.ic_lucide_repeat
    @DrawableRes val Headphones: Int = R.drawable.ic_lucide_headphones
    @DrawableRes val MapPin: Int = R.drawable.ic_lucide_map_pin
    @DrawableRes val DotsThreeVertical: Int = R.drawable.ic_lucide_ellipsis_vertical
    @DrawableRes val Trash: Int = R.drawable.ic_lucide_trash_2
    @DrawableRes val Clock: Int = R.drawable.ic_lucide_clock
    @DrawableRes val Info: Int = R.drawable.ic_lucide_info
    @DrawableRes val Scale: Int = R.drawable.ic_lucide_scale
    @DrawableRes val Languages: Int = R.drawable.ic_lucide_languages
}

@Composable
fun SakinahIcon(
    @DrawableRes resId: Int,
    contentDescription: String? = null,
    tint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Icon(
        painter = painterResource(id = resId),
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier
    )
}
