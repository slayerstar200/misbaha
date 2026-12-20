package com.misbaha.app

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * حساب مواقيت الصلاة محلياً (بدون إنترنت وبدون أي مكتبة خارجية).
 * منطق خالص بلا اعتماد على Android، فيمكن اختباره على JVM.
 */

/** طريقة الحساب: زاوية الفجر وزاوية العشاء (أو دقائق بعد المغرب إن كانت ishaMinutes > 0). */
enum class PrayerMethod(val fajrAngle: Double, val ishaAngle: Double, val ishaMinutes: Int = 0) {
    MWL(18.0, 17.0),
    EGYPT(19.5, 17.5),
    UMM_AL_QURA(18.5, 0.0, 90),
    MOROCCO(19.0, 17.0),
    TUNISIA(18.0, 18.0),
    UOIF(12.0, 12.0)
}

data class PrayerCity(
    val id: String,
    val ar: String,
    val fr: String,
    val lat: Double,
    val lng: Double,
    val zoneId: String,
    val method: PrayerMethod
)

/** مواقيت يوم واحد (بتوقيت المدينة). الترتيب: الفجر، الشروق، الظهر، العصر، المغرب، العشاء. */
data class PrayerDay(val date: LocalDate, val times: List<ZonedDateTime>)

object PrayerCities {
    val all: List<PrayerCity> = listOf(
        PrayerCity("algiers", "الجزائر العاصمة", "Alger", 36.7538, 3.0588, "Africa/Algiers", PrayerMethod.MWL),
        PrayerCity("oran", "وهران", "Oran", 35.6971, -0.6308, "Africa/Algiers", PrayerMethod.MWL),
        PrayerCity("constantine", "قسنطينة", "Constantine", 36.3650, 6.6147, "Africa/Algiers", PrayerMethod.MWL),
        PrayerCity("annaba", "عنابة", "Annaba", 36.9000, 7.7667, "Africa/Algiers", PrayerMethod.MWL),
        PrayerCity("setif", "سطيف", "Sétif", 36.1900, 5.4100, "Africa/Algiers", PrayerMethod.MWL),
        PrayerCity("tlemcen", "تلمسان", "Tlemcen", 34.8828, -1.3167, "Africa/Algiers", PrayerMethod.MWL),
        PrayerCity("batna", "باتنة", "Batna", 35.5559, 6.1741, "Africa/Algiers", PrayerMethod.MWL),
        PrayerCity("bejaia", "بجاية", "Béjaïa", 36.7509, 5.0567, "Africa/Algiers", PrayerMethod.MWL),
        PrayerCity("ghardaia", "غرداية", "Ghardaïa", 32.4909, 3.6735, "Africa/Algiers", PrayerMethod.MWL),
        PrayerCity("ouargla", "ورقلة", "Ouargla", 31.9539, 5.3250, "Africa/Algiers", PrayerMethod.MWL),
        PrayerCity("rabat", "الرباط", "Rabat", 34.0209, -6.8416, "Africa/Casablanca", PrayerMethod.MOROCCO),
        PrayerCity("casablanca", "الدار البيضاء", "Casablanca", 33.5731, -7.5898, "Africa/Casablanca", PrayerMethod.MOROCCO),
        PrayerCity("marrakech", "مراكش", "Marrakech", 31.6295, -7.9811, "Africa/Casablanca", PrayerMethod.MOROCCO),
        PrayerCity("fes", "فاس", "Fès", 34.0181, -5.0078, "Africa/Casablanca", PrayerMethod.MOROCCO),
        PrayerCity("tangier", "طنجة", "Tanger", 35.7595, -5.8340, "Africa/Casablanca", PrayerMethod.MOROCCO),
        PrayerCity("tunis", "تونس", "Tunis", 36.8065, 10.1815, "Africa/Tunis", PrayerMethod.TUNISIA),
        PrayerCity("sfax", "صفاقس", "Sfax", 34.7406, 10.7603, "Africa/Tunis", PrayerMethod.TUNISIA),
        PrayerCity("tripoli", "طرابلس", "Tripoli", 32.8872, 13.1913, "Africa/Tripoli", PrayerMethod.EGYPT),
        PrayerCity("cairo", "القاهرة", "Le Caire", 30.0444, 31.2357, "Africa/Cairo", PrayerMethod.EGYPT),
        PrayerCity("alexandria", "الإسكندرية", "Alexandrie", 31.2001, 29.9187, "Africa/Cairo", PrayerMethod.EGYPT),
        PrayerCity("khartoum", "الخرطوم", "Khartoum", 15.5007, 32.5599, "Africa/Khartoum", PrayerMethod.EGYPT),
        PrayerCity("nouakchott", "نواكشوط", "Nouakchott", 18.0735, -15.9582, "Africa/Nouakchott", PrayerMethod.MWL),
        PrayerCity("dakar", "داكار", "Dakar", 14.7167, -17.4677, "Africa/Dakar", PrayerMethod.MWL),
        PrayerCity("mecca", "مكة المكرمة", "La Mecque", 21.4225, 39.8262, "Asia/Riyadh", PrayerMethod.UMM_AL_QURA),
        PrayerCity("medina", "المدينة المنورة", "Médine", 24.4686, 39.6142, "Asia/Riyadh", PrayerMethod.UMM_AL_QURA),
        PrayerCity("riyadh", "الرياض", "Riyad", 24.7136, 46.6753, "Asia/Riyadh", PrayerMethod.UMM_AL_QURA),
        PrayerCity("jeddah", "جدة", "Djeddah", 21.4858, 39.1925, "Asia/Riyadh", PrayerMethod.UMM_AL_QURA),
        PrayerCity("dubai", "دبي", "Dubaï", 25.2048, 55.2708, "Asia/Dubai", PrayerMethod.MWL),
        PrayerCity("doha", "الدوحة", "Doha", 25.2854, 51.5310, "Asia/Qatar", PrayerMethod.UMM_AL_QURA),
        PrayerCity("kuwait", "الكويت", "Koweït", 29.3759, 47.9774, "Asia/Kuwait", PrayerMethod.MWL),
        PrayerCity("amman", "عمّان", "Amman", 31.9454, 35.9284, "Asia/Amman", PrayerMethod.MWL),
        PrayerCity("jerusalem", "القدس", "Jérusalem", 31.7683, 35.2137, "Asia/Jerusalem", PrayerMethod.MWL),
        PrayerCity("damascus", "دمشق", "Damas", 33.5138, 36.2765, "Asia/Damascus", PrayerMethod.MWL),
        PrayerCity("beirut", "بيروت", "Beyrouth", 33.8938, 35.5018, "Asia/Beirut", PrayerMethod.MWL),
        PrayerCity("baghdad", "بغداد", "Bagdad", 33.3152, 44.3661, "Asia/Baghdad", PrayerMethod.MWL),
        PrayerCity("istanbul", "إسطنبول", "Istanbul", 41.0082, 28.9784, "Europe/Istanbul", PrayerMethod.MWL),
        PrayerCity("paris", "باريس", "Paris", 48.8566, 2.3522, "Europe/Paris", PrayerMethod.UOIF),
        PrayerCity("marseille", "مرسيليا", "Marseille", 43.2965, 5.3698, "Europe/Paris", PrayerMethod.UOIF),
        PrayerCity("lyon", "ليون", "Lyon", 45.7640, 4.8357, "Europe/Paris", PrayerMethod.UOIF),
        PrayerCity("brussels", "بروكسل", "Bruxelles", 50.8503, 4.3517, "Europe/Brussels", PrayerMethod.MWL)
    ).distinctBy { it.id }.distinctBy { it.ar }

