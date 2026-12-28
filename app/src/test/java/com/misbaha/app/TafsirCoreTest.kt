package com.misbaha.app

import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class TafsirCoreTest {
    @Test fun gitHashMatchesGit() =
        assertEquals("ce013625030ba8dba906f756967f9e9ca394464a", gitBlobSha1("hello\n".toByteArray()))

    @Test fun mp3Header() {
        assertTrue(looksLikeMp3("ID3".toByteArray()))
        assertFalse(looksLikeMp3("<ht".toByteArray()))
    }

    /** خريطة مرجعية صغيرة للتفسير: عدد مداخلها يطابق آيات ورش ولا تحتوي نص المصحف الآخر. */
    @Test fun warshTafsirMapMatchesWarshAyahCount() {
        val dir = File("src/main/assets/quran")
        val quran = JSONArray(File(dir, "warsh.json").readText().removePrefix("\uFEFF"))
        val map = JSONArray(File(dir, "warsh_tafsir_map.json").readText().removePrefix("\uFEFF"))
        assertEquals(114, map.length())
        val counts = (0 until quran.length()).map { quran.getJSONObject(it) }
            .groupBy { it.getInt("sura_no") }.mapValues { it.value.size }
        for (s in 1..114) {
            val refs = map.getJSONArray(s - 1)
            assertEquals("عدد آيات سورة $s", counts.getValue(s), refs.length())
            var previous = -1
            for (i in 0 until refs.length()) {
                val range = refs.getJSONArray(i)
                val from = range.getInt(0)
                val to = range.getInt(1)
                assertTrue("مرجع سورة $s آية ${i + 1}", from >= previous && to >= from)
                previous = from
            }
        }
        assertEquals(1, map.getJSONArray(0).getJSONArray(0).getInt(0)) // الفاتحة لا تتضمن البسملة في الترقيم المرجعي
        assertEquals(6, map.getJSONArray(0).getJSONArray(6).getInt(1))
        assertEquals(0, map.getJSONArray(1).getJSONArray(0).getInt(0)) // «الم» في بداية البقرة
    }
}

class ArabicSearchTest {
    @Test fun ignoresDiacriticsAndHamza() {
        assertEquals("ان الله", normalizeArabic("إِنَّ اللَّهَ"))
        assertEquals("رحمه", normalizeArabic("رَحْمَة"))
    }
}
