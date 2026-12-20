package com.misbaha.app

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.chrono.HijrahDate
import java.time.format.TextStyle
import java.time.temporal.ChronoField
import java.util.Locale
import java.util.TimeZone

/**
 * تفضيلات هذه الشاشة فقط (المدينة واللغة). ملف SharedPreferences مستقل،
 * فلا يمسّ نظام التخزين الحالي للتطبيق ولا يتأثر بـ wipeAll().
 */
class PrayerPrefs(context: Context) {
    private val sp = context.applicationContext
        .getSharedPreferences("prayer_screen_prefs", Context.MODE_PRIVATE)

    var cityId: String?
        get() = sp.getString("city", null)
        set(value) {
            sp.edit().putString("city", value).apply()
        }

    var lang: String
        get() = sp.getString("lang", "ar") ?: "ar"
        set(value) {
            sp.edit().putString("lang", value).apply()
        }
}

// ألوان الواجهة (أبيض / بنفسجي / رمادي) كما في الصورة المرجعية
private val PtBg = Color(0xFFECEBFF)
private val PtCard = Color(0xFFFFFFFF)
private val PtBorder = Color(0xFFC9CAF8)
private val PtPrimary = Color(0xFF5B5FEF)
private val PtSoft = Color(0xFFE8E9FF)
private val PtArrow = Color(0xFF9A9CF5)
private val PtText = Color(0xFF1F2430)
private val PtGray = Color(0xFF6B7280)

private val PtHijriAr = listOf(
    "محرّم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
    "رجب", "شعبان", "رمضان", "شوّال", "ذو القعدة", "ذو الحجة"
)
private val PtHijriFr = listOf(
    "Mouharram", "Safar", "Rabi' al-awwal", "Rabi' ath-thani", "Joumada al-oula",
    "Joumada ath-thania", "Rajab", "Chaabane", "Ramadan", "Chawwal",
    "Dhou al-qi'da", "Dhou al-hijja"
)
private val PtNamesAr = listOf("الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء")
private val PtNamesFr = listOf("Fajr", "Shurooq", "Dhuhr", "Asr", "Maghrib", "Isha")

private fun ptDigits(s: String, arabic: Boolean): String =
    if (!arabic) s else buildString {
        for (c in s) append(if (c in '0'..'9') '٠' + (c - '0') else c)
    }

private fun ptCap(s: String): String = s.replaceFirstChar { it.uppercase() }

