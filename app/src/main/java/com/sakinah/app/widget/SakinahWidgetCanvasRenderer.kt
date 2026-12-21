package com.sakinah.app.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.DrawableCompat
import com.sakinah.app.R
import com.sakinah.app.domain.model.ActivePrayerInfo
import com.sakinah.app.domain.model.AppLanguage
import com.sakinah.app.domain.model.PrayerName
import com.sakinah.app.domain.model.PrayerSchedule
import com.sakinah.app.domain.model.QuranProgressState
import com.sakinah.app.domain.model.UserSettings
import com.sakinah.app.domain.prayer.HijriDateFormatter
import com.sakinah.app.ui.theme.QuranLocalization
import com.sakinah.app.ui.theme.SakinahLocalization
import java.time.DayOfWeek
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * High-DPI Canvas renderer for all 6 Sakinah home-screen widgets using the exact bundled
 * IBM Plex Sans Arabic typography, true RTL/LTR alignment (independent of device OS locale),
 * and responsive proportional scaling for any One UI / Android launcher widget size.
 */
internal object SakinahWidgetCanvasRenderer {

    private data class WidgetFonts(
        val regular: Typeface,
        val medium: Typeface,
        val semiBold: Typeface,
        val bold: Typeface
    )

    @Volatile
    private var cachedFonts: WidgetFonts? = null

    private fun fonts(context: Context): WidgetFonts {
        cachedFonts?.let { return it }
        val reg = ResourcesCompat.getFont(context, R.font.ibm_plex_sans_arabic_regular) ?: Typeface.SANS_SERIF
        val med = ResourcesCompat.getFont(context, R.font.ibm_plex_sans_arabic_medium) ?: reg
        val semi = ResourcesCompat.getFont(context, R.font.ibm_plex_sans_arabic_semibold) ?: med
        val bold = ResourcesCompat.getFont(context, R.font.ibm_plex_sans_arabic_bold) ?: Typeface.DEFAULT_BOLD
        return WidgetFonts(reg, med, semi, bold).also { cachedFonts = it }
    }

    data class WidgetSizeDp(val widthDp: Float, val heightDp: Float)

    fun resolveWidgetSizeDp(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        defaultWidthDp: Float,
        defaultHeightDp: Float
    ): WidgetSizeDp {
        val opts = manager.getAppWidgetOptions(appWidgetId)
        val isLandscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val w = if (isLandscape) {
            opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
        } else {
            opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
        }
        val h = if (isLandscape) {
            opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
        } else {
            val maxH = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
            if (maxH > 0) maxH else opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
        }
        return WidgetSizeDp(
            widthDp = (if (w > 40) w.toFloat() else defaultWidthDp).coerceIn(110f, 520f),
            heightDp = (if (h > 40) h.toFloat() else defaultHeightDp).coerceIn(90f, 520f)
        )
    }

