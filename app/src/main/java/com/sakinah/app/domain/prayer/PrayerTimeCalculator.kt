package com.sakinah.app.domain.prayer

import com.sakinah.app.domain.model.ActivePrayerInfo
import com.sakinah.app.domain.model.AsrMethod
import com.sakinah.app.domain.model.CalculationMethod
import com.sakinah.app.domain.model.HighLatitudeRule
import com.sakinah.app.domain.model.PrayerLocation
import com.sakinah.app.domain.model.PrayerName
import com.sakinah.app.domain.model.PrayerSchedule
import com.sakinah.app.domain.model.QiblaInfo
import com.sakinah.app.domain.model.SkyCondition
import com.sakinah.app.domain.model.SkyMomentState
import com.sakinah.app.domain.model.SkyPhase
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Pure-Kotlin astronomical Islamic prayer time engine based on Jean Meeus / NOAA solar
 * position formulas, supporting all major global conventions, high-latitude fallback rules,
 * Qibla great-circle bearing, and continuous solar elevation tracking for the living sky.
 */
object PrayerTimeCalculator {

    private const val KAABA_LAT = 21.422487
    private const val KAABA_LON = 39.826206
    private const val EARTH_RADIUS_KM = 6371.0088
    private const val SUNRISE_SUNSET_ALTITUDE = -0.8333

    private data class SolarCoordinates(
        val declinationRad: Double,
        val equationOfTimeHours: Double
    )

    fun calculateSchedule(
        date: LocalDate,
        location: PrayerLocation,
        method: CalculationMethod,
        asrMethod: AsrMethod = AsrMethod.STANDARD,
        highLatitudeRule: HighLatitudeRule = HighLatitudeRule.ANGLE_BASED,
        minuteOffsets: com.sakinah.app.domain.model.PrayerMinuteOffsets = com.sakinah.app.domain.model.PrayerMinuteOffsets(),
        daylightSavingEnabled: Boolean = false
    ): PrayerSchedule {
        val zone = location.zone
        val dayStart = date.atStartOfDay(zone)
        val offsetHours = dayStart.offset.totalSeconds / 3600.0

        val times = computeDayHours(date, location.latitude, location.longitude, offsetHours, method, asrMethod, highLatitudeRule)

        val nextDate = date.plusDays(1)
        val nextDayStart = nextDate.atStartOfDay(zone)
        val nextOffsetHours = nextDayStart.offset.totalSeconds / 3600.0
        val nextTimes = computeDayHours(nextDate, location.latitude, location.longitude, nextOffsetHours, method, asrMethod, highLatitudeRule)

        val dstMin = if (daylightSavingEnabled) 60L else 0L
        val fajr = hoursToZonedDateTime(date, times.fajr, zone).plusMinutes(minuteOffsets.fajr.toLong() + dstMin)
        val sunrise = hoursToZonedDateTime(date, times.sunrise, zone).plusMinutes(minuteOffsets.sunrise.toLong() + dstMin)
        val dhuhr = hoursToZonedDateTime(date, times.dhuhr, zone).plusMinutes(minuteOffsets.dhuhr.toLong() + dstMin)
        val asr = hoursToZonedDateTime(date, times.asr, zone).plusMinutes(minuteOffsets.asr.toLong() + dstMin)
        val maghrib = hoursToZonedDateTime(date, times.maghrib, zone).plusMinutes(minuteOffsets.maghrib.toLong() + dstMin)
        val isha = hoursToZonedDateTime(date, times.isha, zone).plusMinutes(minuteOffsets.isha.toLong() + dstMin)
        val nextDayFajr = hoursToZonedDateTime(nextDate, nextTimes.fajr, zone).plusMinutes(minuteOffsets.fajr.toLong() + dstMin)

        // Dhuha begins ~20 minutes after sunrise; optimal mid-morning reminder ~2h before Dhuhr (clamped >= sunrise + 20m)
        val earliestDhuha = sunrise.plusMinutes(20)
        val midDhuha = dhuhr.minusHours(2)
        val dhuha = if (midDhuha.isAfter(earliestDhuha)) midDhuha else earliestDhuha

        val nightDurationSeconds = Duration.between(maghrib, nextDayFajr).seconds.coerceAtLeast(1L)
        val firstThirdOfNight = maghrib.plusSeconds(nightDurationSeconds / 3L)
        val islamicMidnight = maghrib.plusSeconds(nightDurationSeconds / 2L)
        val lastThirdOfNight = maghrib.plusSeconds((nightDurationSeconds * 2L) / 3L)

        return PrayerSchedule(
            date = date,
            location = location,
            fajr = fajr,
            sunrise = sunrise,
            duhaStart = earliestDhuha,
            dhuha = dhuha,
            dhuhr = dhuhr,
            asr = asr,
            maghrib = maghrib,
            isha = isha,
            nextDayFajr = nextDayFajr,
            firstThirdOfNight = firstThirdOfNight,
            islamicMidnight = islamicMidnight,
            lastThirdOfNight = lastThirdOfNight
        )
    }

