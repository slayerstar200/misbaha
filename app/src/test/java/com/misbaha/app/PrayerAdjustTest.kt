package com.misbaha.app

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class PrayerAdjustTest {
    private val date = LocalDate.of(2026, 3, 10)
    private val day = PrayerCalc.compute(date, PrayerCities.all.first())

    @Test
    fun shiftsOnlyTheChosenPrayer() {
        val out = PrayerAdjust(true, true, 0, listOf(5, 0, 0, 0, 0, 0)).apply(day)
        assertEquals(day.times[0].plusMinutes(5), out.times[0])
        assertEquals(day.times[2], out.times[2])
    }

    @Test
    fun ignoredWhenDisabledOrAnotherDay() {
        val m = List(6) { 10 }
        assertEquals(day, PrayerAdjust(false, true, 0, m).apply(day))
        assertEquals(day, PrayerAdjust(true, false, date.toEpochDay() - 1, m).apply(day))
    }

    @Test
    fun label() {
        assertEquals("+00:05", PrayerAdjust.label(5))
        assertEquals("-01:10", PrayerAdjust.label(-70))
    }
}
