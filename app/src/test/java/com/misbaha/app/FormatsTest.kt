package com.misbaha.app

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class FormatsTest {

    @Test
    fun monthNamesFollowLanguage() {
        assertEquals("يناير", Fmt.gregMonth(1, AppLang.AR))
        assertEquals("ديسمبر", Fmt.gregMonth(12, AppLang.AR))
        assertEquals("janvier", Fmt.gregMonth(1, AppLang.FR))
        assertEquals("août", Fmt.gregMonth(8, AppLang.FR))
        assertEquals("Février", Fmt.title(Fmt.gregMonth(2, AppLang.FR), AppLang.FR))
        assertEquals("فبراير", Fmt.title(Fmt.gregMonth(2, AppLang.AR), AppLang.AR))
    }

    @Test
    fun weekdaysAreMondayBasedFromJavaTime() {
        // java.time : الاثنين = 1 … الأحد = 7
        assertEquals("الاثنين", Fmt.weekday(1, AppLang.AR))
        assertEquals("الأحد", Fmt.weekday(7, AppLang.AR))
        assertEquals("dimanche", Fmt.weekday(7, AppLang.FR))
        assertEquals("Dim", Fmt.weekdayShort(0, AppLang.FR))
        assertEquals("جمعة", Fmt.weekdayShort(5, AppLang.AR))
    }

    @Test
    fun clockSupports12And24Hours() {
        assertEquals("17:05", Fmt.clock(17, 5, true))
        assertEquals("05:30", Fmt.clock(5, 30, true))
        assertEquals("5:05", Fmt.clock(17, 5, false))
        assertEquals("12:00", Fmt.clock(0, 0, false))
        assertEquals("12:15", Fmt.clock(12, 15, false))
        assertEquals("5:05 م", Fmt.time(17, 5, false, AppLang.AR))
        assertEquals("5:05 PM", Fmt.time(17, 5, false, AppLang.FR))
        assertEquals("05:05", Fmt.time(5, 5, true, AppLang.FR))
        assertEquals("AM", Fmt.meridiem(0, AppLang.FR))
        assertEquals("ص", Fmt.meridiem(11, AppLang.AR))
    }

    @Test
    fun digitsStyle() {
        assertEquals("١٢٣", Fmt.digits("123", true))
        assertEquals("123", Fmt.digits("123", false))
        assertEquals("١٧:٠٥", Fmt.digits(Fmt.clock(17, 5, true), true))
    }

    @Test
    fun signedDaysLabels() {
        assertEquals("+1 jour", Fmt.signedDays(1, AppLang.FR, false))
        assertEquals("\u22122 jours", Fmt.signedDays(-2, AppLang.FR, false))
        assertEquals("+١ يوم", Fmt.signedDays(1, AppLang.AR, true))
        assertEquals("\u2212٢ يومان", Fmt.signedDays(-2, AppLang.AR, true))
    }

    @Test
    fun hijriAdjustmentShiftsTheDate() {
        val d = LocalDate.of(2026, 3, 1)
        val base = Fmt.hijriDate(d, 0, AppLang.FR, false)
        val plus = Fmt.hijriDate(d, 1, AppLang.FR, false)
        val tomorrow = Fmt.hijriDate(d.plusDays(1), 0, AppLang.FR, false)
        assertEquals(tomorrow, plus)
        assert(base != plus)
        assert(Fmt.hijriDate(d, 0, AppLang.AR, true).endsWith("هـ"))
        assert(Fmt.hijriDate(d, 0, AppLang.FR, false).endsWith("H"))
    }

    @Test
    fun languageCodeRoundTrip() {
        assertEquals(AppLang.FR, AppLang.fromCode("fr"))
        assertEquals(AppLang.AR, AppLang.fromCode("ar"))
        assertEquals(AppLang.AR, AppLang.fromCode(null))
        assertEquals(AppLang.AR, AppLang.fromCode("xx"))
    }
}
