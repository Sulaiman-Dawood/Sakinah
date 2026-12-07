package com.sakinah.app

import com.sakinah.app.data.network.SkyConditionService
import com.sakinah.app.domain.model.CalculationMethod
import com.sakinah.app.domain.model.SkyCondition
import com.sakinah.app.domain.prayer.DefaultCities
import com.sakinah.app.domain.prayer.PrayerTimeCalculator
import com.sakinah.app.ui.sky.SkyPaletteResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

class SkyPaletteTest {

    @Test
    fun wmoCodes_mapStrictlyToVisualSkyConditions() {
        assertEquals(SkyCondition.CLEAR, SkyConditionService.mapWmoCodeToSkyCondition(0))
        assertEquals(SkyCondition.PARTLY_CLOUDY, SkyConditionService.mapWmoCodeToSkyCondition(3))
        assertEquals(SkyCondition.RAIN, SkyConditionService.mapWmoCodeToSkyCondition(61))
        assertEquals(SkyCondition.RAIN, SkyConditionService.mapWmoCodeToSkyCondition(95))
    }

    @Test
    fun skyPalette_changesClearlyBetweenDayNightAndRain() {
        val date = LocalDate.of(2026, 5, 10)
        val schedule = PrayerTimeCalculator.calculateSchedule(
            date = date,
            location = DefaultCities.mecca,
            method = CalculationMethod.UMM_AL_QURA
        )

        val dayClear = SkyPaletteResolver.resolve(
            PrayerTimeCalculator.calculateSkyMoment(
                ZonedDateTime.of(date, LocalTime.of(12, 30), DefaultCities.mecca.zone),
                schedule,
                SkyCondition.CLEAR
            )
        )
        val nightClear = SkyPaletteResolver.resolve(
            PrayerTimeCalculator.calculateSkyMoment(
                ZonedDateTime.of(date, LocalTime.of(1, 30), DefaultCities.mecca.zone),
                schedule,
                SkyCondition.CLEAR
            )
        )
        val dayRain = SkyPaletteResolver.resolve(
            PrayerTimeCalculator.calculateSkyMoment(
                ZonedDateTime.of(date, LocalTime.of(12, 30), DefaultCities.mecca.zone),
                schedule,
                SkyCondition.RAIN
            )
        )

        // Day sky must be noticeably brighter than night sky
        assertTrue(dayClear.upperSky.blue > nightClear.upperSky.blue + 0.35f)
        // Rainy day palette must visually shift away from clear azure day
        assertNotEquals(dayClear.zenith, dayRain.zenith)
        assertTrue(dayRain.lowerSky.blue < dayClear.lowerSky.blue)
    }
}