    fun calculateActivePrayer(
        now: ZonedDateTime,
        schedule: PrayerSchedule
    ): ActivePrayerInfo {
        val (currentPhase, windowStart, nextName, nextTime) = when {
            now.isBefore(schedule.fajr) -> {
                val yesterdayIsha = schedule.isha.minusDays(1)
                Quad(PrayerName.ISHA, yesterdayIsha, PrayerName.FAJR, schedule.fajr)
            }
            now.isBefore(schedule.sunrise) -> {
                Quad(PrayerName.FAJR, schedule.fajr, PrayerName.SUNRISE, schedule.sunrise)
            }
            now.isBefore(schedule.dhuhr) -> {
                Quad(PrayerName.SUNRISE, schedule.sunrise, PrayerName.DHUHR, schedule.dhuhr)
            }
            now.isBefore(schedule.asr) -> {
                Quad(PrayerName.DHUHR, schedule.dhuhr, PrayerName.ASR, schedule.asr)
            }
            now.isBefore(schedule.maghrib) -> {
                Quad(PrayerName.ASR, schedule.asr, PrayerName.MAGHRIB, schedule.maghrib)
            }
            now.isBefore(schedule.isha) -> {
                Quad(PrayerName.MAGHRIB, schedule.maghrib, PrayerName.ISHA, schedule.isha)
            }
            else -> {
                Quad(PrayerName.ISHA, schedule.isha, PrayerName.FAJR, schedule.nextDayFajr)
            }
        }

        val remainingMillis = Duration.between(now, nextTime).toMillis().coerceAtLeast(0L)
        val windowTotal = Duration.between(windowStart, nextTime).toMillis().coerceAtLeast(1L)
        val windowElapsed = Duration.between(windowStart, now).toMillis().coerceIn(0L, windowTotal)
        val windowProgress = (windowElapsed.toFloat() / windowTotal.toFloat()).coerceIn(0f, 1f)

        val daylightTotal = Duration.between(schedule.fajr, schedule.maghrib).toMillis().coerceAtLeast(1L)
        val daylightElapsed = Duration.between(schedule.fajr, now).toMillis().coerceIn(0L, daylightTotal)
        val daylightProgress = (daylightElapsed.toFloat() / daylightTotal.toFloat()).coerceIn(0f, 1f)
        val daylightMinutes = Duration.between(schedule.fajr, schedule.maghrib).toMinutes().coerceAtLeast(0L)

        return ActivePrayerInfo(
            currentPhaseName = currentPhase,
            nextPrayerName = nextName,
            nextPrayerTime = nextTime,
            remainingMillis = remainingMillis,
            currentWindowProgress = windowProgress,
            daylightProgress = daylightProgress,
            daylightDurationMinutes = daylightMinutes
        )
    }