    val default: PrayerCity = all.first { it.id == "mecca" }

    /** أقرب مدينة في القائمة إلى إحداثيات معيّنة (مسافة تقريبية كافية للاختيار). */
    fun nearest(lat: Double, lng: Double): PrayerCity = all.minByOrNull {
        val dLat = Math.toRadians(it.lat - lat)
        val dLng = Math.toRadians(it.lng - lng)
        val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
            Math.cos(Math.toRadians(lat)) * Math.cos(Math.toRadians(it.lat)) *
            Math.sin(dLng / 2) * Math.sin(dLng / 2)
        a
    } ?: default

    fun byId(id: String?): PrayerCity? = all.firstOrNull { it.id == id }

    /** اختيار أولي حسب المنطقة الزمنية للهاتف (دون أي إذن)، وإلا مكة المكرمة. */
    fun guessFromTimeZone(tzId: String): PrayerCity =
        all.firstOrNull { it.zoneId == tzId } ?: default
}

object PrayerCalc {

    private fun rad(d: Double) = Math.toRadians(d)
    private fun deg(r: Double) = Math.toDegrees(r)
    private fun fix(a: Double, m: Double): Double = a - m * floor(a / m)

    private fun julian(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    /** يُرجع (ميل الشمس بالدرجات، معادلة الزمن بالساعات). */
    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fix(357.529 + 0.98560028 * d, 360.0)
        val q = fix(280.459 + 0.98564736 * d, 360.0)
        val l = fix(q + 1.915 * sin(rad(g)) + 0.020 * sin(rad(2 * g)), 360.0)
        val e = 23.439 - 0.00000036 * d
        val ra = fix(deg(atan2(cos(rad(e)) * sin(rad(l)), cos(rad(l)))) / 15.0, 24.0)
        val decl = deg(asin(sin(rad(e)) * sin(rad(l))))
        return decl to (q / 15.0 - ra)
    }

