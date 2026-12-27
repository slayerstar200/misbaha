package com.misbaha.app

import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class AyahTimingsTest {
    // السورة 1: ثلاث آيات، الثانية فيها إعادة ووقف طويل بعدها. بقية السور آية واحدة.
    private val sample = AyahTimings.parse(
        "[[[5000,6000],[[1,9000],[2,10000],[1,12000],[2,13000]],[30000]]" + ",[[0]]".repeat(113) + "]")

    @Test fun introIsNotAnAyah() = assertEquals(-1, sample.indexAt(1, 4999))

    @Test fun boundaries() {
        assertEquals(0, sample.indexAt(1, 5000))
        assertEquals(0, sample.indexAt(1, 8999))
        assertEquals(1, sample.indexAt(1, 9000))
        assertEquals(2, sample.indexAt(1, 999_999))
    }

    @Test fun repeatAndLongPauseKeepAyah() {
        assertEquals(1, sample.indexAt(1, 12000))
        assertEquals(1, sample.indexAt(1, 29999))
        assertEquals(0f, sample.progressAt(1, 1, 12000), 0.001f)
    }

    @Test fun seekingBackAndForth() =
        assertEquals(listOf(2, 0, 1), listOf(31000, 5500, 10000).map { sample.indexAt(1, it) })

    @Test fun rejectsMismatch() {
        assertTrue(sample.matches(1, 3, 40000))
        assertFalse(sample.matches(1, 4, 40000))
        assertFalse(sample.matches(1, 3, 20000))
        assertEquals(-1, sample.indexAt(115, 0))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnorderedData() {
        AyahTimings.parse("[[[5000],[4000]]" + ",[[0]]".repeat(113) + "]")
    }

    @Test fun ayahOnlyProgressAndMissingSura() {
        val t = AyahTimings.parse("[[[1000],[3000]]" + ",[]".repeat(113) + "]")
        assertEquals(0.5f, t.progressAt(1, 0, 2000), 0.001f)
        assertFalse(t.matches(2, 286, 0))
        assertEquals(-1, t.indexAt(2, 5000))
    }

    /** الملفات الحقيقية التي ينزّلها البناء: كل آية يُعثر عليها عند بدايتها. */
    @Test fun bundledDataMatchesMushaf() {
        val dir = File("src/main/assets/quran")
        for (reciter in Reciter.values().filter { it.tracked }) {
            val mushaf = if (reciter.riwaya == "ورش") "warsh" else "hafs"
            val raw = JSONArray(File(dir, "$mushaf.json").readText().removePrefix("\uFEFF"))
            val counts = (0 until raw.length()).groupingBy { raw.getJSONObject(it).getInt("sura_no") }.eachCount()
            val text = File(dir, "${reciter.timings}_timings.json").readText().removePrefix("\uFEFF")
            val timings = AyahTimings.parse(text)
            val root = JSONArray(text)
            var complete = 0
            for (s in 1..114) {
                val sura = root.getJSONArray(s - 1)
                if (sura.length() == 0) continue
                complete++
                assertTrue("$reciter سورة $s", timings.matches(s, counts.getValue(s), 0))
                for (a in 0 until sura.length()) {
                    val first = sura.getJSONArray(a).get(0)
                    val ms = if (first is JSONArray) first.getInt(1) else first as Int
                    assertEquals("$reciter سورة $s آية ${a + 1}", a, timings.indexAt(s, ms))
                }
            }
            assertTrue("$reciter", complete >= 112)
        }
    }
}
