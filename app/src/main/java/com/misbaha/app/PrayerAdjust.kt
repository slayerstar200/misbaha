package com.misbaha.app

import android.content.Context

/** تصحيح يدوي بالدقائق لكل صلاة. يُطبَّق فوق الحساب الفلكي دون تغييره. */
data class PrayerAdjust(
    val enabled: Boolean = false,
    val allDays: Boolean = false,
    /** اليوم (epochDay) الذي حُفظ فيه التصحيح، يُستعمل حين allDays = false */
    val day: Long = 0L,
    val minutes: List<Int> = List(6) { 0 }
) {
    fun apply(original: PrayerDay): PrayerDay {
        if (!enabled || (!allDays && original.date.toEpochDay() != day)) return original
        val zone = original.times[0].zone
        val first = original.date.atStartOfDay(zone)
        val last = original.date.atTime(23, 59).atZone(zone)
        val out = original.times.mapIndexed { i, t ->
            val shifted = t.plusMinutes(minutes[i].toLong())
            when {
                minutes[i] == 0 -> t
                shifted.isBefore(first) -> first
                shifted.isAfter(last) -> last
                else -> shifted
            }
        }.toMutableList()
        // الترتيب محفوظ دائماً: لا تسبق صلاة التي قبلها
        for (i in 1 until out.size) {
            if (!out[i].isAfter(out[i - 1])) out[i] = out[i - 1].plusMinutes(1)
        }
        return PrayerDay(original.date, out)
    }

    companion object {
        const val MAX = 180

        /** "+00:05" أو "-01:10" */
        fun label(m: Int): String {
            val a = kotlin.math.abs(m)
            val sign = if (m < 0) "-" else "+"
            return sign + (a / 60).toString().padStart(2, '0') + ":" + (a % 60).toString().padStart(2, '0')
        }
    }
}

/** ملف SharedPreferences مستقل: لا يمسّ تخزين التطبيق الحالي. */
class PrayerAdjustStore(context: Context) {
    private val sp = context.applicationContext
        .getSharedPreferences("prayer_adjust_prefs", Context.MODE_PRIVATE)

    fun load() = PrayerAdjust(
        enabled = sp.getBoolean("enabled", false),
        allDays = sp.getBoolean("all_days", false),
        day = sp.getLong("day", 0L),
        minutes = List(6) { sp.getInt("m$it", 0).coerceIn(-PrayerAdjust.MAX, PrayerAdjust.MAX) }
    )

    fun save(a: PrayerAdjust) {
        val e = sp.edit()
            .putBoolean("enabled", a.enabled)
            .putBoolean("all_days", a.allDays)
            .putLong("day", a.day)
        a.minutes.forEachIndexed { i, m -> e.putInt("m$i", m) }
        e.apply()
    }
}
