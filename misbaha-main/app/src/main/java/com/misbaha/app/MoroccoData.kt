package com.misbaha.app

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit

/** البيانات والقواعد الرسمية المغربية (محلية بالكامل، بلا إنترنت). */

/**
 * الساعة القانونية: عاد المغرب إلى غرينتش (GMT) يوم 20 شتنبر 2026 (المرسوم 2.26.530).
 * نفرضها هنا لأن قاعدة المناطق الزمنية في الهواتف غير المحدّثة ما زالت تعطي GMT+1.
 */
object MoroccoTime {
    val GMT_SINCE: LocalDate = LocalDate.of(2026, 9, 20)

    fun isMoroccan(zoneId: String): Boolean =
        zoneId == "Africa/Casablanca" || zoneId == "Africa/El_Aaiun"

    fun zone(zoneId: String, date: LocalDate): ZoneId =
        if (isMoroccan(zoneId) && !date.isBefore(GMT_SINCE)) ZoneOffset.UTC else ZoneId.of(zoneId)

    /** تاريخ اليوم بالتوقيت القانوني للمدينة. */
    fun today(zoneId: String): LocalDate =
        LocalDate.now(zone(zoneId, LocalDate.now(ZoneOffset.UTC)))
}

/**
 * مواقيت منقولة حرفياً عن وزارة الأوقاف (habous.gov.ma). لها الأولوية على الحساب الفلكي.
 * لإضافة أيام: سطر لكل (مدينة، يوم) بالصيغة:
 * city_id,yyyy-MM-dd,الفجر,الشروق,الظهر,العصر,المغرب,العشاء
 */
object HabousData {
    private const val CSV = """
oujda,2026-12-11,05:29,06:59,12:06,14:39,17:04,18:22
oujda,2026-12-12,05:30,06:59,12:06,14:40,17:04,18:22
oujda,2026-12-13,05:30,07:00,12:07,14:40,17:04,18:23
oujda,2026-12-14,05:31,07:01,12:07,14:40,17:05,18:23
oujda,2026-12-15,05:32,07:01,12:08,14:41,17:05,18:23
oujda,2026-12-16,05:32,07:02,12:08,14:41,17:05,18:24
oujda,2026-12-17,05:33,07:03,12:09,14:41,17:06,18:24
oujda,2026-12-18,05:33,07:03,12:09,14:42,17:06,18:25
oujda,2026-12-19,05:34,07:04,12:10,14:42,17:06,18:25
oujda,2026-12-20,05:34,07:04,12:10,14:43,17:07,18:26
oujda,2026-12-21,05:35,07:05,12:11,14:43,17:07,18:26
oujda,2026-12-22,05:35,07:05,12:11,14:44,17:08,18:27
oujda,2026-12-23,05:36,07:06,12:12,14:44,17:08,18:27
oujda,2026-12-24,05:36,07:06,12:12,14:45,17:09,18:28
oujda,2026-12-25,05:37,07:07,12:13,14:45,17:10,18:28
oujda,2026-12-26,05:37,07:07,12:13,14:46,17:10,18:29
oujda,2026-12-27,05:38,07:07,12:14,14:46,17:11,18:29
oujda,2026-12-28,05:38,07:08,12:14,14:47,17:11,18:30
oujda,2026-12-29,05:38,07:08,12:15,14:48,17:12,18:31
oujda,2026-12-30,05:39,07:08,12:15,14:48,17:13,18:31
oujda,2026-12-31,05:39,07:09,12:16,14:49,17:14,18:32
oujda,2027-01-01,05:39,07:09,12:16,14:50,17:14,18:33
oujda,2027-01-02,05:40,07:09,12:17,14:50,17:15,18:33
oujda,2027-01-03,05:40,07:09,12:17,14:51,17:16,18:34
oujda,2027-01-04,05:40,07:09,12:18,14:52,17:17,18:35
oujda,2027-01-05,05:40,07:09,12:18,14:53,17:17,18:36
oujda,2027-01-06,05:40,07:09,12:18,14:54,17:18,18:36
oujda,2027-01-07,05:40,07:10,12:19,14:54,17:19,18:37
oujda,2027-01-08,05:40,07:10,12:19,14:55,17:20,18:38
oujda,2027-01-09,05:41,07:09,12:20,14:56,17:21,18:39
"""

    private val rows: Map<Pair<String, LocalDate>, List<LocalTime>> =
        CSV.lines().filter { it.isNotBlank() }.associate { line ->
            val p = line.trim().split(",")
            require(p.size == 8) { "سطر غير صالح: $line" }
            (p[0] to LocalDate.parse(p[1])) to p.drop(2).map { LocalTime.parse(it) }
        }

    fun times(cityId: String, date: LocalDate): List<LocalTime>? = rows[cityId to date]
}

/** تاريخ هجري. official = false حين يكون تقديرياً (خارج الأشهر المعلنة). */
data class HijriDay(val day: Int, val month: Int, val year: Int, val official: Boolean)

/**
 * التقويم الهجري المغربي: فاتح كل شهر كما أعلنته وزارة الأوقاف بعد مراقبة الهلال.
 * عند إعلان شهر جديد يُضاف سطر واحد إلى [starts].
 */
object MoroccoHijri {
    private class Start(val date: LocalDate, val year: Int, val month: Int)

    private val starts = listOf(
        Start(LocalDate.of(2026, 6, 17), 1448, 1),
        Start(LocalDate.of(2026, 7, 16), 1448, 2),
        Start(LocalDate.of(2026, 8, 14), 1448, 3),
        Start(LocalDate.of(2026, 9, 13), 1448, 4),
        Start(LocalDate.of(2026, 10, 13), 1448, 5),
        Start(LocalDate.of(2026, 11, 11), 1448, 6),
        Start(LocalDate.of(2026, 12, 11), 1448, 7)
    )

    fun from(date: LocalDate): HijriDay {
        val i = starts.indexOfLast { !date.isBefore(it.date) }
        if (i >= 0) {
            val s = starts[i]
            val day = ChronoUnit.DAYS.between(s.date, date).toInt() + 1
            // الشهر الأخير المعلن: 29 يوماً مؤكدة، وما بعدها ينتظر رؤية الهلال
            if (i < starts.lastIndex || day <= 29) return HijriDay(day, s.month, s.year, true)
        }
        // تقدير احتياطي: أم القرى متأخرة بيوم (الرؤية المغربية تلي حساب أم القرى غالباً)
        val h = HijrahDate.from(date.minusDays(1))
        return HijriDay(
            h.get(ChronoField.DAY_OF_MONTH),
            h.get(ChronoField.MONTH_OF_YEAR),
            h.get(ChronoField.YEAR),
            false
        )
    }
}
