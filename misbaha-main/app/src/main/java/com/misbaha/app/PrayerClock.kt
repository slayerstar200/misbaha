package com.misbaha.app

import java.time.Duration
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/** الصلاة القادمة والوقت المتبقي (بالثواني الكاملة). */
data class NextPrayer(
    val index: Int,
    val time: ZonedDateTime,
    val remainingSeconds: Long,
    /** صحيح إن كانت الصلاة القادمة هي فجر الغد (بعد العشاء) */
    val isTomorrow: Boolean
)

/** منطق العدّاد التنازلي. خالص بلا Android فيُختبر على JVM. */
object PrayerClock {

    /**
     * أول وقت (من [today] بالترتيب) يأتي بعد [now] تماماً، وإلا فجر الغد.
     * الحساب بالثواني الكاملة: عند بلوغ الوقت بالضبط ينتقل العدّاد تلقائياً إلى الصلاة التالية.
     */
    fun next(now: ZonedDateTime, today: List<ZonedDateTime>, tomorrowFajr: ZonedDateTime): NextPrayer {
        val n = now.truncatedTo(ChronoUnit.SECONDS)
        val idx = today.indexOfFirst { it.truncatedTo(ChronoUnit.SECONDS).isAfter(n) }
        val index = if (idx >= 0) idx else 0
        val time = if (idx >= 0) today[idx] else tomorrowFajr
        val remaining = Duration.between(n, time.truncatedTo(ChronoUnit.SECONDS)).seconds.coerceAtLeast(0L)
        return NextPrayer(index, time, remaining, idx < 0)
    }

    /** "HH:MM:SS" (الساعات قد تتجاوز 99 نظرياً فتتوسّع). */
    fun hms(seconds: Long): String {
        val s = seconds.coerceAtLeast(0L)
        return String.format(java.util.Locale.US, "%02d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60)
    }
}
