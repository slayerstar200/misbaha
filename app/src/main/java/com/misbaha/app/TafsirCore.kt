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

/** خريطة أرقام مرجعية للتفاسير، مولّدة وقت البناء؛ لا تتضمن نصاً قرآنياً من رواية أخرى. */
internal fun loadTafsirAyahMap(ctx: android.content.Context, sura: Int): List<IntRange> {
    val all = org.json.JSONArray(ctx.assets.open("quran/warsh_tafsir_map.json").bufferedReader().use { it.readText() })
    val rows = all.getJSONArray(sura - 1)
    return (0 until rows.length()).map { i ->
        val range = rows.getJSONArray(i)
        range.getInt(0)..range.getInt(1)
    }
}
