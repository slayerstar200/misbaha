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
enum class PrayerMethod(
    val fajrAngle: Double,
    val ishaAngle: Double,
    val ishaMinutes: Int = 0,
    /** تعديلات بالدقائق (وزارة الأوقاف المغربية: الشروق -3، الظهر +5، المغرب +5). */
    val sunriseAdj: Int = 0,
    val dhuhrAdj: Int = 0,
    val maghribAdj: Int = 0
) {
    MWL(18.0, 17.0),
    EGYPT(19.5, 17.5),
    UMM_AL_QURA(18.5, 0.0, 90),
    MOROCCO(19.0, 17.0, 0, -3, 5, 5),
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
    val method: PrayerMethod,
    val regionAr: String = "",
    val regionFr: String = ""
)

/** مواقيت يوم واحد (بتوقيت المدينة). الترتيب: الفجر، الشروق، الظهر، العصر، المغرب، العشاء. */
data class PrayerDay(val date: LocalDate, val times: List<ZonedDateTime>)

object PrayerCities {
    private val R1 = "جهة طنجة - تطوان - الحسيمة" to "Tanger-Tétouan-Al Hoceïma"
    private val R2 = "جهة الشرق" to "Oriental"
    private val R3 = "جهة فاس - مكناس" to "Fès-Meknès"
    private val R4 = "جهة الرباط - سلا - القنيطرة" to "Rabat-Salé-Kénitra"
    private val R5 = "جهة بني ملال - خنيفرة" to "Béni Mellal-Khénifra"
    private val R6 = "جهة الدار البيضاء - سطات" to "Casablanca-Settat"
    private val R7 = "جهة مراكش - آسفي" to "Marrakech-Safi"
    private val R8 = "جهة درعة - تافيلالت" to "Drâa-Tafilalet"
    private val R9 = "جهة سوس - ماسة" to "Souss-Massa"
    private val R10 = "جهة كلميم - واد نون" to "Guelmim-Oued Noun"
    private val R11 = "جهة العيون - الساقية الحمراء" to "Laâyoune-Sakia El Hamra"
    private val R12 = "جهة الداخلة - وادي الذهب" to "Dakhla-Oued Ed-Dahab"

    private fun c(id: String, ar: String, fr: String, lat: Double, lng: Double, region: Pair<String, String>) =
        PrayerCity(id, ar, fr, lat, lng, "Africa/Casablanca", PrayerMethod.MOROCCO, region.first, region.second)

