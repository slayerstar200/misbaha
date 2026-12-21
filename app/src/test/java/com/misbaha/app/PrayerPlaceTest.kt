package com.misbaha.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PrayerPlaceTest {

    private val lri = "\u2066"
    private val pdi = "\u2069"

    @Test
    fun coordsKeepLatitudeFirstAndTheNegativeSign() {
        assertEquals(lri + "34.68, -1.92" + pdi, Fmt.coords(34.6842, -1.9217))
        assertEquals(lri + "-33.87, 151.21" + pdi, Fmt.coords(-33.8688, 151.2093))
    }

    @Test
    fun coordsAreIndependentOfDigitStyleAndNeverNegativeZero() {
        assertEquals(lri + "0.00, 0.00" + pdi, Fmt.coords(-0.001, -0.004))
        assertEquals(lri + "0.50, -0.01" + pdi, Fmt.coords(0.5, -0.006))
    }

    @Test
    fun oujdaIsNamedClearly() {
        val l = PrayerPlace.label(34.68, -1.92)
        assertEquals("وجدة، المغرب", l.ar)
        assertEquals("Oujda, Maroc", l.fr)
    }

    @Test
    fun farFromAnyCityIsNotLabelledWithACity() {
        val paris = PrayerPlace.label(48.85, 2.35)
        assertEquals("موقعي الحالي", paris.ar)
        assertEquals("Ma position", paris.fr)
    }

    @Test
    fun validity() {
        assertTrue(PrayerPlace.isValid(34.68, -1.92))
        assertFalse(PrayerPlace.isValid(134.68, -1.92))
        assertFalse(PrayerPlace.isValid(34.0, -181.0))
        assertFalse(PrayerPlace.isValid(Double.NaN, 0.0))
    }

    @Test
    fun oujdaCoordinatesGiveSaneMoroccanPrayerTimes() {
        val oujda = PrayerCities.byId("oujda")!!
        assertEquals(true, oujda.lat in 34.6..34.8)
        assertEquals(true, oujda.lng in -2.0..-1.8)
        val day = PrayerCalc.compute(LocalDate.of(2026, 6, 21), oujda)
        val dhuhr = day.times[2]
        // وجدة غرب خط غرينتش: الظهر قبل الواحدة بقليل بتوقيت المغرب (+01)
        assertEquals(true, dhuhr.hour in 12..13)
        // تبديل خط العرض بخط الطول يعطي نتيجة مختلفة، فالترتيب مؤثر فعلاً
        val swapped = PrayerCalc.compute(LocalDate.of(2026, 6, 21), oujda.copy(lat = oujda.lng, lng = oujda.lat))
        assertEquals(true, swapped.times[0] != day.times[0])
    }
}
