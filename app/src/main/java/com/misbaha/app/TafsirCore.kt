package com.misbaha.app

import java.security.MessageDigest

/** التفاسير وكتب علوم القرآن. النصوص من spa5k/tafsir_api (الإصدار v1.4.0) دون أي تعديل. */
enum class Tafsir(val id: String, val title: String, val author: String, val science: Boolean = false) {
    KATHIR("ibn-kathir", "تفسير ابن كثير", "الحافظ ابن كثير (ت 774هـ)"),
    TABARI("al-tabari", "تفسير الطبري", "الإمام ابن جرير الطبري (ت 310هـ)"),
    BAGHAWI("al-baghawi", "تفسير البغوي", "الإمام البغوي (ت 516هـ)"),
    ASBAB("asbab", "أسباب النزول", "الإمام الواحدي (ت 468هـ)", true),
    GHARIB("gharib", "غريب القرآن", "ابن قتيبة (ت 276هـ)", true),
    IRAB("irab", "إعراب القرآن", "أبو جعفر النحاس (ت 338هـ)", true);

    /** اسم المجلد في المصدر. */
    val slug: String get() = when (this) {
        ASBAB -> "ar-asbab-al-nuzul-al-wahidi"
        GHARIB -> "ar-gharib-al-quran-ibn-qutayba"
        IRAB -> "ar-irab-al-quran-al-nahhas"
        else -> "ar-tafsir-$id"
    }
    val source: String get() = if (science) "المصدر: Quranpedia.net (نسخة 2026-12-25) عبر spa5k/tafsir_api"
        else "المصدر: QUL (Tarteel) عبر spa5k/tafsir_api v1.4.0"
}

/** للبحث: دون تشكيل، مع توحيد الهمزات والتاء المربوطة والألف المقصورة. */
fun normalizeArabic(text: String): String = buildString {
    for (ch in text) when (ch) {
        'أ', 'إ', 'آ', 'ٱ' -> append('ا')
        'ى' -> append('ي')
        'ة' -> append('ه')
        'ؤ' -> append('و')
        'ئ' -> append('ي')
        ' ', '\u00A0' -> append(' ')
        in 'ء'..'ي' -> if (ch != 'ـ') append(ch)
        else -> Unit
    }
}

/** بصمة Git للملف: SHA-1 لـ "blob <الحجم>\0" ثم المحتوى. نقارنها بالقائمة المضمَّنة في التطبيق. */
fun gitBlobSha1(data: ByteArray): String {
    val md = MessageDigest.getInstance("SHA-1")
    md.update("blob ${data.size}\u0000".toByteArray())
    return md.digest(data).joinToString("") { "%02x".format(it) }
}

fun looksLikeMp3(head: ByteArray): Boolean = head.size >= 3 &&
    ((head[0] == 'I'.code.toByte() && head[1] == 'D'.code.toByte() && head[2] == '3'.code.toByte()) ||
        (head[0] == 0xFF.toByte() && (head[1].toInt() and 0xE0) == 0xE0))

/** الحروف الصامتة وحدها: لا تشكيل ولا همزات ولا حروف علّة، لأن رسم ورش وحفص يختلف فيها. */
private fun skeleton(text: String): String = buildString {
    for (ch in text) when (ch) {
        'ڢ' -> append('ف')
        'ڧ', 'ڤ', 'ٯ' -> append('ق')
        'ں' -> append('ن')
        'ة' -> append('ه')
        in 'ب'..'غ', in 'ف'..'ه' -> if (ch != 'ـ') append(ch)
        else -> Unit
    }
}

/**
 * لكل آية ورش: أرقام آيات حفص (من 0) التي تقابلها في السورة نفسها، لأن التفاسير مرقّمة بالعدّ الكوفي.
 * نقارن موضع كل آية داخل نص السورة. البسملة آية في فاتحة حفص دون ورش فتُستثنى من القياس.
 */
fun warshToHafs(warsh: List<String>, hafs: List<String>, sura: Int): List<IntRange> {
    fun spans(ayat: List<String>, skipFirst: Boolean): List<Pair<Double, Double>> {
        val lengths = ayat.mapIndexed { i, t -> if (skipFirst && i == 0) 0 else skeleton(t).length }
        val total = lengths.sum().coerceAtLeast(1).toDouble()
        var at = 0
        return lengths.map { n -> val from = at / total; at += n; from to at / total }
    }
    val h = spans(hafs, sura == 1)
    return spans(warsh, false).map { (a, b) ->
        val overlap = h.map { (c, d) -> (minOf(b, d) - maxOf(a, c)).coerceAtLeast(0.0) }
        val hits = h.indices.filter { i ->
            val shorter = minOf(b - a, h[i].second - h[i].first)
            shorter > 0 && overlap[i] / shorter > 0.4
        }
        val best = overlap.indices.maxByOrNull { overlap[it] } ?: 0
        if (hits.isEmpty()) best..best else hits.first()..hits.last()
    }
}
