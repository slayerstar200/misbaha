package com.misbaha.app

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/**
 * منطق مواقيت وزارة الأوقاف (بلا اعتماد على Android): تحليل ملف
 * habous.gov.ma/data/horaires-YYYY-MM.js والتحقق منه وحفظ آخر نسخة صحيحة.
 *
 * لا يُنفَّذ JavaScript: يُقبل الغلاف المعروف فقط ثم يُقرأ ما بداخله كـ JSON.
 * أي اختلاف في البنية = رفض الملف كله، ولا يُمس المحفوظ.
 */
class HabousException(message: String, val notPublished: Boolean = false) : IOException(message)

object HabousStore {
    fun url(month: YearMonth) = "https://www.habous.gov.ma/data/horaires-$month.js"

    private val COLS = listOf("Fajr", "Chorouq", "Dhuhr", "Asr", "Maghrib", "Ishae")
    private val WRAPPER = Regex(
        "^\\s*\\(\\s*window\\.HORAIRES_MOIS\\s*=\\s*window\\.HORAIRES_MOIS\\s*\\|\\|\\s*\\[]\\s*\\)" +
            "\\s*\\.push\\((\\{.*\\})\\)\\s*;?\\s*$",
        RegexOption.DOT_MATCHES_ALL
    )
    private val TIME = Regex("([01]\\d|2[0-3]):[0-5]\\d")

    /** أقصى فرق مقبول بين يومين متتاليين (الملاحظ في دجنبر 2026: دقيقة واحدة). */
    private const val MAX_DAILY_STEP = 5L
    /** أقصى ابتعاد عن الحساب الفلكي: يكشف فرق ساعة أو مدينة خاطئة. */
    private const val MAX_FROM_CALC = 15L
    private const val REFRESH_AFTER_MS = 7L * 24 * 3600 * 1000
    private const val RETRY_AFTER_MS = 6L * 3600 * 1000
    private const val NEXT_MONTH_FROM_DAY = 20