    private fun createBitmapAndScale(context: Context, sizeDp: WidgetSizeDp): Pair<Bitmap, Float> {
        val deviceDensity = context.resources.displayMetrics.density.coerceIn(1.5f, 3.0f)
        // Keep bitmap crisp at device density while safely capped under Binder IPC limits
        val maxPixels = 420_000f
        val rawPixels = sizeDp.widthDp * deviceDensity * sizeDp.heightDp * deviceDensity
        val scale = if (rawPixels > maxPixels) {
            deviceDensity * sqrt(maxPixels / rawPixels)
        } else {
            deviceDensity
        }
        val wPx = (sizeDp.widthDp * scale).roundToInt().coerceAtLeast(160)
        val hPx = (sizeDp.heightDp * scale).roundToInt().coerceAtLeast(120)
        return Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888) to scale
    }

    private fun makePaint(
        typeface: Typeface,
        sizePx: Float,
        color: Int,
        align: Paint.Align = Paint.Align.LEFT
    ): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        this.typeface = typeface
        this.textSize = sizePx
        this.color = color
        this.textAlign = align
    }

    private fun fitText(text: String, paint: TextPaint, maxWidthPx: Float): String {
        if (maxWidthPx <= 4f) return ""
        return TextUtils.ellipsize(text, paint, maxWidthPx, TextUtils.TruncateAt.END).toString()
    }

    private fun drawTintedIcon(
        context: Context,
        canvas: Canvas,
        @DrawableRes iconRes: Int,
        left: Float,
        top: Float,
        sizePx: Float,
        tintColor: Int
    ) {
        val raw = ContextCompat.getDrawable(context, iconRes) ?: return
        val drawable = DrawableCompat.wrap(raw.mutate())
        DrawableCompat.setTint(drawable, tintColor)
        drawable.setBounds(
            left.roundToInt(),
            top.roundToInt(),
            (left + sizePx).roundToInt(),
            (top + sizePx).roundToInt()
        )
        drawable.draw(canvas)
    }

    private fun baselineForCenterY(paint: Paint, centerY: Float): Float {
        val fm = paint.fontMetrics
        return centerY - (fm.ascent + fm.descent) * 0.5f
    }

    private fun baselineForTop(paint: Paint, topY: Float): Float = topY - paint.fontMetrics.ascent

    // ============================================================================================
    // 1. NEXT PRAYER WIDGET (2x2 / 3x2 / 4x2)
    // ============================================================================================
    fun renderNextPrayer(
        context: Context,
        sizeDp: WidgetSizeDp,
        cityName: String,
        eyebrow: String,
        prayerName: String,
        prayerTime: String,
        hijriShort: String,
        isAr: Boolean
    ): Bitmap {
        val (bitmap, s) = createBitmapAndScale(context, sizeDp)
        val canvas = Canvas(bitmap)
        val f = fonts(context)
        val w = bitmap.width.toFloat()
        val h = bitmap.height.toFloat()

        val minDim = min(sizeDp.widthDp, sizeDp.heightDp)
        val scaleFactor = (minDim / 155f).coerceIn(0.85f, 1.45f)
        val padX = (14f * scaleFactor).coerceIn(12f, 20f) * s
        val padY = (13f * scaleFactor).coerceIn(11f, 18f) * s

        val startX = if (isAr) w - padX else padX
        val endX = if (isAr) padX else w - padX
        val startAlign = if (isAr) Paint.Align.RIGHT else Paint.Align.LEFT
        val endAlign = if (isAr) Paint.Align.LEFT else Paint.Align.RIGHT

        // Top Row: City (start) + MoonStar icon (end)
        val iconSize = (15f * scaleFactor).coerceIn(14f, 21f) * s
        val cityPaint = makePaint(f.medium, (11.5f * scaleFactor).coerceIn(10.5f, 15.5f) * s, 0xFFC8C8C8.toInt(), startAlign)
        val topCenterY = padY + iconSize * 0.5f
        val iconLeft = if (isAr) padX else w - padX - iconSize
        drawTintedIcon(context, canvas, R.drawable.ic_lucide_moon_star, iconLeft, padY, iconSize, 0xFFFFFFFF.toInt())
        val cityMaxW = (w - padX * 2f - iconSize - 8f * s).coerceAtLeast(20f)
        canvas.drawText(fitText(cityName, cityPaint, cityMaxW), startX, baselineForCenterY(cityPaint, topCenterY), cityPaint)

        // Bottom Row reserve: Chronometer pill sits natively on Start edge; Hijri date drawn on End edge
        val bottomRowH = (24f * scaleFactor).coerceIn(22f, 32f) * s
        val bottomCenterY = h - padY - bottomRowH * 0.5f
        if (hijriShort.isNotBlank()) {
            val hijriPaint = makePaint(f.regular, (10.5f * scaleFactor).coerceIn(9.5f, 14f) * s, 0xFFB8B8B8.toInt(), endAlign)
            val hijriMaxW = (w - padX * 2f) * 0.48f
            canvas.drawText(fitText(hijriShort, hijriPaint, hijriMaxW), endX, baselineForCenterY(hijriPaint, bottomCenterY), hijriPaint)
        }

        // Middle Hero Block: vertically centered between top row & bottom row, strictly Start-aligned!
        val middleTop = padY + iconSize + 6f * s
        val middleBottom = h - padY - bottomRowH - 6f * s
        val middleHeight = (middleBottom - middleTop).coerceAtLeast(40f * s)

        val eyebrowPaint = makePaint(f.regular, (11f * scaleFactor).coerceIn(10f, 14.5f) * s, 0xFFB4B4B4.toInt(), startAlign)
        val nameScale = ((minDim / 150f) * (if (sizeDp.widthDp > 220f) 1.18f else 1.0f)).coerceIn(0.9f, 1.65f)
        val namePaint = makePaint(f.bold, (23f * nameScale).coerceIn(20f, 36f) * s, 0xFFFFFFFF.toInt(), startAlign)
        val timePaint = makePaint(f.semiBold, (14.5f * scaleFactor).coerceIn(13f, 20f) * s, 0xFFEDEDED.toInt(), startAlign)

        val eyebrowH = eyebrowPaint.fontMetrics.descent - eyebrowPaint.fontMetrics.ascent
        val nameH = namePaint.fontMetrics.descent - namePaint.fontMetrics.ascent
        val timeH = timePaint.fontMetrics.descent - timePaint.fontMetrics.ascent
        val gap1 = 2f * scaleFactor * s
        val gap2 = 3f * scaleFactor * s
        val totalBlockH = eyebrowH + gap1 + nameH + gap2 + timeH
        val blockTop = middleTop + ((middleHeight - totalBlockH) * 0.5f).coerceAtLeast(0f)

        val maxW = (w - padX * 2f).coerceAtLeast(20f)
        var y = blockTop
        canvas.drawText(fitText(eyebrow, eyebrowPaint, maxW), startX, baselineForTop(eyebrowPaint, y), eyebrowPaint)
        y += eyebrowH + gap1
        canvas.drawText(fitText(prayerName, namePaint, maxW), startX, baselineForTop(namePaint, y), namePaint)
        y += nameH + gap2
        canvas.drawText(fitText(prayerTime, timePaint, maxW), startX, baselineForTop(timePaint, y), timePaint)

        return bitmap
    }

    // ============================================================================================
    // 2. PRAYER SCHEDULE WIDGET (4x2 / 3x2 / 2x2)
    // ============================================================================================
    fun renderPrayerSchedule(
        context: Context,
        sizeDp: WidgetSizeDp,
        cityName: String,
        hijriFull: String,
        schedule: PrayerSchedule,
        activePrayer: ActivePrayerInfo,
        settings: UserSettings,
        highlightedPrayer: PrayerName = activePrayer.nextPrayerName
    ): Bitmap {
        val (bitmap, s) = createBitmapAndScale(context, sizeDp)
        val canvas = Canvas(bitmap)
        val f = fonts(context)
        val w = bitmap.width.toFloat()
        val h = bitmap.height.toFloat()
        val lang = settings.language
        val isAr = lang == AppLanguage.ARABIC
        val arNums = settings.useArabicNumerals

        val widthScale = (sizeDp.widthDp / 320f).coerceIn(0.76f, 1.25f)
        val heightScale = (sizeDp.heightDp / 145f).coerceIn(0.85f, 1.30f)
        val headerScale = min(widthScale, heightScale).coerceIn(0.85f, 1.22f)

        val padX = (14f * widthScale).coerceIn(10f, 18f) * s
        val padY = (13f * heightScale).coerceIn(11f, 18f) * s

        val startX = if (isAr) w - padX else padX
        val startAlign = if (isAr) Paint.Align.RIGHT else Paint.Align.LEFT

        // Header Start side: City + Hijri (End side reserved for native live Chronometer pill)
        val cityPaint = makePaint(f.bold, (15f * headerScale).coerceIn(13f, 18f) * s, 0xFFFFFFFF.toInt(), startAlign)
        val hijriPaint = makePaint(f.regular, (11f * headerScale).coerceIn(9.5f, 13.5f) * s, 0xFFB8B8B8.toInt(), startAlign)
        val headerTextMaxW = (w - padX * 2f) * 0.56f

        val cityH = cityPaint.fontMetrics.descent - cityPaint.fontMetrics.ascent
        val hijriH = hijriPaint.fontMetrics.descent - hijriPaint.fontMetrics.ascent
        canvas.drawText(fitText(cityName, cityPaint, headerTextMaxW), startX, baselineForTop(cityPaint, padY), cityPaint)
        canvas.drawText(fitText(hijriFull, hijriPaint, headerTextMaxW), startX, baselineForTop(hijriPaint, padY + cityH + 2f * s), hijriPaint)

        val headerBottom = padY + cityH + 2f * s + hijriH

        // Subtle horizontal divider separating header from 6-column prayer strip
        val dividerY = headerBottom + (8f * heightScale).coerceIn(6f, 12f) * s
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x22FFFFFF
            strokeWidth = 1f * s
        }
        canvas.drawLine(padX, dividerY, w - padX, dividerY, dividerPaint)

        // 6-Column Prayer Grid (Right-to-Left in Arabic, Left-to-Right in English!)
        val slots = listOf(
            PrayerName.FAJR to schedule.fajr,
            PrayerName.SUNRISE to schedule.sunrise,
            PrayerName.DHUHR to schedule.dhuhr,
            PrayerName.ASR to schedule.asr,
            PrayerName.MAGHRIB to schedule.maghrib,
            PrayerName.ISHA to schedule.isha
        )
        val orderedSlots = if (isAr) slots.reversed() else slots

        val compactPattern = if (settings.use24HourFormat) "HH:mm" else "h:mm"
        val formatter = DateTimeFormatter.ofPattern(compactPattern, Locale.US)

        val gridTop = dividerY + (6f * heightScale).coerceIn(5f, 10f) * s
        val gridBottom = h - padY
        val gridAvailableH = (gridBottom - gridTop).coerceAtLeast(44f * s)

        val colGap = (3f * widthScale).coerceIn(2f, 5f) * s
        val colWidth = (w - padX * 2f - colGap * 5f) / 6f

        // Compact, well-proportioned pill height (never stretches absurdly tall!)
        val lblSize = (10.5f * widthScale).coerceIn(9f, 13f) * s
        val timeSize = (13f * widthScale).coerceIn(10.5f, 16f) * s
        val lblPaint = makePaint(f.medium, lblSize, 0xFFB8B8B8.toInt(), Paint.Align.CENTER)
        val timePaint = makePaint(f.semiBold, timeSize, 0xFFEDEDED.toInt(), Paint.Align.CENTER)

        val lblH = lblPaint.fontMetrics.descent - lblPaint.fontMetrics.ascent
        val timeH = timePaint.fontMetrics.descent - timePaint.fontMetrics.ascent
        val innerGap = (5f * heightScale).coerceIn(4f, 8f) * s
        val pillPadV = (9f * heightScale).coerceIn(7f, 13f) * s
        val pillH = min(gridAvailableH, lblH + innerGap + timeH + pillPadV * 2f)
        val pillTop = gridTop + (gridAvailableH - pillH) * 0.5f
        val pillBottom = pillTop + pillH
        val pillRadius = 11f * s

        val activeFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x2EFFFFFF
            style = Paint.Style.FILL
        }
        val activeBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x8CFFFFFF.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 1.1f * s
        }

        val isFriday = schedule.date.dayOfWeek == DayOfWeek.FRIDAY
        orderedSlots.forEachIndexed { index, (prayer, time) ->
            val colLeft = padX + index * (colWidth + colGap)
            val colCenterX = colLeft + colWidth * 0.5f
            val isNext = highlightedPrayer == prayer

            if (isNext) {
                val rect = RectF(colLeft, pillTop, colLeft + colWidth, pillBottom)
                canvas.drawRoundRect(rect, pillRadius, pillRadius, activeFillPaint)
                canvas.drawRoundRect(rect, pillRadius, pillRadius, activeBorderPaint)
            }

            lblPaint.color = if (isNext) 0xFFFFFFFF.toInt() else 0xFFB8B8B8.toInt()
            lblPaint.typeface = if (isNext) f.semiBold else f.medium
            timePaint.color = if (isNext) 0xFFFFFFFF.toInt() else if (prayer == PrayerName.SUNRISE) 0xFFD4D4D4.toInt() else 0xFFEDEDED.toInt()
            timePaint.typeface = if (isNext) f.bold else f.semiBold

            val contentTop = pillTop + (pillH - (lblH + innerGap + timeH)) * 0.5f
            val maxColTextW = (colWidth - 4f * s).coerceAtLeast(14f)
            val labelText = fitText(prayer.localizedCompactName(lang, isFriday), lblPaint, maxColTextW)
            val timeText = SakinahLocalization.digits(time.format(formatter), lang, arNums)

            canvas.drawText(labelText, colCenterX, baselineForTop(lblPaint, contentTop), lblPaint)
            canvas.drawText(fitText(timeText, timePaint, maxColTextW), colCenterX, baselineForTop(timePaint, contentTop + lblH + innerGap), timePaint)
        }

        return bitmap
    }

    // ============================================================================================
    // 3. ALL PRAYERS & SUNNAH WIDGET (4x3 / 3x3)
    // ============================================================================================
    fun renderAllPrayersExtended(
        context: Context,
        sizeDp: WidgetSizeDp,
        cityName: String,
        hijriFull: String,
        now: ZonedDateTime,
        schedule: PrayerSchedule,
        activePrayer: ActivePrayerInfo,
        settings: UserSettings,
        highlightedPrayer: PrayerName = activePrayer.nextPrayerName
    ): Bitmap {
        val (bitmap, s) = createBitmapAndScale(context, sizeDp)
        val canvas = Canvas(bitmap)
        val f = fonts(context)
        val w = bitmap.width.toFloat()
        val h = bitmap.height.toFloat()
        val lang = settings.language
        val isAr = lang == AppLanguage.ARABIC
        val arNums = settings.useArabicNumerals
        val strings = SakinahLocalization.strings(lang)

        val widthScale = (sizeDp.widthDp / 330f).coerceIn(0.78f, 1.22f)
        val heightScale = (sizeDp.heightDp / 240f).coerceIn(0.80f, 1.25f)
        val scale = min(widthScale, heightScale)

        val padX = (14f * widthScale).coerceIn(10f, 18f) * s
        val padY = (12f * heightScale).coerceIn(10f, 16f) * s

        val startX = if (isAr) w - padX else padX
        val startAlign = if (isAr) Paint.Align.RIGHT else Paint.Align.LEFT
        val endAlign = if (isAr) Paint.Align.LEFT else Paint.Align.RIGHT

        // Header Start: City + Hijri (End reserved for native live Chronometer pill)
        val cityPaint = makePaint(f.bold, (14.5f * scale).coerceIn(12.5f, 17f) * s, 0xFFFFFFFF.toInt(), startAlign)
        val hijriPaint = makePaint(f.regular, (10.5f * scale).coerceIn(9.5f, 13f) * s, 0xFFB8B8B8.toInt(), startAlign)
        val headerMaxW = (w - padX * 2f) * 0.56f

        val cityH = cityPaint.fontMetrics.descent - cityPaint.fontMetrics.ascent
        val hijriH = hijriPaint.fontMetrics.descent - hijriPaint.fontMetrics.ascent
        canvas.drawText(fitText(cityName, cityPaint, headerMaxW), startX, baselineForTop(cityPaint, padY), cityPaint)
        canvas.drawText(fitText(hijriFull, hijriPaint, headerMaxW), startX, baselineForTop(hijriPaint, padY + cityH + 2f * s), hijriPaint)

        // Horizontal divider
        val divY = padY + cityH + 2f * s + hijriH + 7f * scale * s
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x24FFFFFF
            strokeWidth = 1f * s
        }
        canvas.drawLine(padX, divY, w - padX, divY, divPaint)

        // Two equal columns:
        // Arabic RTL: Right = Primary 6 prayers, Left = Sunnah 5 times
        // English LTR: Left = Primary 6 prayers, Right = Sunnah 5 times
        val bodyTop = divY + 6f * scale * s
        val bodyBottom = h - padY
        val bodyH = (bodyBottom - bodyTop).coerceAtLeast(80f * s)
        val centerGap = 12f * widthScale * s
        val colW = (w - padX * 2f - centerGap) * 0.5f

        val primaryLeft = if (isAr) padX + colW + centerGap else padX
        val primaryRight = primaryLeft + colW
        val sunnahLeft = if (isAr) padX else padX + colW + centerGap
        val sunnahRight = sunnahLeft + colW

        // Vertical hairline divider
        val vDivX = w * 0.5f
        canvas.drawLine(vDivX, bodyTop + 2f * s, vDivX, bodyBottom - 2f * s, divPaint)

        // Primary 6 Prayers
        val primarySlots = listOf(
            PrayerName.FAJR to schedule.fajr,
            PrayerName.SUNRISE to schedule.sunrise,
            PrayerName.DHUHR to schedule.dhuhr,
            PrayerName.ASR to schedule.asr,
            PrayerName.MAGHRIB to schedule.maghrib,
            PrayerName.ISHA to schedule.isha
        )
        val rowH = bodyH / 6f
        val pNamePaint = makePaint(f.semiBold, (12f * scale).coerceIn(10.5f, 14.5f) * s, 0xFFEDEDED.toInt(), startAlign)
        val pTimePaint = makePaint(f.semiBold, (11.5f * scale).coerceIn(10f, 14f) * s, 0xFFEDEDED.toInt(), endAlign)
        val activeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x2EFFFFFF; style = Paint.Style.FILL }
        val activeStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x80FFFFFF.toInt(); style = Paint.Style.STROKE; strokeWidth = 1f * s }

        val rowPadX = 6f * widthScale * s
        val pStartX = if (isAr) primaryRight - rowPadX else primaryLeft + rowPadX
        val pEndX = if (isAr) primaryLeft + rowPadX else primaryRight - rowPadX

        val isFriday = schedule.date.dayOfWeek == DayOfWeek.FRIDAY
        primarySlots.forEachIndexed { idx, (prayer, time) ->
            val rTop = bodyTop + idx * rowH
            val rCenterY = rTop + rowH * 0.5f
            val isNext = highlightedPrayer == prayer
            val isPassed = !isNext && !time.isAfter(now)

            if (isNext) {
                val pillRect = RectF(primaryLeft, rTop + 1.5f * s, primaryRight, rTop + rowH - 1.5f * s)
                canvas.drawRoundRect(pillRect, 9f * s, 9f * s, activeFill)
                canvas.drawRoundRect(pillRect, 9f * s, 9f * s, activeStroke)
            }

            val rowColor = when {
                isNext -> 0xFFFFFFFF.toInt()
                isPassed -> 0x78EDEDED
                else -> 0xFFEDEDED.toInt()
            }
            pNamePaint.color = rowColor
            pNamePaint.typeface = if (isNext) f.bold else f.medium
            pTimePaint.color = rowColor
            pTimePaint.typeface = if (isNext) f.bold else f.semiBold

            val timeStr = SakinahLocalization.formatTime(time, settings.use24HourFormat, lang, arNums)
            val timeW = pTimePaint.measureText(timeStr)
            val nameMaxW = (colW - rowPadX * 2f - timeW - 6f * s).coerceAtLeast(24f)

            canvas.drawText(fitText(prayer.localizedName(lang, isFriday), pNamePaint, nameMaxW), pStartX, baselineForCenterY(pNamePaint, rCenterY), pNamePaint)
            canvas.drawText(timeStr, pEndX, baselineForCenterY(pTimePaint, rCenterY), pTimePaint)
        }

        // Sunnah Column (Header + 4 single-line rows + 2-line Witr)
        val sStartX = if (isAr) sunnahRight - rowPadX else sunnahLeft + rowPadX
        val sEndX = if (isAr) sunnahLeft + rowPadX else sunnahRight - rowPadX
        val sunnahHeaderPaint = makePaint(f.semiBold, (10.5f * scale).coerceIn(9.5f, 12.5f) * s, 0xA8EDEDED.toInt(), startAlign)
        val sunnahHeaderH = (sunnahHeaderPaint.fontMetrics.descent - sunnahHeaderPaint.fontMetrics.ascent) + 4f * s
        canvas.drawText(
            if (isAr) "النوافل" else "Sunnah",
            sStartX,
            baselineForTop(sunnahHeaderPaint, bodyTop + 1f * s),
            sunnahHeaderPaint
        )

        val sunnahBodyTop = bodyTop + sunnahHeaderH
        val sunnahBodyH = (bodyBottom - sunnahBodyTop).coerceAtLeast(60f * s)
        val sunnahItems = listOf(
            strings.duhaRowTitle to "≈ ${SakinahLocalization.formatTime(schedule.duhaStart, settings.use24HourFormat, lang, arNums)}",
            strings.firstThirdRowTitle to "≈ ${SakinahLocalization.formatTime(schedule.firstThirdOfNight, settings.use24HourFormat, lang, arNums)}",
            strings.midnightRowTitle to "≈ ${SakinahLocalization.formatTime(schedule.islamicMidnight, settings.use24HourFormat, lang, arNums)}",
            strings.qiyamRowTitle to "≈ ${SakinahLocalization.formatTime(schedule.lastThirdOfNight, settings.use24HourFormat, lang, arNums)}"
        )
        val sRowH = sunnahBodyH / 5.35f
        val sNamePaint = makePaint(f.regular, (10.8f * scale).coerceIn(9.5f, 13f) * s, 0xC4EDEDED.toInt(), startAlign)
        val sTimePaint = makePaint(f.medium, (10.3f * scale).coerceIn(9f, 12.5f) * s, 0xD4EDEDED.toInt(), endAlign)

        sunnahItems.forEachIndexed { idx, (label, timeStr) ->
            val rCenterY = sunnahBodyTop + (idx + 0.5f) * sRowH
            val timeW = sTimePaint.measureText(timeStr)
            val nameMaxW = (colW - rowPadX * 2f - timeW - 5f * s).coerceAtLeast(20f)
            canvas.drawText(fitText(label, sNamePaint, nameMaxW), sStartX, baselineForCenterY(sNamePaint, rCenterY), sNamePaint)
            canvas.drawText(timeStr, sEndX, baselineForCenterY(sTimePaint, rCenterY), sTimePaint)
        }

        // Witr (2-line row cleanly aligned to Start edge)
        val witrStart = SakinahLocalization.formatTime(schedule.isha.plusMinutes(30), settings.use24HourFormat, lang, arNums)
        val witrEnd = SakinahLocalization.formatTime(schedule.nextDayFajr, settings.use24HourFormat, lang, arNums)
        val witrTop = sunnahBodyTop + 4f * sRowH
        val witrRangePaint = makePaint(f.regular, (9.5f * scale).coerceIn(8.5f, 11.5f) * s, 0xC4EDEDED.toInt(), startAlign)
        val witrMaxW = (colW - rowPadX * 2f).coerceAtLeast(24f)
        val witrLblH = sNamePaint.fontMetrics.descent - sNamePaint.fontMetrics.ascent
        val witrRangeH = witrRangePaint.fontMetrics.descent - witrRangePaint.fontMetrics.ascent
        val witrBlockTop = witrTop + ((bodyBottom - witrTop) - (witrLblH + 2f * s + witrRangeH)) * 0.5f
        canvas.drawText(fitText(strings.witrRowTitle, sNamePaint, witrMaxW), sStartX, baselineForTop(sNamePaint, witrBlockTop), sNamePaint)
        canvas.drawText(fitText("≈ $witrStart – $witrEnd", witrRangePaint, witrMaxW), sStartX, baselineForTop(witrRangePaint, witrBlockTop + witrLblH + 2f * s), witrRangePaint)

        return bitmap
    }

    // ============================================================================================
    // 4. DAILY DUA WIDGET (4x2 / 3x2 / 2x2)
    // ============================================================================================
    fun renderDailyDua(
        context: Context,
        sizeDp: WidgetSizeDp,
        duaArabicText: String,
        duaSource: String,
        lang: AppLanguage
    ): Bitmap {
        val (bitmap, s) = createBitmapAndScale(context, sizeDp)
        val canvas = Canvas(bitmap)
        val f = fonts(context)
        val w = bitmap.width.toFloat()
        val h = bitmap.height.toFloat()
        val isAr = lang == AppLanguage.ARABIC

        val minDim = min(sizeDp.widthDp, sizeDp.heightDp)
        val scale = (minDim / 145f).coerceIn(0.86f, 1.32f)
        val padX = (15f * scale).coerceIn(12f, 20f) * s
        val padY = (14f * scale).coerceIn(11f, 18f) * s

        val startX = if (isAr) w - padX else padX
        val endX = if (isAr) padX else w - padX
        val startAlign = if (isAr) Paint.Align.RIGHT else Paint.Align.LEFT
        val endAlign = if (isAr) Paint.Align.LEFT else Paint.Align.RIGHT

        // Header Row: [Icon + "دعاء اليوم"] on Start edge, "سكينة" on End edge
        val iconSize = (15f * scale).coerceIn(13f, 20f) * s
        val headerCenterY = padY + iconSize * 0.5f
        val iconLeft = if (isAr) w - padX - iconSize else padX
        drawTintedIcon(context, canvas, R.drawable.ic_lucide_book_heart, iconLeft, padY, iconSize, 0xFFFFFFFF.toInt())

        val eyebrowPaint = makePaint(f.semiBold, (12f * scale).coerceIn(11f, 15f) * s, 0xFFC8C8C8.toInt(), startAlign)
        val tagPaint = makePaint(f.regular, (11f * scale).coerceIn(10f, 13.5f) * s, 0xFF9E9E9E.toInt(), endAlign)

        val eyebrowText = if (isAr) "دعاء اليوم" else "Daily Dua"
        val tagText = if (isAr) "سكينة" else "Sakinah"
        val eyebrowX = if (isAr) iconLeft - 7f * s else iconLeft + iconSize + 7f * s
        val tagW = tagPaint.measureText(tagText)
        val eyebrowMaxW = (w - padX * 2f - iconSize - 7f * s - tagW - 10f * s).coerceAtLeast(24f)

        canvas.drawText(fitText(eyebrowText, eyebrowPaint, eyebrowMaxW), eyebrowX, baselineForCenterY(eyebrowPaint, headerCenterY), eyebrowPaint)
        canvas.drawText(tagText, endX, baselineForCenterY(tagPaint, headerCenterY), tagPaint)

        // Footer: Dua source on Start edge
        val sourcePaint = makePaint(f.regular, (11f * scale).coerceIn(10f, 13.5f) * s, 0xFFB4B4B4.toInt(), startAlign)
        val sourceH = sourcePaint.fontMetrics.descent - sourcePaint.fontMetrics.ascent
        val sourceTop = h - padY - sourceH
        canvas.drawText(fitText(duaSource, sourcePaint, w - padX * 2f), startX, baselineForTop(sourcePaint, sourceTop), sourcePaint)

        // Middle Arabic Dua Body (auto-sized StaticLayout centered vertically, right-aligned for Arabic!)
        val bodyTop = padY + iconSize + 8f * s
        val bodyBottom = sourceTop - 8f * s
        val bodyH = (bodyBottom - bodyTop).coerceAtLeast(36f * s)
        val bodyW = (w - padX * 2f).roundToInt().coerceAtLeast(80)

        val baseSp = (16f + (sizeDp.widthDp - 180f) * 0.02f).coerceIn(15.5f, 20.5f) * (sizeDp.heightDp / 145f).coerceIn(0.92f, 1.22f)
        var textSizePx = baseSp.coerceIn(14.5f, 22f) * s
        var layout: StaticLayout
        val duaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            typeface = f.medium
            color = 0xFFFFFFFF.toInt()
        }
        while (true) {
            duaPaint.textSize = textSizePx
            layout = StaticLayout.Builder.obtain(duaArabicText, 0, duaArabicText.length, duaPaint, bodyW)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, 1.24f)
                .setIncludePad(false)
                .setMaxLines(4)
                .setEllipsize(TextUtils.TruncateAt.END)
                .build()
            if (layout.height <= bodyH || textSizePx <= 12.5f * s) break
            textSizePx -= 1f * s
        }

        val drawTop = bodyTop + ((bodyH - layout.height) * 0.5f).coerceAtLeast(0f)
        canvas.save()
        canvas.translate(padX, drawTop)
        layout.draw(canvas)
        canvas.restore()

        return bitmap
    }

    // ============================================================================================
    // 5. KHATMAH PROGRESS WIDGET (4x2 / 3x2 / 2x2)
    // ============================================================================================
    fun renderQuranProgress(
        context: Context,
        sizeDp: WidgetSizeDp,
        progress: QuranProgressState,
        settings: UserSettings
    ): Bitmap {
        val (bitmap, s) = createBitmapAndScale(context, sizeDp)
        val canvas = Canvas(bitmap)
        val f = fonts(context)
        val w = bitmap.width.toFloat()
        val h = bitmap.height.toFloat()
        val lang = settings.language
        val isAr = lang == AppLanguage.ARABIC
        val arNums = settings.useArabicNumerals
        val qStrings = QuranLocalization.strings(lang)
        fun dig(str: String): String = SakinahLocalization.digits(str, lang, arNums)

        val minDim = min(sizeDp.widthDp, sizeDp.heightDp)
        val scale = (minDim / 145f).coerceIn(0.86f, 1.32f)
        val padX = (15f * scale).coerceIn(12f, 20f) * s
        val padY = (14f * scale).coerceIn(11f, 18f) * s

        val startX = if (isAr) w - padX else padX
        val endX = if (isAr) padX else w - padX
        val startAlign = if (isAr) Paint.Align.RIGHT else Paint.Align.LEFT
        val endAlign = if (isAr) Paint.Align.LEFT else Paint.Align.RIGHT

        // Header Row: [Icon + "الختمة"] on Start edge, Badge Pill on End edge
        val iconSize = (15f * scale).coerceIn(13f, 20f) * s
        val headerH = (22f * scale).coerceIn(20f, 28f) * s
        val headerCenterY = padY + headerH * 0.5f
        val iconLeft = if (isAr) w - padX - iconSize else padX
        drawTintedIcon(context, canvas, R.drawable.ic_lucide_book_open_text, iconLeft, headerCenterY - iconSize * 0.5f, iconSize, 0xFFFFFFFF.toInt())

        val eyebrowPaint = makePaint(f.semiBold, (12f * scale).coerceIn(11f, 15f) * s, 0xFFC8C8C8.toInt(), startAlign)
        val eyebrowText = if (isAr) "الختمة" else "Khatmah"
        val eyebrowX = if (isAr) iconLeft - 7f * s else iconLeft + iconSize + 7f * s

        var badgeReservedW = 0f
        if (progress.khatmahActive) {
            val badgeText = if (progress.isTodayWirdGoalReached) {
                if (isAr) "اكتمل الورد" else "Goal Complete"
            } else {
                dig("${progress.todayWirdCompletedCount}/${progress.todayWirdTotalPages}")
            }
            val badgePaint = makePaint(f.semiBold, (10.5f * scale).coerceIn(9.5f, 13f) * s, 0xFFFFFFFF.toInt(), Paint.Align.CENTER)
            val bPadH = 9f * scale * s
            val bPadV = 4f * scale * s
            val bTextW = badgePaint.measureText(badgeText)
            val bTextH = badgePaint.fontMetrics.descent - badgePaint.fontMetrics.ascent
            val bW = bTextW + bPadH * 2f
            val bH = bTextH + bPadV * 2f
            val bLeft = if (isAr) padX else w - padX - bW
            val bTop = headerCenterY - bH * 0.5f
            val bRect = RectF(bLeft, bTop, bLeft + bW, bTop + bH)
            canvas.drawRoundRect(bRect, bH * 0.5f, bH * 0.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x24FFFFFF })
            canvas.drawRoundRect(bRect, bH * 0.5f, bH * 0.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x38FFFFFF
                style = Paint.Style.STROKE
                strokeWidth = 1f * s
            })
            canvas.drawText(badgeText, bRect.centerX(), baselineForCenterY(badgePaint, bRect.centerY()), badgePaint)
            badgeReservedW = bW + 10f * s
        }
        val eyebrowMaxW = (w - padX * 2f - iconSize - 7f * s - badgeReservedW).coerceAtLeast(24f)
        canvas.drawText(fitText(eyebrowText, eyebrowPaint, eyebrowMaxW), eyebrowX, baselineForCenterY(eyebrowPaint, headerCenterY), eyebrowPaint)

        // Bottom Progress Section (if Khatmah active)
        var footerTop = h - padY
        if (progress.khatmahActive) {
            val done = progress.khatmahCompletedPages.size.coerceIn(0, 604)
            val fraction = (done / 604f).coerceIn(0f, 1f)
            val barH = (5.5f * scale).coerceIn(5f, 8f) * s
            val barTop = h - padY - barH
            val barRect = RectF(padX, barTop, w - padX, barTop + barH)
            canvas.drawRoundRect(barRect, barH * 0.5f, barH * 0.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x2BFFFFFF })
            if (fraction > 0f) {
                val fillW = ((w - padX * 2f) * fraction).coerceAtLeast(barH)
                val fillRect = if (isAr) {
                    RectF(w - padX - fillW, barTop, w - padX, barTop + barH)
                } else {
                    RectF(padX, barTop, padX + fillW, barTop + barH)
                }
                canvas.drawRoundRect(fillRect, barH * 0.5f, barH * 0.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() })
            }

            val progLblPaint = makePaint(f.regular, (11f * scale).coerceIn(10f, 13.5f) * s, 0xFFB4B4B4.toInt(), startAlign)
            val progValPaint = makePaint(f.semiBold, (11f * scale).coerceIn(10f, 13.5f) * s, 0xFFEDEDED.toInt(), endAlign)
            val progH = progLblPaint.fontMetrics.descent - progLblPaint.fontMetrics.ascent
            val progTop = barTop - 6f * s - progH

            val valStr = dig("$done / 604")
            val valW = progValPaint.measureText(valStr)
            val lblMaxW = (w - padX * 2f - valW - 10f * s).coerceAtLeast(24f)

            canvas.drawText(fitText(qStrings.quranKhatmahProgressLabel, progLblPaint, lblMaxW), startX, baselineForTop(progLblPaint, progTop), progLblPaint)
            canvas.drawText(valStr, endX, baselineForTop(progValPaint, progTop), progValPaint)
            footerTop = progTop - 8f * s
        }

        // Middle Content Block (vertically centered, strictly Start-aligned!)
        val midTop = padY + headerH + 6f * s
        val midH = (footerTop - midTop).coerceAtLeast(36f * s)

        val titleText = if (progress.khatmahActive) {
            dig(
                if (isAr) "صفحات ${progress.todayWirdStartPage}–${progress.todayWirdEndPage}"
                else "Pages ${progress.todayWirdStartPage}–${progress.todayWirdEndPage}"
            )
        } else {
            if (isAr) "ابدأ ختمة" else "Start a Khatmah"
        }

        val subtitleText = if (progress.khatmahActive) {
            val daysLeft = progress.khatmahDaysLeft
            val daysLeftText = when {
                daysLeft <= 0 -> if (isAr) "اليوم الأخير" else "Final day"
                daysLeft == 1 -> if (isAr) "متبقي يوم واحد" else "1 day left"
                else -> if (isAr) "متبقي $daysLeft يوماً" else "$daysLeft days left"
            }
            val paceText = when {
                progress.khatmahPagesAhead > 0 -> {
                    val n = progress.khatmahPagesAhead
                    if (isAr) "متقدم بـ $n صفحة" else "Ahead by $n ${if (n == 1) "page" else "pages"}"
                }
                progress.khatmahPagesBehindPrior > 0 -> {
                    val behind = progress.khatmahPagesBehindPrior
                    val toTarget = progress.khatmahPagesToDailyTarget
                    if (isAr) "متأخر بـ $behind · متبقي $toTarget للهدف"
                    else "Behind by $behind · $toTarget to target"
                }
                progress.khatmahPagesToDailyTarget == 0 -> if (isAr) "على المسار اليومي" else "On target"
                else -> {
                    val toTarget = progress.khatmahPagesToDailyTarget
                    if (isAr) "متبقي $toTarget صفحة لورد اليوم"
                    else "$toTarget ${if (toTarget == 1) "page" else "pages"} to target"
                }
            }
            dig("$daysLeftText · $paceText")
        } else {
            if (isAr) "اضغط لتحديد خطة الختمة اليومية" else "Tap to set your daily Quran goal"
        }

        val titlePaint = makePaint(f.bold, (21f * scale).coerceIn(18f, 28f) * s, 0xFFFFFFFF.toInt(), startAlign)
        val subPaint = makePaint(f.regular, (12f * scale).coerceIn(11f, 15f) * s, 0xFFC8C8C8.toInt(), startAlign)

        val titleH = titlePaint.fontMetrics.descent - titlePaint.fontMetrics.ascent
        val subH = subPaint.fontMetrics.descent - subPaint.fontMetrics.ascent
        val gap = 4f * scale * s
        val blockTop = midTop + ((midH - (titleH + gap + subH)) * 0.5f).coerceAtLeast(0f)
        val maxW = (w - padX * 2f).coerceAtLeast(24f)

        canvas.drawText(fitText(titleText, titlePaint, maxW), startX, baselineForTop(titlePaint, blockTop), titlePaint)
        canvas.drawText(fitText(subtitleText, subPaint, maxW), startX, baselineForTop(subPaint, blockTop + titleH + gap), subPaint)

        return bitmap
    }

    // ============================================================================================
    // 6. TASBEEH WIDGET (2x2 / 3x3 / 4x2)
    // ============================================================================================
    fun renderTasbeeh(
        context: Context,
        sizeDp: WidgetSizeDp,
        title: String,
        phrase: String,
        countText: String,
        targetText: String,
        isAr: Boolean
    ): Bitmap {
        val (bitmap, s) = createBitmapAndScale(context, sizeDp)
        val canvas = Canvas(bitmap)
        val f = fonts(context)
        val w = bitmap.width.toFloat()
        val h = bitmap.height.toFloat()

        val minDim = min(sizeDp.widthDp, sizeDp.heightDp)
        val scale = (minDim / 145f).coerceIn(0.86f, 1.85f)
        val padX = (13f * scale.coerceAtMost(1.35f)).coerceIn(11f, 20f) * s
        val padY = (12f * scale.coerceAtMost(1.35f)).coerceIn(10f, 18f) * s

        val startX = if (isAr) w - padX else padX
        val startAlign = if (isAr) Paint.Align.RIGHT else Paint.Align.LEFT

        // Header Row: Title (Start edge) + Circular Reset Icon (End edge)
        val btnSize = (26f * scale.coerceAtMost(1.35f)).coerceIn(24f, 36f) * s
        val headerCenterY = padY + btnSize * 0.5f
        val btnLeft = if (isAr) padX else w - padX - btnSize
        val btnCenterX = btnLeft + btnSize * 0.5f

        canvas.drawCircle(btnCenterX, headerCenterY, btnSize * 0.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x24FFFFFF })
        canvas.drawCircle(btnCenterX, headerCenterY, btnSize * 0.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x42FFFFFF
            style = Paint.Style.STROKE
            strokeWidth = 1f * s
        })
        val resetIconSize = btnSize * 0.52f
        drawTintedIcon(
            context,
            canvas,
            R.drawable.ic_lucide_rotate_cw,
            btnCenterX - resetIconSize * 0.5f,
            headerCenterY - resetIconSize * 0.5f,
            resetIconSize,
            0xFFFFFFFF.toInt()
        )

        val titlePaint = makePaint(f.semiBold, (12f * scale.coerceAtMost(1.35f)).coerceIn(11f, 16f) * s, 0xFFC8C8C8.toInt(), startAlign)
        val titleMaxW = (w - padX * 2f - btnSize - 8f * s).coerceAtLeast(24f)
        canvas.drawText(fitText(title, titlePaint, titleMaxW), startX, baselineForCenterY(titlePaint, headerCenterY), titlePaint)

        // Centered Tap Area: Phrase + Big Count + Progress Target (scales generously for 3x3!)
        val bodyTop = padY + btnSize + 4f * s
        val bodyBottom = h - padY
        val bodyH = (bodyBottom - bodyTop).coerceAtLeast(48f * s)

        val phrasePaint = makePaint(f.semiBold, (15.5f * scale).coerceIn(13.5f, 28f) * s, 0xFFEDEDED.toInt(), Paint.Align.CENTER)
        val countPaint = makePaint(f.bold, (36f * scale).coerceIn(30f, 68f) * s, 0xFFFFFFFF.toInt(), Paint.Align.CENTER)
        val targetPaint = makePaint(f.regular, (11.5f * scale).coerceIn(10.5f, 18f) * s, 0xFFB4B4B4.toInt(), Paint.Align.CENTER)

        val phraseH = phrasePaint.fontMetrics.descent - phrasePaint.fontMetrics.ascent
        val countH = countPaint.fontMetrics.descent - countPaint.fontMetrics.ascent
        val targetH = targetPaint.fontMetrics.descent - targetPaint.fontMetrics.ascent
        val gap1 = 4f * scale * s
        val gap2 = 3f * scale * s
        val totalH = phraseH + gap1 + countH + gap2 + targetH
        val blockTop = bodyTop + ((bodyH - totalH) * 0.5f).coerceAtLeast(0f)

        val centerX = w * 0.5f
        val maxW = (w - padX * 2f).coerceAtLeast(24f)
        var y = blockTop
        canvas.drawText(fitText(phrase, phrasePaint, maxW), centerX, baselineForTop(phrasePaint, y), phrasePaint)
        y += phraseH + gap1
        canvas.drawText(countText, centerX, baselineForTop(countPaint, y), countPaint)
        y += countH + gap2
        canvas.drawText(targetText, centerX, baselineForTop(targetPaint, y), targetPaint)

        return bitmap
    }
}
