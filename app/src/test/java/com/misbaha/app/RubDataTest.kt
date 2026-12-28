package com.misbaha.app

import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class RubDataTest {
    @Test
    fun warshRubStartsMatchMushaf() {
        val starts = rubWarsh
        val a = JSONArray(File("src/main/assets/quran/warsh.json").readText().removePrefix("\uFEFF"))
        val ayat = (0 until a.length()).map { a.getJSONObject(it) }
            .associate { it.getInt("sura_no") * 1000 + it.getInt("aya_no") to it.getString("aya_text") }
        assertEquals(240, starts.size)
        assertTrue((1 until starts.size).all { starts[it] > starts[it - 1] })
        // كل ربع إما أول سورة أو آية عليها علامة ۞ (U+06DE)
        for (code in starts) assertTrue("warsh $code", code % 1000 == 1 || ayat.getValue(code).contains('\u06DE'))
    }
}