    /**
     * معرّف المدينة في التطبيق -> (رمزها "c" في ملف الوزارة، اسمها "n" فيه).
     * الاسم يُتحقق منه عند كل تنزيل حتى يُكتشف أي تغيير في الترقيم.
     * المدن غير المذكورة هنا ليست في قائمة الوزارة، ولا تُعطى توقيت مدينة مجاورة.
     */
    val CITIES: Map<String, Pair<Int, String>> = mapOf(
        "rabat" to (1 to "الرباط"), "khemisset" to (2 to "الخميسات"), "tiflet" to (3 to "تيفلت"),
        "rommani" to (4 to "الرماني"), "bouznika" to (6 to "بوزنيقة"), "kenitra" to (7 to "القنيطرة"),
        "sidi-kacem" to (8 to "سيدي قاسم"), "sidi-yahya-el-gharb" to (9 to "سيدي يحيى الغرب"),
        "sidi-slimane" to (10 to "سيدي سليمان"), "souk-el-arbaa" to (11 to "سوق أربعاء الغرب"),
        "tanger" to (14 to "طنجة"), "tetouan" to (15 to "تطوان"), "larache" to (16 to "العرائش"),
        "assilah" to (17 to "أصيلة"), "chefchaouen" to (18 to "شفشاون"), "martil" to (19 to "مرتيل"),
        "m-diq" to (20 to "المضيق"), "ksar-el-kebir" to (21 to "القصر الكبير"),
        "al-hoceima" to (23 to "الحسيمة"), "fnideq" to (25 to "الفنيدق"), "ouezzane" to (29 to "وزان"),
        "oujda" to (31 to "وجدة"), "berkane" to (32 to "بركان"), "figuig" to (33 to "فكيك"),
        "bouarfa" to (34 to "بوعرفة"), "guercif" to (35 to "كرسيف"), "jerada" to (36 to "جرادة"),
        "taourirt" to (38 to "تاوريرت"), "nador" to (39 to "الناظور"), "beni-ansar" to (43 to "بني أنصار"),
        "saidia" to (49 to "السعيدية"), "ahfir" to (53 to "أحفير"), "zaio" to (54 to "زايو"),
        "driouch" to (55 to "دريوش"), "casablanca" to (58 to "الدار البيضاء"),
        "mohammedia" to (59 to "المحمدية"), "benslimane" to (60 to "بن سليمان"), "settat" to (61 to "سطات"),
        "el-gara" to (62 to "الكارة"), "ben-ahmed" to (64 to "ابن أحمد"), "berrechid" to (65 to "برشيد"),
        "el-jadida" to (66 to "الجديدة"), "azemmour" to (67 to "أزمور"), "sidi-bennour" to (68 to "سيدي بنور"),
        "khenifra" to (70 to "خنيفرة"), "beni-mellal" to (73 to "بني ملال"), "azilal" to (74 to "أزيلال"),
        "fquih-ben-salah" to (75 to "الفقيه بنصالح"), "demnate" to (76 to "دمنات"),
        "kasba-tadla" to (78 to "قصبة تادلة"), "khouribga" to (79 to "خريبكة"), "oued-zem" to (80 to "وادي زم"),
        "fes" to (81 to "فاس"), "sefrou" to (82 to "صفرو"), "moulay-yacoub" to (83 to "مولاي يعقوب"),
        "boulemane" to (84 to "بولمان"), "missour" to (85 to "ميسور"),
        "imouzzer-kandar" to (88 to "إموزار كندر"), "taza" to (89 to "تازة"), "taounate" to (90 to "تاونات"),
        "meknes" to (99 to "مكناس"), "ifrane" to (100 to "يفرن"), "el-hajeb" to (101 to "الحاجب"),
        "azrou" to (103 to "آزرو"), "marrakech" to (104 to "مراكش"),
        "kelaat-sraghna" to (105 to "قلعة السراغنة"), "essaouira" to (106 to "الصويرة"),
        "chichaoua" to (107 to "شيشاوة"), "ben-guerir" to (108 to "بنجرير"), "tamanar" to (110 to "تمنار"),
        "safi" to (111 to "آسفي"), "youssoufia" to (113 to "اليوسفية"), "agadir" to (117 to "أكادير"),
        "taroudant" to (118 to "تارودانت"), "tiznit" to (119 to "تزنيت"), "tafraoute" to (122 to "تافراوت"),
        "tata" to (123 to "طاطا"), "akka" to (124 to "أقا"),
        "biougra-chtouka-ait-baha" to (126 to "بويكرة"), "oulad-teima" to (127 to "أولاد تايمة"),
        "errachidia" to (128 to "الرشيدية"), "rissani" to (129 to "الريصاني"), "erfoud" to (130 to "أرفود"),
        "goulmima" to (132 to "كلميمة"), "tinejdad" to (134 to "تنجداد"), "rich" to (135 to "الريش"),
        "midelt" to (136 to "ميدلت"), "zagora" to (137 to "زاكورة"), "ouarzazate" to (138 to "ورزازات"),
        "tinghir" to (139 to "تنغير"), "kelaat-m-gouna" to (141 to "قلعة مكونة"), "agdz" to (142 to "أكدز"),
        "boumalne-dades" to (143 to "بومالن دادس"), "sidi-ifni" to (148 to "سيدي إفني"),
        "guelmim" to (149 to "كلميم"), "assa" to (150 to "أسا"), "zag" to (151 to "الزاك"),
        "tan-tan" to (152 to "طانطان"), "bouizakarne" to (153 to "بويزكارن"), "laayoune" to (156 to "العيون"),
        "smara" to (157 to "السمارة"), "boujdour" to (158 to "بوجدور"), "tarfaya" to (159 to "طرفاية"),
        "dakhla" to (165 to "الداخلة"), "lagouira" to (166 to "الكويرة"), "aousserd" to (167 to "أوسرد"),
        "bir-gandouz" to (168 to "بئر كندوز"), "imintanoute" to (305 to "إيمنتانوت"),
        "ait-ourir" to (314 to "آيت ورير")
    )