    /** مدن المغرب مجمّعة حسب الجهات الاثنتي عشرة (الترتيب هو ترتيب العرض). */
    val all: List<PrayerCity> = listOf(
        // 1. Tanger-Tétouan-Al Hoceïma
        c("tanger", "طنجة", "Tanger", 35.7595, -5.834, R1),
        c("tetouan", "تطوان", "Tétouan", 35.5785, -5.3684, R1),
        c("al-hoceima", "الحسيمة", "Al Hoceïma", 35.2517, -3.9372, R1),
        c("larache", "العرائش", "Larache", 35.1932, -6.1557, R1),
        c("ksar-el-kebir", "القصر الكبير", "Ksar El Kébir", 35.0017, -5.9039, R1),
        c("chefchaouen", "شفشاون", "Chefchaouen", 35.1688, -5.2636, R1),
        c("assilah", "أصيلة", "Assilah", 35.465, -6.0334, R1),
        c("fnideq", "الفنيدق", "Fnideq", 35.8489, -5.3569, R1),
        c("m-diq", "المضيق", "M'diq", 35.6849, -5.3256, R1),
        c("martil", "مرتيل", "Martil", 35.6167, -5.275, R1),
        c("ouezzane", "وزان", "Ouezzane", 34.7969, -5.5782, R1),
        c("imzouren", "إمزورن", "Imzouren", 35.1456, -3.8472, R1),
        c("beni-bouayach", "بني بوعياش", "Béni Bouayach", 35.1667, -3.9667, R1),
        // 2. Oriental
        c("oujda", "وجدة", "Oujda", 34.6867, -1.9114, R2),
        c("nador", "الناظور", "Nador", 35.1681, -2.9335, R2),
        c("berkane", "بركان", "Berkane", 34.92, -2.32, R2),
        c("taourirt", "تاوريرت", "Taourirt", 34.4072, -2.8978, R2),
        c("guercif", "جرسيف", "Guercif", 34.2256, -3.3522, R2),
        c("jerada", "جرادة", "Jerada", 34.3117, -2.1628, R2),
        c("driouch", "الدريوش", "Driouch", 34.9794, -3.3836, R2),
        c("figuig", "فجيج", "Figuig", 32.1092, -1.2297, R2),
        c("bouarfa", "بوعرفة", "Bouarfa", 32.5333, -1.9667, R2),
        c("saidia", "السعيدية", "Saïdia", 35.0869, -2.2306, R2),
        c("ahfir", "أحفير", "Ahfir", 34.9333, -2.1, R2),
        c("el-aroui", "العروي", "El Aroui", 34.9833, -3.0167, R2),
        c("zaio", "زايو", "Zaïo", 34.9333, -2.75, R2),
        c("beni-ansar", "بني أنصار", "Béni Ansar", 35.2833, -2.9333, R2),
        // 3. Fès-Meknès
        c("fes", "فاس", "Fès", 34.0181, -5.0078, R3),
        c("meknes", "مكناس", "Meknès", 33.8935, -5.5473, R3),
        c("taza", "تازة", "Taza", 34.21, -4.01, R3),
        c("sefrou", "صفرو", "Sefrou", 33.83, -4.8333, R3),
        c("ifrane", "إفران", "Ifrane", 33.5228, -5.111, R3),
        c("azrou", "أزرو", "Azrou", 33.4342, -5.2214, R3),
        c("el-hajeb", "الحاجب", "El Hajeb", 33.6906, -5.3694, R3),
        c("moulay-yacoub", "مولاي يعقوب", "Moulay Yacoub", 34.0833, -5.1833, R3),
        c("taounate", "تاونات", "Taounate", 34.5372, -4.64, R3),
        c("boulemane", "بولمان", "Boulemane", 33.3633, -4.7283, R3),
        c("missour", "ميسور", "Missour", 33.05, -3.9833, R3),
        c("outat-el-haj", "أوطاط الحاج", "Outat El Haj", 33.3667, -3.6833, R3),
        c("imouzzer-kandar", "إيموزار كندر", "Imouzzer Kandar", 33.7333, -5.0, R3),
        // 4. Rabat-Salé-Kénitra
        c("rabat", "الرباط", "Rabat", 34.0209, -6.8416, R4),
        c("sale", "سلا", "Salé", 34.0531, -6.7985, R4),
        c("kenitra", "القنيطرة", "Kénitra", 34.261, -6.5802, R4),
        c("temara", "تمارة", "Témara", 33.9278, -6.9068, R4),
        c("skhirat", "الصخيرات", "Skhirat", 33.85, -7.0333, R4),
        c("khemisset", "الخميسات", "Khémisset", 33.8244, -6.0661, R4),
        c("tiflet", "تيفلت", "Tiflet", 33.8942, -6.3064, R4),
        c("sidi-kacem", "سيدي قاسم", "Sidi Kacem", 34.2214, -5.7071, R4),
        c("sidi-slimane", "سيدي سليمان", "Sidi Slimane", 34.265, -5.9258, R4),
        c("mechra-bel-ksiri", "مشرع بلقصيري", "Mechra Bel Ksiri", 34.5667, -5.95, R4),
        c("sidi-yahya-el-gharb", "سيدي يحيى الغرب", "Sidi Yahya El Gharb", 34.3, -6.3, R4),
        c("souk-el-arbaa", "سوق الأربعاء الغرب", "Souk El Arbaa", 34.6833, -5.9833, R4),
        c("rommani", "الرماني", "Rommani", 33.5167, -6.6667, R4),
        c("harhoura", "الهرهورة", "Harhoura", 33.9667, -6.8667, R4),
        // 5. Béni Mellal-Khénifra
        c("beni-mellal", "بني ملال", "Béni Mellal", 32.3373, -6.3498, R5),
        c("khouribga", "خريبكة", "Khouribga", 32.8811, -6.9063, R5),
        c("khenifra", "خنيفرة", "Khénifra", 32.9344, -5.6678, R5),
        c("fquih-ben-salah", "الفقيه بن صالح", "Fquih Ben Salah", 32.5, -6.6833, R5),
        c("azilal", "أزيلال", "Azilal", 31.9667, -6.5667, R5),
        c("kasba-tadla", "قصبة تادلة", "Kasba Tadla", 32.5972, -6.2656, R5),
        c("oued-zem", "وادي زم", "Oued Zem", 32.8667, -6.5667, R5),
        c("boujaad", "أبي الجعد", "Boujaad", 32.7667, -6.4167, R5),
        c("souk-sebt-ouled-nemma", "سوق السبت أولاد النمة", "Souk Sebt Ouled Nemma", 32.2833, -6.7, R5),
        c("mrirt", "مريرت", "Mrirt", 33.15, -5.5667, R5),
        c("demnate", "دمنات", "Demnate", 31.7333, -7.0, R5),
        // 6. Casablanca-Settat
        c("casablanca", "الدار البيضاء", "Casablanca", 33.5731, -7.5898, R6),
        c("mohammedia", "المحمدية", "Mohammédia", 33.6866, -7.383, R6),
        c("settat", "سطات", "Settat", 33.0011, -7.6166, R6),
        c("el-jadida", "الجديدة", "El Jadida", 33.2316, -8.5007, R6),
        c("berrechid", "برشيد", "Berrechid", 33.2655, -7.5875, R6),
        c("benslimane", "بنسليمان", "Benslimane", 33.6167, -7.1167, R6),
        c("bouznika", "بوزنيقة", "Bouznika", 33.7894, -7.1594, R6),
        c("sidi-bennour", "سيدي بنور", "Sidi Bennour", 32.65, -8.4333, R6),
        c("mediouna", "مديونة", "Médiouna", 33.45, -7.5167, R6),
        c("nouaceur", "النواصر", "Nouaceur", 33.3667, -7.5833, R6),
        c("azemmour", "أزمور", "Azemmour", 33.2833, -8.3417, R6),
        c("bir-jdid", "البئر الجديد", "Bir Jdid", 33.2167, -8.0, R6),
        c("ben-ahmed", "ابن أحمد", "Ben Ahmed", 33.0667, -7.2667, R6),
        c("el-gara", "الكارة", "El Gara", 33.25, -7.4167, R6),
        // 7. Marrakech-Safi
        c("marrakech", "مراكش", "Marrakech", 31.6295, -7.9811, R7),
        c("safi", "آسفي", "Safi", 32.2994, -9.2372, R7),
        c("essaouira", "الصويرة", "Essaouira", 31.5085, -9.7595, R7),
        c("kelaat-sraghna", "قلعة السراغنة", "Kelâat Sraghna", 32.0577, -7.4064, R7),
        c("ben-guerir", "ابن جرير", "Ben Guerir", 32.2358, -7.9531, R7),
        c("youssoufia", "اليوسفية", "Youssoufia", 32.2467, -8.53, R7),
        c("chichaoua", "شيشاوة", "Chichaoua", 31.54, -8.765, R7),
        c("tahannaout", "تحناوت", "Tahannaout", 31.35, -7.95, R7),
        c("ait-ourir", "آيت أورير", "Aït Ourir", 31.56, -7.66, R7),
        c("imintanoute", "إمنتانوت", "Imintanoute", 31.1833, -8.8667, R7),
        c("amizmiz", "أمزميز", "Amizmiz", 31.2167, -8.25, R7),
        c("chemaia", "الشماعية", "Chemaia", 32.05, -8.67, R7),
        c("tamanar", "تمنار", "Tamanar", 31.0, -9.5833, R7),
        // 8. Drâa-Tafilalet
        c("errachidia", "الرشيدية", "Errachidia", 31.9314, -4.4244, R8),
        c("ouarzazate", "ورزازات", "Ouarzazate", 30.9189, -6.8934, R8),
        c("zagora", "زاكورة", "Zagora", 30.3324, -5.8384, R8),
        c("tinghir", "تنغير", "Tinghir", 31.5147, -5.5328, R8),
        c("midelt", "ميدلت", "Midelt", 32.6852, -4.745, R8),
        c("erfoud", "أرفود", "Erfoud", 31.4333, -4.2333, R8),
        c("rissani", "الريصاني", "Rissani", 31.2833, -4.2667, R8),
        c("goulmima", "كلميمة", "Goulmima", 31.6833, -4.95, R8),
        c("tinejdad", "تنجداد", "Tinejdad", 31.5167, -5.0167, R8),
        c("boumalne-dades", "بومالن دادس", "Boumalne Dadès", 31.35, -5.9833, R8),
        c("kelaat-m-gouna", "قلعة مكونة", "Kelaat M'Gouna", 31.2347, -6.1286, R8),
        c("agdz", "أگدز", "Agdz", 30.6833, -6.45, R8),
        c("rich", "الريش", "Rich", 32.25, -4.5, R8),
        // 9. Souss-Massa
        c("agadir", "أكادير", "Agadir", 30.4278, -9.5981, R9),
        c("inezgane", "إنزكان", "Inezgane", 30.3553, -9.5361, R9),
        c("ait-melloul", "آيت ملول", "Aït Melloul", 30.3347, -9.4986, R9),
        c("dcheira-el-jihadia", "الدشيرة الجهادية", "Dcheira El Jihadia", 30.3833, -9.55, R9),
        c("taroudant", "تارودانت", "Taroudant", 30.4703, -8.8769, R9),
        c("tiznit", "تيزنيت", "Tiznit", 29.6974, -9.7316, R9),
        c("biougra-chtouka-ait-baha", "اشتوكة آيت باها (بيوكرى)", "Biougra (Chtouka Aït Baha)", 30.2167, -9.3667, R9),
        c("tata", "طاطا", "Tata", 29.7433, -7.9728, R9),
        c("oulad-teima", "أولاد تايمة", "Oulad Teima", 30.3967, -9.2167, R9),
        c("oulad-berhil", "أولاد برحيل", "Oulad Berhil", 30.65, -8.3, R9),
        c("tafraoute", "تافراوت", "Tafraoute", 29.7228, -8.9764, R9),
        c("akka", "أقا", "Akka", 29.3833, -8.25, R9),
        // 10. Guelmim-Oued Noun
        c("guelmim", "كلميم", "Guelmim", 28.987, -10.0574, R10),
        c("tan-tan", "طانطان", "Tan-Tan", 28.438, -11.1032, R10),
        c("sidi-ifni", "سيدي إفني", "Sidi Ifni", 29.3797, -10.1731, R10),
        c("assa", "آسا", "Assa", 28.61, -9.43, R10),
        c("zag", "الزاك", "Zag", 28.01, -9.1, R10),
        c("el-ouatia", "الوطية", "El Ouatia", 28.4833, -11.3333, R10),
        c("bouizakarne", "بويزكارن", "Bouizakarne", 29.1833, -9.7167, R10),
        c("lakhsass", "الأخصاص", "Lakhsass", 29.4167, -9.9167, R10),
        // 11. Laâyoune-Sakia El Hamra
        c("laayoune", "العيون", "Laâyoune", 27.1253, -13.1625, R11),
        c("smara", "السمارة", "Smara", 26.7384, -11.6719, R11),
        c("boujdour", "بوجدور", "Boujdour", 26.125, -14.4842, R11),
        c("tarfaya", "طرفاية", "Tarfaya", 27.9372, -12.9264, R11),
        c("el-marsa", "المرسى", "El Marsa", 27.0833, -13.4167, R11),
        // 12. Dakhla-Oued Ed-Dahab
        c("dakhla", "الداخلة", "Dakhla", 23.6848, -15.958, R12),
        c("lagouira", "الكويرة", "Lagouira", 20.9333, -17.0333, R12),
        c("bir-gandouz", "بئر كندوز", "Bir Gandouz", 21.5667, -16.5, R12),
        c("aousserd", "أوسرد", "Aousserd", 22.55, -14.3333, R12)
    ).distinctBy { it.id }.distinctBy { it.ar }

