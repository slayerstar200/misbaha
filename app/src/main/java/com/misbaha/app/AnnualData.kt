package com.misbaha.app

import java.time.LocalDate
import java.time.LocalTime
import java.util.concurrent.ConcurrentHashMap

/**
 * جداول سنوية مدمجة (بتوقيت غرينتش) تعمل بلا إنترنت حين لا يتوفر جدول الوزارة.
 * ليست بيانات رسمية. ملف لكل مدينة: resources/annual/<id>.csv
 * بالصيغة MM-dd,الفجر,الشروق,الظهر,العصر,المغرب,العشاء
 */
object AnnualData {
    private val cache = ConcurrentHashMap<String, Map<String, List<LocalTime>>>()

    fun times(cityId: String, date: LocalDate): List<LocalTime>? {
        if (date.isBefore(MoroccoTime.GMT_SINCE)) return null
        val key = "%02d-%02d".format(java.util.Locale.US, date.monthValue, date.dayOfMonth)
        return cache.getOrPut(cityId) { load(cityId) }[key]
    }

    private fun load(cityId: String): Map<String, List<LocalTime>> {
        val stream = AnnualData::class.java.getResourceAsStream("/annual/$cityId.csv") ?: return emptyMap()
        return stream.bufferedReader().useLines { lines ->
            lines.mapNotNull { line ->
                val p = line.split(',')
                if (p.size != 7) null else p[0] to p.drop(1).map { LocalTime.parse(it) }
            }.toMap()
        }
    }
}