    /**
     * Computes continuous solar altitude, sun/moon arc positions, horizon glow, and star visibility
     * for smooth Apple Weather-style night-to-day atmospheric transitions.
     */
    fun calculateSkyMoment(
        now: ZonedDateTime,
        schedule: PrayerSchedule,
        skyCondition: SkyCondition
    ): SkyMomentState {
        val minuteOfDay = now.hour * 60f + now.minute + now.second / 60f
        val solarAltitude = calculateSolarAltitudeDegrees(
            now = now,
            latitude = schedule.location.latitude,
            longitude = schedule.location.longitude
        )

        val sunriseMin = toMinuteOfDay(schedule.sunrise)
        val maghribMin = toMinuteOfDay(schedule.maghrib)
        val fajrMin = toMinuteOfDay(schedule.fajr)
        val asrMin = toMinuteOfDay(schedule.asr)
        val ishaMin = toMinuteOfDay(schedule.isha)

        val dayLen = (maghribMin - sunriseMin).coerceAtLeast(60f)
        val isSunUp = minuteOfDay in sunriseMin..maghribMin
        val sunArcProgress = if (isSunUp) {
            ((minuteOfDay - sunriseMin) / dayLen).coerceIn(0f, 1f)
        } else {
            -1f
        }

        val nightLen = (1440f - maghribMin) + sunriseMin
        val moonArcProgress = if (!isSunUp && nightLen > 1f) {
            val elapsedNight = if (minuteOfDay > maghribMin) {
                minuteOfDay - maghribMin
            } else {
                (1440f - maghribMin) + minuteOfDay
            }
            (elapsedNight / nightLen).coerceIn(0f, 1f)
        } else {
            -1f
        }

        val phase = when {
            minuteOfDay < fajrMin - 20f -> SkyPhase.DEEP_NIGHT
            minuteOfDay < sunriseMin - 8f -> SkyPhase.FAJR_DAWN
            minuteOfDay < sunriseMin + 45f -> SkyPhase.SUNRISE
            minuteOfDay < asrMin -> SkyPhase.DAYLIGHT
            minuteOfDay < maghribMin - 25f -> SkyPhase.ASR_GOLDEN
            minuteOfDay < ishaMin - 15f -> SkyPhase.MAGHRIB_SUNSET
            minuteOfDay < ishaMin + 15f -> SkyPhase.ISHA_DUSK
            else -> SkyPhase.DEEP_NIGHT
        }

        // Smooth daylight factor based on solar altitude (-14° astronomical twilight -> +16° full day)
        val daylightFactor = smoothstep(-14.0, 16.0, solarAltitude).toFloat()

        // Horizon warmth peaks around sunrise and sunset (-7° to +10° altitude)
        val warmthBell = if (solarAltitude in -12.0..18.0) {
            val distFromHorizon = abs(solarAltitude - 1.5)
            (1.0 - (distFromHorizon / 16.5).coerceIn(0.0, 1.0)).let { it * it }
        } else {
            0.0
        }.toFloat()

        // Stars fade cleanly from -12° (full) down to -1° (invisible)
        val baseStarVis = (1.0 - smoothstep(-12.0, -1.0, solarAltitude)).toFloat()
        val starVisibility = when (skyCondition) {
            SkyCondition.CLEAR -> baseStarVis
            SkyCondition.PARTLY_CLOUDY -> baseStarVis * 0.45f
            SkyCondition.RAIN -> baseStarVis * 0.08f
        }

        val lunarPhaseFraction = computeLunarPhaseFraction(now.toLocalDate())

        return SkyMomentState(
            solarAltitudeDegrees = solarAltitude,
            sunArcProgress = sunArcProgress,
            moonArcProgress = moonArcProgress,
            minuteOfDay = minuteOfDay,
            phase = phase,
            skyCondition = skyCondition,
            daylightFactor = daylightFactor,
            horizonWarmth = warmthBell,
            starVisibility = starVisibility,
            lunarPhaseFraction = lunarPhaseFraction
        )
    }

    fun calculateQibla(latitude: Double, longitude: Double): QiblaInfo {
        val phi1 = Math.toRadians(latitude)
        val phi2 = Math.toRadians(KAABA_LAT)
        val deltaLon = Math.toRadians(KAABA_LON - longitude)

        val y = sin(deltaLon) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaLon)
        val bearing = (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0

        val dPhi = phi2 - phi1
        val a = sin(dPhi / 2.0).let { it * it } +
            cos(phi1) * cos(phi2) * sin(deltaLon / 2.0).let { it * it }
        val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
        val distanceKm = EARTH_RADIUS_KM * c

        return QiblaInfo(bearingDegrees = bearing, distanceKm = distanceKm)
    }

    fun calculateSolarAltitudeDegrees(
        now: ZonedDateTime,
        latitude: Double,
        longitude: Double
    ): Double {
        val utcHours = now.withZoneSameInstant(java.time.ZoneOffset.UTC).let {
            it.hour + it.minute / 60.0 + it.second / 3600.0
        }
        val jd = julianDay(now.toLocalDate()) + (utcHours - 12.0) / 24.0
        val solar = solarCoordinates(jd)

        val solarTimeHours = utcHours + longitude / 15.0 + solar.equationOfTimeHours
        val hourAngleRad = Math.toRadians((solarTimeHours - 12.0) * 15.0)
        val latRad = Math.toRadians(latitude)

        val sinAlt = sin(latRad) * sin(solar.declinationRad) +
            cos(latRad) * cos(solar.declinationRad) * cos(hourAngleRad)
        return Math.toDegrees(asin(sinAlt.coerceIn(-1.0, 1.0)))
    }

    private data class RawDayHours(
        val fajr: Double,
        val sunrise: Double,
        val dhuhr: Double,
        val asr: Double,
        val maghrib: Double,
        val isha: Double
    )

