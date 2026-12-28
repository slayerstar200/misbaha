package com.misbaha.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalTime
import java.time.YearMonth

class HespressParserTest {
    private fun page(days: Int) = "<h3>مواقيت الصلاة اليوم الأحد 22 نوفمبر 2026</h3><table>" +
        (1..days).joinToString("") { d ->
            "<tr>" + listOf("$d", "05:14:00", "06:42:00", "11:59:00", "14:40:00", "17:06:00", "18:22:00")
                .joinToString("") { "<td> $it </td>" } + "</tr>"
        } + "</table>"

    @Test fun readsFullMonth() {
        val m = HespressData.parse(page(30))!!
        assertEquals(YearMonth.of(2026, 11), m.month)
        assertEquals(LocalTime.of(18, 22), m.days[29][5])
    }

    @Test fun rejectsIncompleteOrChangedPage() {
        assertNull(HespressData.parse(page(12)))
        assertNull(HespressData.parse("<html>maintenance</html>"))
    }
}