    /** الجهات بترتيبها (عربي، فرنسي). */
    val regions: List<Pair<String, String>> = all.map { it.regionAr to it.regionFr }.distinct()

    val default: PrayerCity = all.first { it.id == "rabat" }

    /** أقرب مدينة في القائمة إلى إحداثيات معيّنة. */
    fun nearest(lat: Double, lng: Double): PrayerCity = all.minByOrNull {
        val dLat = Math.toRadians(it.lat - lat)
        val dLng = Math.toRadians(it.lng - lng)
        Math.sin(dLat / 2) * Math.sin(dLat / 2) +
            Math.cos(Math.toRadians(lat)) * Math.cos(Math.toRadians(it.lat)) *
            Math.sin(dLng / 2) * Math.sin(dLng / 2)
    } ?: default

    fun byId(id: String?): PrayerCity? = all.firstOrNull { it.id == id }

    /** التطبيق خاص بالمغرب: الاختيار الأولي هو الرباط إلى أن يحدّد المستخدم مدينته. */
    fun guessFromTimeZone(tzId: String): PrayerCity = default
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

        // تعديلات الطريقة (دقائق)
        r[1] += method.sunriseAdj / 60.0
        r[2] += method.dhuhrAdj / 60.0
        r[4] += method.maghribAdj / 60.0
        if (method.ishaMinutes > 0) r[5] += method.maghribAdj / 60.0

        val offset = tz - city.lng / 15.0
        val start: LocalDateTime = LocalDateTime.of(date, LocalTime.MIDNIGHT)
        val times = r.map { h ->
            val minutes = Math.round((h + offset) * 60.0)
            start.plusMinutes(minutes).atZone(zone)
        }
        return PrayerDay(date, times)
    }
}