@Composable
fun PrayerTimesScreen(hijriAdjust: Int, arabicDigits: Boolean) {
    val context = LocalContext.current
    val prefs = remember { PrayerPrefs(context) }
    var lang by remember { mutableStateOf(prefs.lang) }
    var cityId by remember { mutableStateOf(prefs.cityId) }
    var showCities by remember { mutableStateOf(false) }
    var offset by rememberSaveable { mutableIntStateOf(0) }

    val city = PrayerCities.byId(cityId)
        ?: PrayerCities.guessFromTimeZone(TimeZone.getDefault().id)
    val zone = remember(city) { ZoneId.of(city.zoneId) }
    val ar = lang == "ar"
    val useArabicDigits = ar && arabicDigits
    val locale = if (ar) Locale("ar") else Locale.FRENCH

    fun tr(a: String, f: String) = if (ar) a else f
    fun d(s: String) = ptDigits(s, useArabicDigits)

    // ساعة تُحدَّث كل ثانية (متزامنة مع بداية الثانية)
    var now by remember(zone) { mutableStateOf(ZonedDateTime.now(zone)) }
    LaunchedEffect(zone) {
        while (true) {
            now = ZonedDateTime.now(zone)
            delay(1000L - System.currentTimeMillis() % 1000L)
        }
    }

    val today: LocalDate = now.toLocalDate()
    val selected: LocalDate = today.plusDays(offset.toLong())
    val isToday = offset == 0

    // المواقيت تُعاد فقط عند تغيّر اليوم أو المدينة
    val todayDay = remember(today, city) { PrayerCalc.compute(today, city) }
    val tomorrowFajr = remember(today, city) { PrayerCalc.compute(today.plusDays(1), city).times[0] }
    val selectedDay = remember(selected, city) { PrayerCalc.compute(selected, city) }

    val nextIdxToday = todayDay.times.indexOfFirst { it.isAfter(now) }
    val nextIdx = if (nextIdxToday >= 0) nextIdxToday else 0
    val nextTime = if (nextIdxToday >= 0) todayDay.times[nextIdxToday] else tomorrowFajr
    val remaining = Duration.between(now, nextTime).seconds.coerceAtLeast(0L)
    val timer = String.format(
        Locale.US, "%02d:%02d:%02d",
        remaining / 3600, (remaining % 3600) / 60, remaining % 60
    )

    val hijri = HijrahDate.from(selected.plusDays(hijriAdjust.toLong()))
    val hDay = hijri.get(ChronoField.DAY_OF_MONTH)
    val hMonth = hijri.get(ChronoField.MONTH_OF_YEAR)
    val hYear = hijri.get(ChronoField.YEAR)
    val hMonthName = (if (ar) PtHijriAr else PtHijriFr)[hMonth - 1]
    val dayName = selected.dayOfWeek.getDisplayName(TextStyle.FULL, locale).let { if (ar) it else ptCap(it) }
    val gMonthName = selected.month.getDisplayName(TextStyle.FULL, locale).let { if (ar) it else ptCap(it) }

    val names = if (ar) PtNamesAr else PtNamesFr
    val countdownLabel = if (ar) {
        when (nextIdx) {
            1 -> "الوقت المتبقي للشروق"
            else -> "الوقت المتبقي لأذان ${names[nextIdx]}"
        }
    } else {
        when (nextIdx) {
            1 -> "Temps restant avant le lever du soleil"
            else -> "Temps restant avant l'Adhan de ${names[nextIdx]}"
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (ar) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().background(PtBg)) {
            val compact = maxWidth < 360.dp
            val big = if (compact) 44.sp else 56.sp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = if (compact) 10.dp else 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // الشريط العلوي: المدينة + اللغة
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PtChip(
                        text = "📍 " + (if (ar) city.ar else city.fr),
                        onClick = { showCities = true },
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(8.dp))
                    PtChip(
                        text = if (ar) "FR" else "عربي",
                        onClick = {
                            lang = if (ar) "fr" else "ar"
                            prefs.lang = lang
                        }
                    )
                }

                // البطاقة الرئيسية
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(PtCard)
                        .padding(if (compact) 8.dp else 12.dp)
                ) {
                    val frame = RoundedCornerShape(20.dp)
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(frame)
                            .border(2.dp, PtBorder, frame)
                    ) {
                        // 1) السنة الهجرية | اليوم | السنة الميلادية
                        Row(Modifier.fillMaxWidth().height(if (compact) 78.dp else 90.dp)) {
                            PtYearCell(d(hYear.toString()), compact)
                            PtVLine()
                            Box(
                                Modifier.weight(1f).fillMaxHeight().padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = dayName,
                                    fontSize = if (compact) 30.sp else 38.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PtPrimary,
                                    maxLines = 1,
                                    textAlign = TextAlign.Center
                                )
                            }
                            PtVLine()
                            PtYearCell(d(selected.year.toString()), compact)
                        }
                        PtHLine()

                        // 2) اسم الشهر الهجري | الميلادي
                        Row(Modifier.fillMaxWidth().height(48.dp)) {
                            PtMonthCell(hMonthName, Modifier.weight(1f))
                            PtVLine()
                            PtMonthCell(gMonthName, Modifier.weight(1f))
                        }
                        PtHLine()

                        // 3) رقم اليوم مع أسهم التنقل
                        val prevGlyph = if (ar) "›" else "‹"
                        val nextGlyph = if (ar) "‹" else "›"
                        Row(Modifier.fillMaxWidth().height(if (compact) 76.dp else 88.dp)) {
                            Row(
                                Modifier.weight(1f).fillMaxHeight(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PtArrow(prevGlyph) { offset -= 1 }
                                PtBigNumber(d(hDay.toString()), big, Modifier.weight(1f))
                                Spacer(Modifier.width(48.dp))
                            }
                            PtVLine()
                            Row(
                                Modifier.weight(1f).fillMaxHeight(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Spacer(Modifier.width(48.dp))
                                PtBigNumber(d(selected.dayOfMonth.toString()), big, Modifier.weight(1f))
                                PtArrow(nextGlyph) { offset += 1 }
                            }
                        }
                        PtHLine()

                        // 4) العدّاد التنازلي
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .background(PtSoft)
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = countdownLabel,
                                fontSize = if (compact) 15.sp else 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = PtPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = d(timer),
                                fontSize = if (compact) 26.sp else 32.sp,
                                fontWeight = FontWeight.Bold,
                                color = PtPrimary,
                                textAlign = TextAlign.Center
                            )
                        }
                        PtHLine()

                        // 5) شريط المواقيت الستة
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            selectedDay.times.forEachIndexed { i, t ->
                                val hl = isToday && i == nextIdx
                                val shape = RoundedCornerShape(14.dp)
                                val h12 = (t.hour % 12).let { if (it == 0) 12 else it }
                                val suffix = if (t.hour < 12) tr("ص", "AM") else tr("م", "PM")
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .then(
                                            if (hl) Modifier
                                                .background(PtSoft, shape)
                                                .border(1.5.dp, PtBorder, shape)
                                            else Modifier
                                        )
                                        .padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = names[i],
                                        fontSize = if (compact) 11.sp else 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (hl) PtText else PtGray,
                                        maxLines = 1
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = d(String.format(Locale.US, "%d:%02d", h12, t.minute)),
                                        fontSize = if (compact) 16.sp else 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (hl) PtPrimary else PtGray,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = suffix,
                                        fontSize = 10.sp,
                                        color = PtGray
                                    )
                                }
                            }
                        }
                    }
                }

                if (!isToday) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        PtChip(
                            text = tr("العودة إلى اليوم", "Revenir à aujourd'hui"),
                            onClick = { offset = 0 }
                        )
                    }
                }

                Text(
                    text = tr(
                        "المواقيت محسوبة محلياً على الجهاز حسب مدينة ${city.ar}، وقد تختلف دقيقة أو دقيقتين عن التقويم الرسمي لمسجدك. التاريخ الهجري يتبع تقويم أم القرى مع تصحيح الإعدادات.",
                        "Horaires calculés localement pour ${city.fr}. Ils peuvent différer d'une à deux minutes du calendrier officiel de votre mosquée. La date hégirienne suit le calendrier Oumm al-Qura avec le réglage de l'application."
                    ),
                    fontSize = 11.sp,
                    color = PtGray,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
                )
            }
        }

        if (showCities) {
            AlertDialog(
                onDismissRequest = { showCities = false },
                confirmButton = {
                    TextButton(onClick = { showCities = false }) { Text(tr("إغلاق", "Fermer")) }
                },
                title = { Text(tr("اختر المدينة", "Choisir la ville")) },
                text = {
                    LazyColumn(Modifier.heightIn(max = 380.dp)) {
                        items(PrayerCities.all) { c ->
                            Text(
                                text = if (ar) c.ar else c.fr,
                                fontSize = 16.sp,
                                fontWeight = if (c.id == city.id) FontWeight.Bold else FontWeight.Normal,
                                color = if (c.id == city.id) PtPrimary else Color.Unspecified,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        cityId = c.id
                                        prefs.cityId = c.id
                                        showCities = false
                                    }
                                    .padding(vertical = 12.dp, horizontal = 4.dp)
                            )
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun PtChip(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        text = text,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = PtPrimary,
        maxLines = 1,
        modifier = modifier
            .clip(CircleShape)
            .background(PtCard)
            .border(1.5.dp, PtBorder, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp)
    )
}

@Composable
private fun PtYearCell(text: String, compact: Boolean) {
    Box(
        Modifier.width(if (compact) 56.dp else 66.dp).fillMaxHeight(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = if (compact) 22.sp else 26.sp,
            fontWeight = FontWeight.Bold,
            color = PtText,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.wrapContentSize(unbounded = true).rotate(90f)
        )
    }
}

@Composable
private fun PtMonthCell(text: String, modifier: Modifier) {
    Box(modifier.fillMaxHeight().padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
        Text(
            text = text,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = PtText,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun PtBigNumber(text: String, size: androidx.compose.ui.unit.TextUnit, modifier: Modifier) {
    Box(modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
        Text(
            text = text,
            fontSize = size,
            fontWeight = FontWeight.ExtraBold,
            color = PtPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun PtArrow(glyph: String, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(glyph, fontSize = 38.sp, color = PtArrow)
    }
}

@Composable
private fun PtVLine() {
    Box(Modifier.width(2.dp).fillMaxHeight().background(PtBorder))
}

@Composable
private fun PtHLine() {
    Box(Modifier.fillMaxWidth().height(2.dp).background(PtBorder))
}
