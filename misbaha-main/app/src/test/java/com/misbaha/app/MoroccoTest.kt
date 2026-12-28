package com.misbaha.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class MoroccoTest {
    private val date = LocalDate.of(2026, 12, 24)
    private val oujda = PrayerCities.byId("oujda")!!

    private fun hm(d: PrayerDay) = d.times.map { Fmt.clock(it.hour, it.minute, true) }

    @Test
    fun oujdaUsesOfficialTimes() {
        val d = PrayerCalc.compute(date, oujda)
        assertTrue(d.official)
        assertEquals(listOf("05:36", "07:06", "12:12", "14:45", "17:09", "18:28"), hm(d))
        assertEquals(ZoneOffset.UTC, d.times[0].offset)
    }

    @Test
    fun gpsInsideOujdaUsesOfficialTimes() {
        val gps = oujda.copy(id = "custom", lat = 34.68, lng = -1.92)
        assertTrue(PrayerCalc.compute(date, gps).official)
    }

    /** الحساب الاحتياطي لا يبتعد عن جدول رجب 1448 بأكثر من دقيقة. */
    @Test
    fun calculationStaysWithinOneMinuteOfOfficialMonth() {
        for (n in 0L until 30L) {
            val d = LocalDate.of(2026, 12, 11).plusDays(n)
            val ref = PrayerCalc.compute(d, oujda)
            val calc = PrayerCalc.compute(d, oujda, useOfficial = false)
            assertTrue(ref.official)
            assertTrue(!calc.official)
            for (i in 0 until 6) {
                val diff = java.time.Duration.between(ref.times[i], calc.times[i]).seconds
                assertTrue("$d index $i", kotlin.math.abs(diff) <= 60)
            }
        }
    }

    @Test
    fun calculationTakesOverAfterTheTable() {
        assertTrue(!PrayerCalc.compute(LocalDate.of(2027, 1, 10), oujda).official)
    }

    @Test
    fun manualAdjustKeepsOfficialFlag() {
        val d = PrayerCalc.compute(date, oujda)
        val out = PrayerAdjust(true, true, 0, listOf(1, 0, 0, 0, 0, 0)).apply(d)
        assertTrue(out.official)
    }

    @Test
    fun hijriFollowsMoroccanAnnouncements() {
        assertEquals("14 رجب 1448 هـ", Fmt.hijriDate(date, 0))
        assertEquals("1 رجب 1448 هـ", Fmt.hijriDate(LocalDate.of(2026, 12, 11), 0))
        assertEquals("30 جمادى الآخرة 1448 هـ", Fmt.hijriDate(LocalDate.of(2026, 12, 10), 0))
        assertEquals("1 محرّم 1448 هـ", Fmt.hijriDate(LocalDate.of(2026, 6, 17), 0))
    }

    @Test
    fun hijriAfterLastAnnouncementIsMarkedEstimated() {
        assertTrue(MoroccoHijri.from(LocalDate.of(2027, 1, 8)).official)
        assertTrue(!MoroccoHijri.from(LocalDate.of(2027, 1, 9)).official)
    }
}
