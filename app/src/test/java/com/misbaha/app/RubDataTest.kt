package com.misbaha.app

import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class RubDataTest {
    private fun warshSuras(): List<Sura> {
        val a = JSONArray(File("src/main/assets/quran/warsh.json").readText().removePrefix("\uFEFF"))
        return (0 until a.length()).map { a.getJSONObject(it) }
            .groupBy { it.getInt("sura_no") }
            .map { (no, rows) ->
                val sorted = rows.sortedBy { it.getInt("aya_no") }
                Sura(no, sorted.first().getString("sura_name_ar"), sorted.map { it.getString("aya_text") },
                    sorted.map { it.optInt("page") }, sorted.map { it.optInt("jozz") },
                    sorted.map { it.optString("aya_text_emlaey") })
            }.sortedBy { it.no }
    }

    @Test fun correctedWarshDivisionsCoverTheWholeMushaf() {
        validateWarshDivisionData()
        val all = warshSuras()
        assertEquals(114, all.size)
        assertEquals(6214, all.sumOf { it.ayat.size })
        assertEquals(240, warshRubStarts.size)
        assertEquals(30, warshJuzStarts.size)
        assertTrue(warshJuzStarts.indices.all { warshJuzStarts[it] == warshRubStarts[it * 8] })
        assertEquals(1 to 0, warshPosition(all, 1))
        assertEquals(2 to 140, warshPosition(all, warshJuzStarts[1])) // الجزء الثاني يبدأ من البقرة 141
        assertEquals(18 to 73, warshPosition(all, warshJuzStarts[15])) // الجزء السادس عشر يبدأ من الكهف 74
        assertEquals(all.last().no to (all.last().ayat.size - 1), warshPosition(all, 6214))
        for (id in warshRubStarts + warshJuzStarts) {
            val (sura, ayah) = warshPosition(all, id)
            assertTrue("موضع ورش $id", sura in 1..114 && ayah in all[sura - 1].ayat.indices)
        }
    }
}
