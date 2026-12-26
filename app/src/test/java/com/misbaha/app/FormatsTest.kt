package com.misbaha.app

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class FormatsTest {

    @Test
    fun names() {
        assertEquals("يناير", Fmt.gregMonth(1))
        assertEquals("ديسمبر", Fmt.gregMonth(12))
        assertEquals("الإثنين", Fmt.weekday(1))
        assertEquals("الأحد", Fmt.weekday(7))
    }

    @Test
    fun clockSupports12And24Hours() {
        assertEquals("17:05", Fmt.clock(17, 5, true))
        assertEquals("05:30", Fmt.clock(5, 30, true))
        assertEquals("5:05", Fmt.clock(17, 5, false))
        assertEquals("12:00", Fmt.clock(0, 0, false))
        assertEquals("12:15", Fmt.clock(12, 15, false))
        assertEquals("5:05 م", Fmt.time(17, 5, false))
        assertEquals("ص", Fmt.meridiem(11))
    }

    @Test
    fun signedDaysLabels() {
        assertEquals("+1 يوم", Fmt.signedDays(1))
        assertEquals("\u22122 يومان", Fmt.signedDays(-2))
    }

    @Test
    fun hijriAdjustmentShiftsTheDate() {
        val d = LocalDate.of(2026, 3, 1)
        assertEquals(Fmt.hijriDate(d.plusDays(1), 0), Fmt.hijriDate(d, 1))
        assert(Fmt.hijriDate(d, 0).endsWith("هـ"))
    }
}
