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

    /** بيانات المصحف المستخدمة في التطبيق هي رواية ورش وحدها، مع تسلسل آيات كل سورة. */
    @Test fun warshMushafDataIsCompleteAndOrdered() {
        val a = JSONArray(File("src/main/assets/quran/warsh.json").readText().removePrefix("\uFEFF"))
        assertEquals(6214, a.length())
        val rows = (0 until a.length()).map { a.getJSONObject(it) }
        assertEquals((1..114).toSet(), rows.map { it.getInt("sura_no") }.toSet())
        for (sura in 1..114) {
            val ayat = rows.filter { it.getInt("sura_no") == sura }.map { it.getInt("aya_no") }
            assertTrue("سورة $sura: ترتيب الآيات", ayat.zipWithNext().all { (x, y) -> y == x + 1 })
            assertEquals("سورة $sura: تبدأ بالآية الأولى", 1, ayat.first())
        }
    }
}

class ArabicSearchTest {
    @Test fun ignoresDiacriticsAndHamza() {
        assertEquals("ان الله", normalizeArabic("إِنَّ اللَّهَ"))
        assertEquals("رحمه", normalizeArabic("رَحْمَة"))
    }
}
