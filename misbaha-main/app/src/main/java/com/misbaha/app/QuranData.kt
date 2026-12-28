package com.misbaha.app

import android.content.Context
import org.json.JSONArray

internal class Sura(
    val no: Int, val name: String, val ayat: List<String>,
    val pages: List<Int>, val juz: List<Int>, val plain: List<String>
)

/** السور المدنية في المصحف. */
internal val medinan = setOf(2, 3, 4, 5, 8, 9, 13, 22, 24, 33, 47, 48, 49, 55, 57, 58, 59, 60, 61, 62, 63, 64, 65, 66, 76, 98, 99, 110)

internal fun kind(sura: Int) = if (sura in medinan) "مدنية" else "مكية"

/** النص من ملف مجمع الملك فهد كما هو، دون أي تعديل. */
internal fun loadQuran(ctx: Context, file: String): List<Sura> {
    val raw = ctx.assets.open("quran/$file.json").bufferedReader().use { it.readText() }
    val a = JSONArray(raw.removePrefix("\uFEFF"))
    return (0 until a.length()).map { a.getJSONObject(it) }
        .groupBy { it.getInt("sura_no") }
        .map { (no, list) ->
            val ayat = list.sortedBy { it.getInt("aya_no") }
            Sura(no, list[0].getString("sura_name_ar").trim(), ayat.map { it.getString("aya_text") },
                // صفحة ورش قد تكون "85-86": نأخذ البداية
                ayat.map { it.optString("page").substringBefore('-').toIntOrNull() ?: 0 },
                ayat.map { it.optInt("jozz") },
                ayat.map { it.optString("aya_text_emlaey") })
        }
        .sortedBy { it.no }
}

/** أول آية تحقق الشرط في المصحف: (السورة، فهرس الآية من 0). */
internal fun firstAyah(all: List<Sura>, match: (Sura, Int) -> Boolean): Pair<Int, Int>? {
    for (s in all) for (i in s.ayat.indices) if (match(s, i)) return s.no to i
    return null
}

internal class Hit(val sura: Int, val ayah: Int, val text: String)

/** البحث مباشرةً في نص مصحف ورش المعروض، دون تحويل أرقام آيات من رواية أخرى. */
internal fun searchQuran(all: List<Sura>, query: String): List<Hit> {
    val q = normalizeArabic(query).trim()
    if (q.length < 2) return emptyList()
    val hits = ArrayList<Hit>()
    for (sura in all) {
        for (i in sura.plain.indices) {
            if (normalizeArabic(sura.plain[i]).contains(q)) {
                hits.add(Hit(sura.no, i, sura.plain[i]))
                if (hits.size >= 100) return hits
            }
        }
    }
    return hits
}

/** نطاق أرقام الآيات في مصادر التفسير لكل آية من مصحف ورش؛ لا يحتوي نص رواية أخرى. */
internal fun loadTafsirAlignment(ctx: Context): List<List<IntRange>> {
    val raw = ctx.assets.open("quran/tafsir_alignment.json").bufferedReader().use { it.readText() }
    val suras = JSONArray(raw.removePrefix("\uFEFF"))
    return (0 until suras.length()).map { si ->
        val ayat = suras.getJSONArray(si)
        (0 until ayat.length()).map { ai ->
            val range = ayat.getJSONArray(ai)
            range.getInt(0)..range.getInt(1)
        }
    }
}