    fun compute(date: LocalDate, city: PrayerCity): PrayerDay {
        val zone = ZoneId.of(city.zoneId)
        val noon = date.atTime(12, 0).atZone(zone)
        val tz = zone.rules.getOffset(noon.toInstant()).totalSeconds / 3600.0
        val lat = city.lat
        val jd = julian(date.year, date.monthValue, date.dayOfMonth) - city.lng / 360.0
        val method = city.method

        fun midDay(t: Double): Double = fix(12.0 - sunPosition(jd + t).second, 24.0)

        fun angleTime(angle: Double, t: Double, ccw: Boolean): Double {
            val decl = sunPosition(jd + t).first
            val x = (-sin(rad(angle)) - sin(rad(decl)) * sin(rad(lat))) /
                (cos(rad(decl)) * cos(rad(lat)))
            if (x < -1.0 || x > 1.0) return Double.NaN
            val v = deg(acos(x)) / 15.0
            return midDay(t) + if (ccw) -v else v
        }

        fun asrTime(t: Double): Double {
            val decl = sunPosition(jd + t).first
            val angle = -deg(atan2(1.0, 1.0 + tan(rad(abs(lat - decl)))))
            return angleTime(angle, t, false)
        }

        // تقريب أولي ثم تحسينان متتاليان
        var t = doubleArrayOf(5.0, 6.0, 12.0, 13.0, 18.0, 18.0).map { it / 24.0 }
        var r = DoubleArray(6)
        repeat(2) {
            val fajr = angleTime(method.fajrAngle, t[0], true)
            val sunrise = angleTime(0.833, t[1], true)
            val dhuhr = midDay(t[2])
            val asr = asrTime(t[3])
            val maghrib = angleTime(0.833, t[4], false)
            val isha = if (method.ishaMinutes > 0) maghrib + method.ishaMinutes / 60.0
            else angleTime(method.ishaAngle, t[5], false)
            r = doubleArrayOf(fajr, sunrise, dhuhr, asr, maghrib, isha)
            // إن فشل حساب الفجر/العشاء (خطوط عرض عالية) نستعمل قاعدة سُبع/جزء الليل
            val night = fix(r[1] - r[4], 24.0)
            if (r[0].isNaN()) r[0] = r[1] - method.fajrAngle / 60.0 * night
            if (r[5].isNaN()) r[5] = r[4] + method.ishaAngle / 60.0 * night
            t = r.map { if (it.isNaN()) 0.5 else it / 24.0 }
        }

        val offset = tz - city.lng / 15.0
        val start: LocalDateTime = LocalDateTime.of(date, LocalTime.MIDNIGHT)
        val times = r.map { h ->
            val minutes = Math.round((h + offset) * 60.0)
            start.plusMinutes(minutes).atZone(zone)
        }
        return PrayerDay(date, times)
    }
}