    private fun computeDayHours(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        timezoneOffsetHours: Double,
        method: CalculationMethod,
        asrMethod: AsrMethod,
        highLatitudeRule: HighLatitudeRule
    ): RawDayHours {
        val jdBase = julianDay(date) - longitude / (15.0 * 24.0)

        // Initial estimates in fraction of day
        var fajr = 5.0 / 24.0
        var sunrise = 6.0 / 24.0
        var dhuhr = 12.0 / 24.0
        var asr = 15.0 / 24.0
        var maghrib = 18.0 / 24.0
        var isha = 19.5 / 24.0

        // Two refinement iterations converge to < 1 second astronomical precision
        repeat(2) {
            val dhuhrHours = midDay(jdBase + dhuhr)
            val sunriseHours = sunAngleTime(jdBase + sunrise, SUNRISE_SUNSET_ALTITUDE, latitude, isRising = true)
            val maghribHours = sunAngleTime(jdBase + maghrib, SUNRISE_SUNSET_ALTITUDE, latitude, isRising = false)
            val asrHours = asrTime(jdBase + asr, asrMethod.shadowFactor, latitude)
            val fajrHours = sunAngleTime(jdBase + fajr, -method.fajrAngle, latitude, isRising = true)
            val ishaHours = if (method.ishaAngle != null) {
                sunAngleTime(jdBase + isha, -method.ishaAngle, latitude, isRising = false)
            } else {
                maghribHours + (method.ishaMinutesAfterMaghrib ?: 90) / 60.0
            }

            dhuhr = dhuhrHours / 24.0
            sunrise = sunriseHours / 24.0
            maghrib = maghribHours / 24.0
            asr = asrHours / 24.0
            fajr = (if (fajrHours.isNaN()) 4.5 else fajrHours) / 24.0
            isha = (if (ishaHours.isNaN()) 20.0 else ishaHours) / 24.0
        }

        val tzShift = timezoneOffsetHours - longitude / 15.0

        val dhuhrRaw = midDay(jdBase + dhuhr) + tzShift + method.dhuhrOffsetMinutes / 60.0
        val dhuhrLocal = if (dhuhrRaw.isFinite()) dhuhrRaw else 12.0
        val sunriseRaw = sunAngleTime(jdBase + sunrise, SUNRISE_SUNSET_ALTITUDE, latitude, isRising = true) + tzShift
        val sunriseLocal = if (sunriseRaw.isFinite()) sunriseRaw else 6.0
        val maghribRaw = sunAngleTime(jdBase + maghrib, SUNRISE_SUNSET_ALTITUDE, latitude, isRising = false) + tzShift
        val maghribLocal = if (maghribRaw.isFinite()) maghribRaw else 18.0
        val asrRaw = asrTime(jdBase + asr, asrMethod.shadowFactor, latitude) + tzShift
        val asrLocal = if (asrRaw.isFinite()) asrRaw else 15.0

        val fajrRaw = sunAngleTime(jdBase + fajr, -method.fajrAngle, latitude, isRising = true)
        val ishaRaw = if (method.ishaAngle != null) {
            sunAngleTime(jdBase + isha, -method.ishaAngle, latitude, isRising = false)
        } else {
            Double.NaN
        }

        val nightHours = positiveHourDiff(maghribLocal, sunriseLocal)

        val fajrLocal = if (fajrRaw.isNaN()) {
            sunriseLocal - nightPortion(method.fajrAngle, highLatitudeRule) * nightHours
        } else {
            val candidate = fajrRaw + tzShift
            val maxBeforeSunrise = nightPortion(method.fajrAngle, highLatitudeRule) * nightHours
            if (highLatitudeRule != HighLatitudeRule.MIDDLE_OF_NIGHT &&
                abs(latitude) > 48.0 &&
                positiveHourDiff(candidate, sunriseLocal) > maxBeforeSunrise
            ) {
                sunriseLocal - maxBeforeSunrise
            } else {
                candidate
            }
        }

        val ishaLocal = if (method.ishaMinutesAfterMaghrib != null) {
            maghribLocal + method.ishaMinutesAfterMaghrib / 60.0
        } else if (ishaRaw.isNaN()) {
            maghribLocal + nightPortion(method.ishaAngle ?: 17.0, highLatitudeRule) * nightHours
        } else {
            val candidate = ishaRaw + tzShift
            val maxAfterMaghrib = nightPortion(method.ishaAngle ?: 17.0, highLatitudeRule) * nightHours
            if (highLatitudeRule != HighLatitudeRule.MIDDLE_OF_NIGHT &&
                abs(latitude) > 48.0 &&
                positiveHourDiff(maghribLocal, candidate) > maxAfterMaghrib
            ) {
                maghribLocal + maxAfterMaghrib
            } else {
                candidate
            }
        }

        return RawDayHours(
            fajr = fajrLocal,
            sunrise = sunriseLocal,
            dhuhr = dhuhrLocal,
            asr = asrLocal,
            maghrib = maghribLocal,
            isha = ishaLocal
        )
    }

