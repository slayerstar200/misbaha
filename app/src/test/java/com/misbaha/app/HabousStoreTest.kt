package com.misbaha.app

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.time.LocalDate
import java.time.YearMonth

/** على ملف دجنبر 2026 الحقيقي من habous.gov.ma. */
class HabousStoreTest {
    private val month = YearMonth.of(2026, 12)
    private val bytes = javaClass.getResourceAsStream("/horaires-2026-12.js")!!.readBytes()
    private val js = bytes.toString(Charsets.UTF_8)
    private val dir: File = Files.createTempDirectory("habous").toFile()
    private val day = LocalDate.of(2026, 12, 31)

    @After
    fun clean() {
        HabousStore.clear()
        dir.deleteRecursively()
    }

    private fun hm(id: String, date: LocalDate) =
        PrayerCalc.compute(date, PrayerCities.byId(id)!!).times.map { Fmt.clock(it.hour, it.minute, true) }

    @Test
    fun parsesAndValidatesRealFile() {
        val data = HabousStore.parse(js, month)
        HabousStore.validate(data)
        assertEquals(190, data.times.size)
        assertTrue(data.times.values.all { it.size == 31 })
    }

    @Test
    fun everyMappedCityExistsInAppAndCodesAreUnique() {
        assertTrue(HabousStore.CITIES.keys.all { PrayerCities.byId(it) != null })
        assertEquals(HabousStore.CITIES.size, HabousStore.CITIES.values.map { it.first }.toSet().size)
    }

    @Test
    fun savedMonthIsUsedAndSurvivesRestart() {
        assertTrue(HabousStore.update(dir, month, 1_000_000L) { bytes })
        HabousStore.clear()
        HabousStore.load(dir, day)
        assertEquals(listOf("05:39", "07:09", "12:16", "14:49", "17:14", "18:32"), hm("oujda", day))
        assertEquals(listOf("05:58", "07:29", "12:35", "15:10", "17:32", "18:53"), hm("rabat", day))
        assertTrue(PrayerCalc.compute(day, PrayerCities.byId("rabat")!!).official)
    }

    @Test
    fun badDownloadKeepsLastGoodData() {
        HabousStore.update(dir, month, 1_000_000L) { bytes }
        val before = hm("rabat", day)
        val bad = listOf(
            "<html>maintenance</html>",
            js.take(js.length / 2),
            js.replace("\"GMT\"", "\"GMT+1\""),
            js.replace("\"Asr\",\"Maghrib\"", "\"Maghrib\",\"Asr\""),
            js.replace("\"mois\":12", "\"mois\":11"),
            js.replaceFirst("\"05:41\"", "\"25:00\""),
            js.replaceFirst("\"05:41\"", "\"04:41\""),
            js.replaceFirst("الرباط", "مدينة أخرى")
        )
        for (text in bad) {
            assertThrows(HabousException::class.java) {
                HabousStore.update(dir, month, 2_000_000L) { text.toByteArray() }
            }
            assertEquals(before, hm("rabat", day))
        }
        assertThrows(IOException::class.java) {
            HabousStore.update(dir, month, 2_000_000L) { throw IOException("offline") }
        }
        HabousStore.clear()
        HabousStore.load(dir, day)
        assertEquals(before, hm("rabat", day))
        assertEquals(1_000_000L, HabousStore.updatedAt(month))
    }

    @Test
    fun noDataMeansNoOfficialTimes() {
        assertNull(HabousStore.times("rabat", day))
        assertFalse(PrayerCalc.compute(day, PrayerCities.byId("rabat")!!).official)
    }

    @Test
    fun unlistedCityNeverBorrowsNeighbourTimes() {
        HabousStore.update(dir, month, 1_000_000L) { bytes }
        assertNull(HabousStore.times("sale", day))
    }

    @Test
    fun nextMonthIsRequestedNearMonthEndWithThrottle() {
        val now = System.currentTimeMillis()
        val jan = YearMonth.of(2027, 1)
        assertEquals(listOf(month), HabousStore.due(dir, LocalDate.of(2026, 12, 10), now, false))
        assertEquals(listOf(month, jan), HabousStore.due(dir, day, now, false))
        HabousStore.update(dir, month, now) { bytes }
        assertEquals(listOf(jan), HabousStore.due(dir, day, now, false))
        assertThrows(HabousException::class.java) {
            HabousStore.update(dir, jan, now) { throw HabousException("404", notPublished = true) }
        }
        assertTrue(HabousStore.due(dir, day, now + 1000, false).isEmpty())
        assertEquals(listOf(jan), HabousStore.due(dir, day, now + 7 * 3600 * 1000L, false))
    }

    @Test
    fun ramadanUsesFajrAndMaghrib() {
        HabousStore.update(dir, month, 1_000_000L) { bytes }
        val prayer = PrayerCalc.compute(day, PrayerCities.byId("rabat")!!)
        val r = RamadanTimes(prayer)
        assertEquals(prayer.times[0], r.imsak)
        assertEquals(prayer.times[4], r.iftar)
    }
}
