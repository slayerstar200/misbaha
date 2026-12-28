package com.misbaha.app

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class PrayerClockTest {

    private val zone = ZoneId.of("Africa/Casablanca")
    private fun at(h: Int, m: Int, s: Int = 0, nano: Int = 0): ZonedDateTime =
        ZonedDateTime.of(2026, 3, 10, h, m, s, nano, zone)

    private val times = listOf(at(5, 40), at(7, 5), at(13, 30), at(16, 50), at(19, 25), at(20, 50))
    private val tomorrowFajr = times[0].plusDays(1)

    @Test
    fun picksFirstPrayerAfterNow() {
        val n = PrayerClock.next(at(13, 29, 59, 500_000_000), times, tomorrowFajr)
        assertEquals(2, n.index)
        assertEquals(1L, n.remainingSeconds)
        assertEquals(false, n.isTomorrow)
    }

    @Test
    fun advancesExactlyWhenThePrayerTimeIsReached() {
        // à 13:30:00 pile : le Dhuhr est atteint, on passe à l'Asr
        val n = PrayerClock.next(at(13, 30, 0, 100_000_000), times, tomorrowFajr)
        assertEquals(3, n.index)
        assertEquals((3 * 60 + 20) * 60L, n.remainingSeconds)
    }

    @Test
    fun afterIshaCountsDownToTomorrowFajr() {
        val n = PrayerClock.next(at(22, 0), times, tomorrowFajr)
        assertEquals(0, n.index)
        assertEquals(true, n.isTomorrow)
        assertEquals((7 * 60 + 40) * 60L, n.remainingSeconds)
    }

    @Test
    fun beforeFajrTargetsTodayFajr() {
        val n = PrayerClock.next(at(1, 0), times, tomorrowFajr)
        assertEquals(0, n.index)
        assertEquals(false, n.isTomorrow)
    }

    @Test
    fun countdownDecreasesOneSecondPerTick() {
        val a = PrayerClock.next(at(10, 0, 0, 20_000_000), times, tomorrowFajr).remainingSeconds
        val b = PrayerClock.next(at(10, 0, 1, 20_000_000), times, tomorrowFajr).remainingSeconds
        assertEquals(1L, a - b)
    }

    @Test
    fun hmsFormat() {
        assertEquals("00:00:00", PrayerClock.hms(0))
        assertEquals("01:02:03", PrayerClock.hms(3723))
        assertEquals("00:00:00", PrayerClock.hms(-5))
    }

    @Test
    fun realCalculationGivesSixOrderedTimes() {
        val city = PrayerCities.all.first()
        val day = PrayerCalc.compute(LocalDate.of(2026, 3, 10), city)
        assertEquals(6, day.times.size)
        for (i in 1 until 6) assert(day.times[i].isAfter(day.times[i - 1]))
    }
}
