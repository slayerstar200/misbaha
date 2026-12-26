package com.misbaha.app

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.concurrent.thread
import kotlin.math.abs

/** جدول الشهر من hespress.com/priere: يُنزَّل ويُتحقق منه ثم يُحفظ على الجهاز. */
object HespressData {
    private val SLUGS = mapOf("oujda" to "oujda", "bouarfa" to "bouarfa", "jerada" to "jerada", "berkane" to "berkane", "taourirt" to "taourirt", "nador" to "nador", "guercif" to "guercif", "taza" to "taza", "missour" to "missour", "errachidia" to "errachidia", "taounate" to "taounate", "boulemane" to "boulemane", "midelt" to "midelt", "sefrou" to "sefrou", "fes" to "fes", "imouzzer-kandar" to "imouzzer-kandar", "tinejdad" to "tinejdad", "ifrane" to "ifrane", "moulay-yacoub" to "moulay-yacoub", "azrou" to "azrou", "tetouan" to "tetouan", "el-hajeb" to "el-hajeb", "meknes" to "meknes", "khenifra" to "khenifra", "sidi-kacem" to "sidi-kacem", "tanger" to "tanger", "zagora" to "zagora", "ksar-el-kebir" to "ksar-el-kebir", "sidi-slimane" to "sidi-slimane", "souk-el-arbaa" to "souk-el-arbaa", "khemisset" to "khemisset", "beni-mellal" to "beni-mellal", "oued-zem" to "oued-zem", "azilal" to "azilal", "kenitra" to "kenitra", "rommani" to "rommani", "khouribga" to "khouribga", "bouznika" to "bouznika", "mohammedia" to "mohammedia", "berrechid" to "berrechid", "settat" to "settat", "casablanca" to "casablanca", "tata" to "tata", "marrakech" to "marrakech", "akka" to "akka", "azemmour" to "azemmour", "youssoufia" to "youssoufia", "taroudant" to "taroudant", "safi" to "safi", "zag" to "zag", "assa" to "assa", "agadir" to "agadir", "tiznit" to "tiznit", "essaouira" to "essaouira", "guelmim" to "guelmim", "sidi-ifni" to "sidi-ifni", "smara" to "smara", "laayoune" to "laayoune", "boujdour" to "boujdour", "dakhla" to "dakhla", "lagouira" to "lagouira", "rissani" to "rissani", "boujaad" to "boujaad", "goulmima" to "guelmima", "ouezzane" to "ouazzane", "assilah" to "asilah", "kelaat-m-gouna" to "kalaat-megouna", "larache" to "tarache", "sidi-yahya-el-gharb" to "sidi-yahya-lgharb", "tiflet" to "tifelt", "rabat" to "rabat-sale", "sale" to "rabat-sale", "ouarzazate" to "ouerzazat", "demnate" to "demnat", "benslimane" to "ben-slimane", "el-gara" to "lgara", "kelaat-sraghna" to "kelaat-esraghna", "ben-guerir" to "bengrir", "el-jadida" to "eljadida", "tafraoute" to "tafraout", "tan-tan" to "tantan", "tarfaya" to "terfaya", "al-hoceima" to "alhoceima", "chefchaouen" to "chefchaouan", "figuig" to "feguig", "erfoud" to "arfoud", "kasba-tadla" to "kesbat-tadla", "rich" to "er-rich")
    private val MONTHS = mapOf(
        "يناير" to 1, "فبراير" to 2, "مارس" to 3, "أبريل" to 4, "ابريل" to 4, "ماي" to 5, "مايو" to 5,
        "يونيو" to 6, "يوليوز" to 7, "يوليو" to 7, "غشت" to 8, "أغسطس" to 8, "شتنبر" to 9, "سبتمبر" to 9,
        "أكتوبر" to 10, "اكتوبر" to 10, "نونبر" to 11, "نوفمبر" to 11, "دجنبر" to 12, "ديسمبر" to 12
    )

    class Month(val month: YearMonth, val days: List<List<LocalTime>>)

    @Volatile private var rows: Map<Pair<String, LocalDate>, List<LocalTime>> = emptyMap()

    /** يتغيّر عند وصول بيانات جديدة كي تُعيد الشاشات الحساب. */
    var version by mutableIntStateOf(0)
        private set

    fun times(cityId: String, date: LocalDate): List<LocalTime>? = rows[cityId to date]

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("hespress_times", Context.MODE_PRIVATE)
    fun isEnabled(c: Context) = prefs(c).getBoolean("enabled", true)

    fun setEnabled(c: Context, on: Boolean) {
        prefs(c).edit().putBoolean("enabled", on).apply()
        load(c)
    }