    class Month(val month: YearMonth, val names: Map<Int, String>, val times: Map<Int, List<List<LocalTime>>>)

    private class Cached(val stamp: Long, val data: Month)

    @Volatile private var months: Map<YearMonth, Cached> = emptyMap()

    fun times(cityId: String, date: LocalDate): List<LocalTime>? {
        val code = CITIES[cityId]?.first ?: return null
        return months[YearMonth.from(date)]?.data?.times?.get(code)?.get(date.dayOfMonth - 1)
    }

    /** وقت آخر تنزيل ناجح ومتحقق منه لهذا الشهر. */
    fun updatedAt(month: YearMonth): Long? = months[month]?.stamp

    fun clear() {
        months = emptyMap()
    }

    // ───── التحليل ─────

    private fun fail(why: String): Nothing = throw HabousException(why)

    private fun string(a: JSONArray, i: Int): String = a.get(i) as? String ?: fail("قيمة غير نصية في الملف")

    fun parse(js: String, expected: YearMonth): Month {
        val body = WRAPPER.find(js.removePrefix("\uFEFF"))?.groupValues?.get(1)
            ?: fail("تغيّرت بنية ملف الوزارة (الغلاف غير معروف)")
        try {
            val root = JSONObject(body)
            if (root.getInt("annee") != expected.year || root.getInt("mois") != expected.monthValue)
                fail("الملف لا يخص شهر $expected")
            if (root.getString("fuseau") != "GMT") fail("تغيّرت المنطقة الزمنية في ملف الوزارة")
            val cols = root.getJSONArray("cols")
            if (List(cols.length()) { string(cols, it) } != COLS) fail("تغيّرت أعمدة ملف الوزارة")

            val names = HashMap<Int, String>()
            val times = HashMap<Int, List<List<LocalTime>>>()
            val cities = root.getJSONArray("villes")
            for (i in 0 until cities.length()) {
                val city = cities.getJSONObject(i)
                val code = city.getInt("c")
                val name = city.getString("n")
                val rows = city.getJSONArray("h")
                if (code in times) fail("رمز مدينة مكرر: $code")
                if (rows.length() != expected.lengthOfMonth()) fail("عدد أيام $name غير مكتمل")
                val days = List(rows.length()) { d ->
                    val row = rows.getJSONArray(d)
                    if (row.length() != COLS.size) fail("أوقات ناقصة في $name")
                    val day = List(COLS.size) { k ->
                        val s = string(row, k)
                        if (!TIME.matches(s)) fail("وقت غير صالح في $name: $s")
                        LocalTime.parse(s)
                    }
                    if (!day.zipWithNext().all { (a, b) -> a < b }) fail("أوقات غير مرتبة في $name")
                    day
                }
                val jumps = days.zipWithNext().any { (a, b) ->
                    COLS.indices.any { abs(ChronoUnit.MINUTES.between(a[it], b[it])) > MAX_DAILY_STEP }
                }
                if (jumps) fail("قفزة غير معقولة بين يومين في $name")
                names[code] = name
                times[code] = days
            }
            return Month(expected, names, times)
        } catch (e: HabousException) {
            throw e
        } catch (e: Exception) {
            fail("تغيّرت بنية ملف الوزارة")
        }
    }

    private fun sameName(a: String, b: String): Boolean {
        fun n(s: String) = s.replace(Regex("[أإآ]"), "ا").replace(" ", "").trim()
        return n(a) == n(b)
    }

    /** التحقق من كل مدينة مستعملة في التطبيق: الاسم المطابق للرمز، والقرب من الحساب الفلكي. */
    fun validate(data: Month) {
        for ((id, ref) in CITIES) {
            val (code, expectedName) = ref
            val name = data.names[code] ?: fail("مدينة مفقودة من الملف: $expectedName")
            if (!sameName(name, expectedName)) fail("تغيّر ترقيم المدن: $code لم يعد $expectedName")
            val city = PrayerCities.byId(id) ?: continue
            data.times.getValue(code).forEachIndexed { i, day ->
                val calc = PrayerCalc.compute(data.month.atDay(i + 1), city, useOfficial = false).times
                day.indices.forEach {
                    if (abs(ChronoUnit.MINUTES.between(calc[it].toLocalTime(), day[it])) > MAX_FROM_CALC)
                        fail("أوقات $expectedName بعيدة عن المعقول")
                }
            }
        }
    }

