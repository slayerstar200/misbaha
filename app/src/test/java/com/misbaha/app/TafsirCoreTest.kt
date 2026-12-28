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

    /** على نصَّي المصحفين اللذين ينزّلهما البناء: كل آية ورش لها مقابل، ولا تضيع آية من حفص. */
    @Test fun warshMapsOntoHafs() {
        fun load(name: String): Map<Int, List<String>> {
            val a = JSONArray(File("src/main/assets/quran/$name.json").readText().removePrefix("\uFEFF"))
            return (0 until a.length()).map { a.getJSONObject(it) }.groupBy { it.getInt("sura_no") }
                .mapValues { (_, l) -> l.sortedBy { it.getInt("aya_no") }.map { it.getString("aya_text") } }
        }
        val warsh = load("warsh")
        val hafs = load("hafs")
        for (s in 1..114) {
            val map = warshToHafs(warsh.getValue(s), hafs.getValue(s), s)
            val covered = map.flatMap { it.toList() }.toSet()
            val expected = (if (s == 1) 1 else 0) until hafs.getValue(s).size
            assertTrue("سورة $s: آيات حفص غير مغطاة ${expected - covered}", covered.containsAll(expected.toList()))
            assertTrue("سورة $s: ترتيب", map.zipWithNext().all { (a, b) -> a.first <= b.first })
        }
        val fatiha = warshToHafs(warsh.getValue(1), hafs.getValue(1), 1)
        assertEquals(1..1, fatiha.first())              // الحمد لله = آية حفص الثانية
        assertEquals(6..6, fatiha.last())              // آية ورش السابعة نصف آية حفص الأخيرة
        val baqara = warshToHafs(warsh.getValue(2), hafs.getValue(2), 2)
        assertEquals(0..1, baqara.first())              // ورش يجمع «الم» مع ما بعدها
    }
}

class ArabicSearchTest {
    @Test fun ignoresDiacriticsAndHamza() {
        assertEquals("ان الله", normalizeArabic("إِنَّ اللَّهَ"))
        assertEquals("رحمه", normalizeArabic("رَحْمَة"))
    }
}