    private fun midDay(jd: Double): Double {
        val eot = solarCoordinates(jd).equationOfTimeHours
        return fixHour(12.0 - eot)
    }

    private fun sunAngleTime(
        jd: Double,
        altitudeDegrees: Double,
        latitude: Double,
        isRising: Boolean
    ): Double {
        val solar = solarCoordinates(jd)
        val noon = fixHour(12.0 - solar.equationOfTimeHours)
        val latRad = Math.toRadians(latitude)
        val altRad = Math.toRadians(altitudeDegrees)

        val cosHourAngle = (sin(altRad) - sin(latRad) * sin(solar.declinationRad)) /
            (cos(latRad) * cos(solar.declinationRad))

        if (cosHourAngle < -1.0 || cosHourAngle > 1.0) return Double.NaN
        val hourAngleHours = Math.toDegrees(acos(cosHourAngle)) / 15.0
        return noon + if (isRising) -hourAngleHours else hourAngleHours
    }

    private fun asrTime(jd: Double, shadowFactor: Int, latitude: Double): Double {
        val solar = solarCoordinates(jd)
        val latRad = Math.toRadians(latitude)
        val angleRad = atan(1.0 / (shadowFactor + tan(abs(latRad - solar.declinationRad))))
        val altitudeDeg = Math.toDegrees(angleRad)
        return sunAngleTime(jd, altitudeDeg, latitude, isRising = false)
    }

    private fun solarCoordinates(jd: Double): SolarCoordinates {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val gRad = Math.toRadians(g)
        val l = fixAngle(q + 1.915 * sin(gRad) + 0.020 * sin(2.0 * gRad))
        val lRad = Math.toRadians(l)
        val eRad = Math.toRadians(23.439 - 0.00000036 * d)

        val raHours = Math.toDegrees(atan2(cos(eRad) * sin(lRad), cos(lRad))) / 15.0
        val eot = q / 15.0 - fixHour(raHours)
        val decl = asin(sin(eRad) * sin(lRad))

        return SolarCoordinates(declinationRad = decl, equationOfTimeHours = eot)
    }

    private fun julianDay(date: LocalDate): Double {
        var year = date.year
        var month = date.monthValue
        val day = date.dayOfMonth
        if (month <= 2) {
            year -= 1
            month += 12
        }
        val a = floor(year / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (year + 4716)) + floor(30.6001 * (month + 1)) + day + b - 1524.5
    }

    private fun nightPortion(angle: Double, rule: HighLatitudeRule): Double = when (rule) {
        HighLatitudeRule.ANGLE_BASED -> angle / 60.0
        HighLatitudeRule.SEVENTH_OF_NIGHT -> 1.0 / 7.0
        HighLatitudeRule.MIDDLE_OF_NIGHT -> 0.5
    }

    private fun hoursToZonedDateTime(date: LocalDate, hours: Double, zone: java.time.ZoneId): ZonedDateTime {
        val totalSeconds = if (hours.isFinite()) (hours * 3600.0).roundToLong() else 0L
        return date.atStartOfDay(zone).plusSeconds(totalSeconds)
    }

    private fun toMinuteOfDay(time: ZonedDateTime): Float =
        time.hour * 60f + time.minute + time.second / 60f

    private fun computeLunarPhaseFraction(date: LocalDate): Float {
        // Known new moon reference: Jan 6, 2000 18:14 UTC (JD 2451550.26)
        val synodicMonth = 29.53058867
        val jd = julianDay(date)
        val age = ((jd - 2451550.26) % synodicMonth + synodicMonth) % synodicMonth
        val cycle = (age / synodicMonth) * 2.0 * PI
        return ((1.0 - cos(cycle)) / 2.0).toFloat().coerceIn(0f, 1f)
    }

    private fun fixAngle(angle: Double): Double = ((angle % 360.0) + 360.0) % 360.0

    private fun fixHour(hour: Double): Double = ((hour % 24.0) + 24.0) % 24.0

    private fun positiveHourDiff(earlier: Double, later: Double): Double =
        fixHour(later - earlier)

    private fun smoothstep(edge0: Double, edge1: Double, x: Double): Double {
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0.0, 1.0)
        return t * t * (3.0 - 2.0 * t)
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