    private fun decode(bytes: ByteArray): String = try {
        Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes)).toString()
    } catch (e: CharacterCodingException) {
        fail("ترميز الملف تالف")
    }

    private fun read(bytes: ByteArray, month: YearMonth) = parse(decode(bytes), month).also(::validate)

    // ───── التخزين ─────

    private fun file(dir: File, month: YearMonth) = File(dir, "$month.js")
    private fun tried(dir: File, month: YearMonth) = File(dir, "$month.tried")

    /** يقرأ المحفوظ (الشهر السابق والحالي والتالي)؛ لا يُحفظ إلا ما اجتاز التحقق. */
    @Synchronized
    fun load(dir: File, today: LocalDate) {
        val now = YearMonth.from(today)
        val out = HashMap<YearMonth, Cached>()
        for (month in listOf(now.minusMonths(1), now, now.plusMonths(1))) {
            val f = file(dir, month)
            if (!f.isFile) continue
            val stamp = f.lastModified()
            val old = months[month]
            val entry = if (old != null && old.stamp == stamp) old
            else runCatching { Cached(stamp, parse(decode(f.readBytes()), month)) }.getOrNull()
            if (entry != null) out[month] = entry
        }
        months = out
    }

    /**
     * ينزّل شهراً ويحفظه فقط إن اجتاز كل الفحوص. أي خطأ يُرمى ويبقى المحفوظ كما هو.
     * يُرجع true إن تغيّر المحتوى.
     */
    fun update(dir: File, month: YearMonth, nowMs: Long, fetch: (String) -> ByteArray): Boolean {
        dir.mkdirs()
        runCatching { tried(dir, month).apply { writeText("") }.setLastModified(nowMs) }
        val bytes = fetch(url(month))
        val data = read(bytes, month)
        return save(dir, month, nowMs, bytes, data)
    }

    /** القفل هنا فقط، لا أثناء التنزيل، حتى لا تنتظر الواجهةُ الشبكةَ. */
    @Synchronized
    private fun save(dir: File, month: YearMonth, nowMs: Long, bytes: ByteArray, data: Month): Boolean {
        val target = file(dir, month)
        val changed = !target.isFile || !target.readBytes().contentEquals(bytes)
        val temp = File(dir, "$month.tmp")
        temp.writeBytes(bytes)
        if (!temp.renameTo(target)) {
            temp.delete()
            throw HabousException("تعذّر حفظ البيانات على الجهاز")
        }
        target.setLastModified(nowMs)
        months = months + (month to Cached(target.lastModified(), data))
        return changed
    }

    /** الأشهر التي ينبغي طلبها الآن. */
    fun due(dir: File, today: LocalDate, nowMs: Long, force: Boolean): List<YearMonth> {
        val now = YearMonth.from(today)
        val next = now.plusMonths(1)
        val wantNext = today.dayOfMonth >= NEXT_MONTH_FROM_DAY
        if (force) return if (wantNext) listOf(now, next) else listOf(now)
        fun recentlyTried(m: YearMonth) = tried(dir, m).let { it.isFile && nowMs - it.lastModified() in 0 until RETRY_AFTER_MS }
        fun stale(m: YearMonth) = file(dir, m).let { !it.isFile || months[m] == null || nowMs - it.lastModified() > REFRESH_AFTER_MS }
        return buildList {
            if (stale(now) && !recentlyTried(now)) add(now)
            if (wantNext && stale(next) && !recentlyTried(next)) add(next)
        }
    }
}

/** أوقات وضع رمضان: الإمساك من طلوع الفجر، والإفطار عند المغرب (لا هامش مُضاف). */
class RamadanTimes(day: PrayerDay) {
    val imsak = day.times[0]
    val iftar = day.times[4]
}