    /** يقرأ المحفوظ (يعمل دون إنترنت). */
    fun load(c: Context) {
        val out = HashMap<Pair<String, LocalDate>, List<LocalTime>>()
        if (isEnabled(c)) for ((key, value) in prefs(c).all) {
            if ('|' !in key || value !is String) continue
            runCatching {
                val city = key.substringBefore('|')
                val month = YearMonth.parse(key.substringAfter('|'))
                value.split(';').forEachIndexed { i, line ->
                    out[city to month.atDay(i + 1)] = line.split(',').map { LocalTime.parse(it) }
                }
            }
        }
        if (out != rows) { rows = out; version++ }
    }

    private fun plain(html: String) = html.replace(Regex("<[^>]*>"), " ").replace("&nbsp;", " ")
        .replace(Regex("\\s+"), " ").trim()

    /** يُرجع null ما لم يكن الجدول كاملاً ومرتباً. */
    fun parse(html: String): Month? = runCatching {
        val head = Regex("مواقيت الصلاة اليوم[^0-9]{0,40}\\d{1,2} (\\S+) (\\d{4})").find(plain(html))!!
        val month = YearMonth.of(head.groupValues[2].toInt(), MONTHS.getValue(head.groupValues[1]))
        val cell = Regex("(?is)<t[dh][^>]*>(.*?)</t[dh]>")
        val time = Regex("\\d{1,2}:\\d{2}(:\\d{2})?")
        val days = Regex("(?is)<tr[^>]*>(.*?)</tr>").findAll(html).mapNotNull { tr ->
            val cells = cell.findAll(tr.groupValues[1]).map { plain(it.groupValues[1]) }.toList()
            val day = cells.firstOrNull()?.toIntOrNull()
            if (cells.size != 7 || day == null || !cells.drop(1).all { time.matches(it) }) null
            else day to cells.drop(1).map { s ->
                val (h, min) = s.split(':')
                LocalTime.of(h.toInt(), min.toInt())
            }
        }.toList()
        require(days.map { it.first } == (1..month.lengthOfMonth()).toList())
        require(days.all { d -> d.second.zipWithNext().all { (a, b) -> a < b } })
        Month(month, days.map { it.second })
    }.getOrNull()

    /** رفض الجدول إن ابتعد عن الحساب الفلكي (مدينة خاطئة أو فرق ساعة). */
    private fun plausible(m: Month, city: PrayerCity) = m.days.withIndex().all { (i, times) ->
        val calc = PrayerCalc.compute(m.month.atDay(i + 1), city, useOfficial = false).times
        times.indices.all { abs(ChronoUnit.MINUTES.between(calc[it].toLocalTime(), times[it])) <= 10 }
    }

    private fun currentCity(c: Context): PrayerCity {
        val p = PrayerPrefs(c)
        return (if (p.cityId == "custom") p.customCity() else PrayerCities.byId(p.cityId)) ?: PrayerCities.default
    }

    /** لا يتصل إن كان الشهر الحالي محفوظاً، إلا مع force. [done] على الخيط الرئيسي. */
    fun refresh(context: Context, force: Boolean = false, done: (String) -> Unit = {}) {
        val c = context.applicationContext
        load(c)
        if (!isEnabled(c)) return done("الجلب من هسبريس متوقف")
        val id = PrayerCalc.dataCityId(currentCity(c))
        val city = PrayerCities.byId(id)
        val slug = SLUGS[id]
        if (id == null || city == null || slug == null) return done("هذه المدينة غير متوفرة؛ يُستعمل الحساب المحلي")
        if (!force && times(id, MoroccoTime.today(city.zoneId)) != null) return done("الأوقات محفوظة")
        thread {
            val result = runCatching {
                val con = URL("https://www.hespress.com/priere/$slug").openConnection() as HttpURLConnection
                con.connectTimeout = 15000
                con.readTimeout = 15000
                con.setRequestProperty("User-Agent", "Misbaha/1.0 (Android prayer times)")
                val html = try {
                    require(con.responseCode == 200)
                    con.inputStream.bufferedReader().use { it.readText() }
                } finally {
                    con.disconnect()
                }
                val month = parse(html)
                if (month == null || !plausible(month, city)) "تعذّرت قراءة الجدول؛ يُستعمل الحساب المحلي"
                else {
                    prefs(c).edit().putString("$id|${month.month}", month.days.joinToString(";") { it.joinToString(",") }).apply()
                    "تم جلب أوقات ${city.ar} لشهر ${month.month}"
                }
            }.getOrDefault("لا يوجد اتصال بالموقع؛ يُستعمل المحفوظ أو الحساب المحلي")
            Handler(Looper.getMainLooper()).post {
                load(c)
                AdhanScheduler.reschedule(c)
                done(result)
            }
        }
    }
}
