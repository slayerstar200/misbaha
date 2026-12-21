package com.misbaha.app

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/** لغة الواجهة. */
enum class AppLang(val code: String) {
    AR("ar"),
    FR("fr");

    companion object {
        fun fromCode(code: String?): AppLang = values().firstOrNull { it.code == code } ?: AR
    }
}

/**
 * Formats d'affichage purs (sans Android) : mois, jours, heure, chiffres.
 * Noms écrits en dur pour être identiques sur tous les téléphones et testables sur JVM.
 */
object Fmt {
    private val GREG_AR = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )
    private val GREG_FR = listOf(
        "janvier", "février", "mars", "avril", "mai", "juin",
        "juillet", "août", "septembre", "octobre", "novembre", "décembre"
    )
    private val HIJRI_AR = listOf(
        "محرّم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوّال", "ذو القعدة", "ذو الحجة"
    )
    private val HIJRI_FR = listOf(
        "Mouharram", "Safar", "Rabi' al-awwal", "Rabi' ath-thani", "Joumada al-oula",
        "Joumada ath-thania", "Rajab", "Chaabane", "Ramadan", "Chawwal",
        "Dhou al-qi'da", "Dhou al-hijja"
    )

    // ordre : الأحد = 0 … السبت = 6
    private val DAYS_AR = listOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
    private val DAYS_FR = listOf("dimanche", "lundi", "mardi", "mercredi", "jeudi", "vendredi", "samedi")

    /** month = 1..12 */
    fun gregMonth(month: Int, lang: AppLang): String =
        (if (lang == AppLang.AR) GREG_AR else GREG_FR)[(month - 1).coerceIn(0, 11)]

    /** month = 1..12 */
    fun hijriMonth(month: Int, lang: AppLang): String =
        (if (lang == AppLang.AR) HIJRI_AR else HIJRI_FR)[(month - 1).coerceIn(0, 11)]

    /** dayOfWeek = java.time.DayOfWeek.value (الاثنين = 1 … الأحد = 7) */
    fun weekday(dayOfWeek: Int, lang: AppLang): String =
        (if (lang == AppLang.AR) DAYS_AR else DAYS_FR)[dayOfWeek % 7]

    fun cap(s: String): String = s.replaceFirstChar { it.uppercase() }

    /** Les noms français sont en minuscules dans une phrase ; majuscule initiale pour les titres. */
    fun title(s: String, lang: AppLang): String = if (lang == AppLang.AR) s else cap(s)

    /** 24 h : "17:05" — 12 h : "5:05" (le suffixe ص/م ou AM/PM est donné par [meridiem]). */
    fun clock(hour: Int, minute: Int, use24h: Boolean): String {
        val h = if (use24h) hour else (hour % 12).let { if (it == 0) 12 else it }
        val hh = if (use24h) h.toString().padStart(2, '0') else h.toString()
        return hh + ":" + minute.toString().padStart(2, '0')
    }

    fun meridiem(hour: Int, lang: AppLang): String =
        if (hour < 12) (if (lang == AppLang.AR) "ص" else "AM") else (if (lang == AppLang.AR) "م" else "PM")

    /** Heure complète sur une ligne : "17:05" ou "5:05 PM". */
    fun time(hour: Int, minute: Int, use24h: Boolean, lang: AppLang): String =
        if (use24h) clock(hour, minute, true) else clock(hour, minute, false) + " " + meridiem(hour, lang)

    /** عدد عشري بمنزلتين دائماً بأرقام غربية وإشارة ASCII، وبدون "-0.00". */
    private fun coord(v: Double): String {
        val r = Math.round(v * 100.0) / 100.0
        return java.lang.String.format(java.util.Locale.US, "%.2f", if (r == 0.0) 0.0 else r)
    }

    /**
     * الإحداثيات "خط العرض, خط الطول" مثل "34.68, -1.92". تنسيق مستقل عن لغة الواجهة ونمط الأرقام،
     * والترتيب ثابت (lat ثم lng). تُحاط بعزل LTR (U+2066 … U+2069) كي لا تنقلب الإشارة السالبة
     * ولا يتبدّل ترتيب الرقمين حين تُدمج في نص RTL.
     */
    fun coords(lat: Double, lng: Double): String = "\u2066" + coord(lat) + ", " + coord(lng) + "\u2069"

    fun digits(s: String, arabic: Boolean): String = if (arabic) Digits.toArabic(s) else s

    /** "+1 يوم" / "−2 jours" (le signe moins est U+2212). */
    fun signedDays(adj: Int, lang: AppLang, arabicDigits: Boolean): String {
        val n = kotlin.math.abs(adj)
        val sign = if (adj < 0) "\u2212" else "+"
        val unit = if (lang == AppLang.AR) {
            if (n == 2) "يومان" else "يوم"
        } else {
            if (n > 1) "jours" else "jour"
        }
        return sign + digits(n.toString(), arabicDigits) + " " + unit
    }

    /** Date hégirienne corrigée de [adj] jours : "12 رجب 1448 هـ" / "12 Rajab 1448 H". */
    fun hijriDate(date: LocalDate, adj: Int, lang: AppLang, arabicDigits: Boolean): String {
        val h = HijrahDate.from(date.plusDays(adj.toLong()))
        val d = digits(h.get(ChronoField.DAY_OF_MONTH).toString(), arabicDigits)
        val y = digits(h.get(ChronoField.YEAR).toString(), arabicDigits)
        val m = hijriMonth(h.get(ChronoField.MONTH_OF_YEAR), lang)
        return "$d $m $y " + if (lang == AppLang.AR) "هـ" else "H"
    }
}
