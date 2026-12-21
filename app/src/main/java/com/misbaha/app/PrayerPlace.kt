package com.misbaha.app

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** تسمية موقع الجهاز (من GPS) بأقرب مدينة معروفة. منطق خالص يُختبر على JVM. */
object PrayerPlace {
    /** حتى هذه المسافة نعدّ الموقع داخل المدينة نفسها. */
    const val NEAR_KM = 30.0

    /** أبعد من هذا لا ننسب الموقع إلى مدينة من القائمة (قد يكون المستخدم خارج المغرب). */
    const val FAR_KM = 150.0

    class Label(val ar: String, val fr: String)

    /** إحداثيات صالحة: أعداد منتهية ضمن النطاقات الجغرافية (خط العرض ±90، خط الطول ±180). */
    fun isValid(lat: Double, lng: Double): Boolean =
        lat.isFinite() && lng.isFinite() && lat in -90.0..90.0 && lng in -180.0..180.0

    /** المسافة على سطح الكرة الأرضية بالكيلومتر (haversine). */
    fun distanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2) * sin(dLng / 2)
        return 2 * 6371.0 * asin(sqrt(a))
    }

    fun label(lat: Double, lng: Double): Label {
        val near = PrayerCities.nearest(lat, lng)
        val km = distanceKm(lat, lng, near.lat, near.lng)
        return when {
            km <= NEAR_KM -> Label("${near.ar}، المغرب", "${near.fr}, Maroc")
            km <= FAR_KM -> Label("قرب ${near.ar}، المغرب", "Près de ${near.fr}, Maroc")
            else -> Label("موقعي الحالي", "Ma position")
        }
    }
}
