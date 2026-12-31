package com.misbaha.app

import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/** تقرير فقط: دقة الحساب المحلي الحالي مقارنة بملف وزارة الأوقاف لشهر دجنبر 2026. */
class CalcAccuracyTest {
    @Test
    fun report() {
        val js = javaClass.getResourceAsStream("/horaires-2026-12.js")!!.readBytes().toString(Charsets.UTF_8)
        val month = YearMonth.of(2026, 12)
        val data = HabousStore.parse(js, month)
        val names = listOf("fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha")
        val diffs = names.map { mutableListOf<Long>() }
        for ((id, ref) in HabousStore.CITIES) {
            val city = PrayerCities.byId(id) ?: continue
            data.times.getValue(ref.first).forEachIndexed { i, row ->
                val date: LocalDate = month.atDay(i + 1)
                val calc = PrayerCalc.compute(date, city, useOfficial = false).times
                row.indices.forEach {
                    diffs[it].add(ChronoUnit.MINUTES.between(row[it], calc[it].toLocalTime()))
                }
            }
        }
        val report = names.indices.joinToString("\n", "الحساب الحالي في التطبيق\n") { k ->
            val v = diffs[k]
            val exact = 100.0 * v.count { it == 0L } / v.size
            val near = 100.0 * v.count { abs(it) <= 1L } / v.size
            "%-8s مطابق %6.2f%%  | فرق دقيقة على الأكثر %6.2f%%  | أكبر فرق %d د"
                .format(java.util.Locale.US, names[k], exact, near, v.maxOf { abs(it) })
        }
        File("build").mkdirs()
        File("build/calc-accuracy.txt").writeText(report + "\n")
    }
}
