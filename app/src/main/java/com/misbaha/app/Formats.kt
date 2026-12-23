package com.misbaha.app

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/**
 * Formats d'affichage purs (sans Android) : mois, jours, heure, chiffres.
 * Noms écrits en dur pour être identiques sur tous les téléphones et testables sur JVM.
 */
object Fmt {
    private val GREG_AR = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )
    private val HIJRI_AR = listOf(
        "محرّم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوّال", "ذو القعدة", "ذو الحجة"
    )

    // ordre : الأحد = 0 … السبت = 6
    private val DAYS_AR = listOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")

    /** month = 1..12 */
    fun gregMonth(month: Int): String = GREG_AR[(month - 1).coerceIn(0, 11)]

    /** month = 1..12 */
    fun hijriMonth(month: Int): String = HIJRI_AR[(month - 1).coerceIn(0, 11)]

    /** dayOfWeek = java.time.DayOfWeek.value (الاثنين = 1 … الأحد = 7) */
    fun weekday(dayOfWeek: Int): String = DAYS_AR[dayOfWeek % 7]

    /** 24 h : "17:05" — 12 h : "5:05" (le suffixe ص/م ou AM/PM est donné par [meridiem]). */
    fun clock(hour: Int, minute: Int, use24h: Boolean): String {
        val h = if (use24h) hour else (hour % 12).let { if (it == 0) 12 else it }
        val hh = if (use24h) h.toString().padStart(2, '0') else h.toString()
        return hh + ":" + minute.toString().padStart(2, '0')
    }

    fun meridiem(hour: Int): String = if (hour < 12) "ص" else "م"

    /** وقت كامل في سطر واحد: "17:05" أو "5:05 م". */
    fun time(hour: Int, minute: Int, use24h: Boolean): String =
        if (use24h) clock(hour, minute, true) else clock(hour, minute, false) + " " + meridiem(hour)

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

    /** "+1 يوم" / "−2 يومان" (علامة الطرح U+2212). */
    fun signedDays(adj: Int): String {
        val n = kotlin.math.abs(adj)
        val sign = if (adj < 0) "\u2212" else "+"
        return sign + n + " " + if (n == 2) "يومان" else "يوم"
    }

    /** التاريخ الهجري بعد التصحيح: "12 رجب 1448 هـ". */
    fun hijriDate(date: LocalDate, adj: Int): String {
        val h = HijrahDate.from(date.plusDays(adj.toLong()))
        val m = hijriMonth(h.get(ChronoField.MONTH_OF_YEAR))
        return "${h.get(ChronoField.DAY_OF_MONTH)} $m ${h.get(ChronoField.YEAR)} هـ"
    }
}
