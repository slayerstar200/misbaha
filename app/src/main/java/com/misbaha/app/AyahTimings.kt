package com.misbaha.app

import org.json.JSONArray

/**
 * توقيت آيات تسجيل واحد محدد (العيون الكوشي، ورش، mp3quran r1)، بالملّي ثانية من بداية ملف السورة.
 * لا يُستعمل مع أي تسجيل آخر. منطق صرف دون أندرويد، ليُختبر وحده.
 */
class AyahTimings private constructor(private val suras: List<List<Ayah>>) {
    /** لكل كلمة تُنطق: زمنها ورقمها (الإعادة تظهر برقم متكرر). */
    private class Ayah(val ms: IntArray, val word: IntArray) {
        val words = word.maxOrNull() ?: 1
    }

    /** فهرس الآية (من 0) عند الموضع، أو -1 قبل أول آية (الاستعاذة والبسملة). أثناء الوقف تبقى آخر آية. */
    fun indexAt(sura: Int, positionMs: Int): Int {
        val ayat = suras.getOrNull(sura - 1) ?: return -1
        var low = 0
        var high = ayat.size - 1
        var found = -1
        while (low <= high) {
            val mid = (low + high) / 2
            if (ayat[mid].ms[0] <= positionMs) { found = mid; low = mid + 1 } else high = mid - 1
        }
        return found
    }

    /** نسبة ما بلغه القارئ من كلمات الآية، لتمرير الآيات الأطول من الشاشة. */
    fun progressAt(sura: Int, aya: Int, positionMs: Int): Float {
        val a = suras.getOrNull(sura - 1)?.getOrNull(aya) ?: return 0f
        if (a.ms.size == 1) {   // توقيت على مستوى الآية فقط: نقدّر داخلها لأجل التمرير وحده
            val next = suras[sura - 1].getOrNull(aya + 1)?.ms?.get(0) ?: return 0f
            return ((positionMs - a.ms[0]).toFloat() / (next - a.ms[0])).coerceIn(0f, 1f)
        }
        val i = a.ms.indexOfLast { it <= positionMs }
        return if (i < 0) 0f else (a.word[i] - 1).toFloat() / a.words
    }

    /** حماية: يجب أن يطابق التوقيت عدد آيات المصحف ومدة التسجيل (0 = مدة مجهولة). */
    fun matches(sura: Int, ayahCount: Int, durationMs: Int): Boolean {
        val ayat = suras.getOrNull(sura - 1) ?: return false
        return ayat.size == ayahCount && (durationMs <= 0 || ayat.last().ms[0] < durationMs)
    }

    companion object {
        /** الصيغة: [سورة][آية] = [زمن, زمن…] أو [[رقم الكلمة, زمن]…] عند الإعادة. */
        fun parse(json: String): AyahTimings {
            val root = JSONArray(json.removePrefix("\uFEFF"))
            require(root.length() == 114) { "عدد السور ${root.length()}" }
            return AyahTimings((0 until 114).map { s ->
                val sura = root.getJSONArray(s)
                var previous = -1
                (0 until sura.length()).map { a ->
                    val words = sura.getJSONArray(a)
                    val pairs = words.get(0) is JSONArray
                    val ms = IntArray(words.length()) {
                        if (pairs) words.getJSONArray(it).getInt(1) else words.getInt(it)
                    }
                    val word = IntArray(words.length()) { if (pairs) words.getJSONArray(it).getInt(0) else it + 1 }
                    require(ms[0] > previous && (1 until ms.size).all { ms[it] >= ms[it - 1] }) {
                        "توقيت غير مرتب: سورة ${s + 1} آية ${a + 1}"
                    }
                    previous = ms.last()
                    Ayah(ms, word)
                }   // سورة فارغة = لا توقيت لها، فيرفضها matches
            })
        }
    }
}
