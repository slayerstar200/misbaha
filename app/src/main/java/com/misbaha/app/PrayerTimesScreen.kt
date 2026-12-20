package com.misbaha.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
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

    /** يحفظ المدينة المختارة (من القائمة أو موقع الجهاز الآلي). */
    fun saveCity(city: PrayerCity) {
        val e = sp.edit()
        if (city.id == "custom") {
            e.putString("city", "custom")
                .putString("c_ar", city.ar).putString("c_fr", city.fr)
                .putString("c_lat", city.lat.toString()).putString("c_lng", city.lng.toString())
                .putString("c_zone", city.zoneId).putString("c_method", city.method.name)
        } else {
            e.putString("city", city.id)
        }
        e.apply()
    }

    fun customCity(): PrayerCity? = try {
        val lat = sp.getString("c_lat", null)?.toDouble()
        val lng = sp.getString("c_lng", null)?.toDouble()
        val zone = sp.getString("c_zone", null)
        if (lat == null || lng == null || zone == null) null
        else PrayerCity(
            "custom",
            sp.getString("c_ar", "") ?: "",
            sp.getString("c_fr", "") ?: "",
            lat, lng, zone,
            PrayerMethod.valueOf(sp.getString("c_method", "MOROCCO") ?: "MOROCCO")
        )
    } catch (e: Exception) {
        null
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

    val city = (if (cityId == "custom") prefs.customCity() else PrayerCities.byId(cityId))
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
        if (showCities) {
            PtCitySetup(
                ar = ar,
                current = city,
                onBack = { showCities = false },
                onSave = { c ->
                    prefs.saveCity(c)
                    cityId = c.id
                    showCities = false
                }
            )
        } else BoxWithConstraints(Modifier.fillMaxSize().background(PtBg)) {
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
                        "المواقيت محسوبة محلياً على الجهاز لمدينة ${city.ar} بطريقة وزارة الأوقاف والشؤون الإسلامية بالمغرب (الفجر 19° والعشاء 17°)، وقد تختلف دقيقة عن التقويم الرسمي. التاريخ الهجري قد يختلف بيوماً عن إعلان الوزارة، ويمكن تصحيحه من الإعدادات.",
                        "Horaires calculés localement pour ${city.fr} selon la méthode du ministère marocain des Habous (Fajr 19°, Isha 17°). Ils peuvent différer d'une minute du calendrier officiel. La date hégirienne peut différer d'un jour de l'annonce du ministère ; réglable dans les paramètres."
                    ),
                    fontSize = 11.sp,
                    color = PtGray,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
                )
            }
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

/** شاشة «تغيير المدينة الحالية»: تحديد آلي بالموقع أو يدوي من القائمة، ثم حفظ. */
@Composable
private fun PtCitySetup(
    ar: Boolean,
    current: PrayerCity,
    onBack: () -> Unit,
    onSave: (PrayerCity) -> Unit
) {
    val context = LocalContext.current
    var pending by remember { mutableStateOf<PrayerCity?>(null) }
    var manual by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }

    fun tr(a: String, f: String) = if (ar) a else f

    // 0 = لا شيء، 1 = زر فتح إعدادات التطبيق، 2 = زر فتح إعدادات الموقع
    var fixKind by remember { mutableStateOf(0) }

    fun locate() {
        busy = true
        status = null
        fixKind = 0
        PrayerLocator.fetch(context) { loc ->
            busy = false
            if (loc == null) {
                status = tr(
                    "تعذّر الحصول على موقعك. تأكد أن الموقع مفعّل وأنك لست داخل مبنى مغلق، ثم أعد المحاولة أو اختر مدينتك يدوياً.",
                    "Position introuvable. Vérifiez que la localisation est activée, puis réessayez ou choisissez la ville manuellement."
                )
            } else {
                pending = PrayerLocator.toCity(
                    loc,
                    "موقعي الحالي (${String.format(Locale.US, "%.2f, %.2f", loc.latitude, loc.longitude)})",
                    "Ma position (${String.format(Locale.US, "%.2f, %.2f", loc.latitude, loc.longitude)})"
                )
                manual = false
            }
        }
    }

    // بعد منح الإذن: نتأكد أن خدمة الموقع مفعّلة ثم نبدأ
    fun proceedWithLocation() {
        if (!PrayerLocator.isLocationEnabled(context)) {
            status = tr(
                "خدمة الموقع (GPS) مغلقة في هاتفك. فعّلها ثم اضغط «تحديد آلي» من جديد.",
                "La localisation du téléphone est désactivée. Activez-la puis réessayez."
            )
            fixKind = 2
        } else {
            locate()
        }
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.any { it } || PrayerLocator.hasPermission(context)) {
            proceedWithLocation()
        } else {
            status = tr(
                "تم رفض إذن الموقع. فعّله من إعدادات التطبيق ثم أعد المحاولة، أو اختر مدينتك يدوياً.",
                "Autorisation de localisation refusée. Activez-la dans les réglages de l'app ou choisissez la ville manuellement."
            )
            fixKind = 1
        }
    }

    fun startAuto() {
        status = null
        fixKind = 0
        when {
            !PrayerLocator.isDeclaredInManifest(context) -> status = tr(
                "إذن الموقع غير مضاف في ملف AndroidManifest.xml. أضف السطر: <uses-permission android:name=\"android.permission.ACCESS_COARSE_LOCATION\" /> داخل <manifest> ثم أعد بناء التطبيق.",
                "La permission de localisation n'est pas déclarée dans AndroidManifest.xml. Ajoutez <uses-permission android:name=\"android.permission.ACCESS_COARSE_LOCATION\" /> dans <manifest> puis reconstruisez l'app."
            )
            PrayerLocator.hasPermission(context) -> proceedWithLocation()
            else -> launcher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        }
    }

    fun openSettings(kind: Int) {
        try {
            val intent = if (kind == 1) {
                Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
            } else {
                Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS)
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
        }
    }

    val shown = pending ?: current

    Column(Modifier.fillMaxSize().background(PtBg)) {
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = tr("تغيير المدينة الحالية", "Changer la ville actuelle"),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = PtText,
                    modifier = Modifier.weight(1f)
                )
                PtArrow(if (ar) "›" else "‹", onBack)
            }
            Text(
                text = tr(
                    "يؤثر تغيير مدينتك على أوقات الصلاة والتواريخ بناءً على موقعك الجغرافي.",
                    "Changer de ville modifie les horaires de prière et les dates selon votre position."
                ),
                fontSize = 14.sp,
                color = PtGray
            )

            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(PtCard)
                    .border(2.dp, PtBorder, RoundedCornerShape(24.dp))
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("📍", fontSize = 56.sp)
                Text(
                    text = if (pending == null) tr("الرجاء تحديد مدينتك الحالية", "Veuillez choisir votre ville")
                    else tr("المدينة المختارة", "Ville choisie"),
                    fontSize = 16.sp,
                    color = PtGray,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (ar) shown.ar else shown.fr,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = PtPrimary,
                    textAlign = TextAlign.Center
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PtButton(
                        text = if (busy) tr("جارٍ التحديد…", "Localisation…") else tr("تحديد آلي", "Automatique"),
                        filled = true,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (!busy) startAuto()
                    }
                    PtButton(
                        text = tr("تحديد يدوي", "Manuel"),
                        filled = false,
                        modifier = Modifier.weight(1f)
                    ) { manual = !manual }
                }
                status?.let {
                    Text(it, fontSize = 12.sp, color = Color(0xFFB3261E), textAlign = TextAlign.Center)
                }
                if (fixKind != 0) {
                    PtButton(
                        text = if (fixKind == 1) tr("فتح إعدادات التطبيق", "Ouvrir les réglages de l'app")
                        else tr("فتح إعدادات الموقع", "Ouvrir les réglages de localisation"),
                        filled = false,
                        modifier = Modifier.fillMaxWidth()
                    ) { openSettings(fixKind) }
                }
            }

            if (manual) {
                var query by remember { mutableStateOf("") }
                androidx.compose.material3.OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = PtText, fontSize = 16.sp),
                    placeholder = {
                        Text(tr("ابحث عن مدينتك…", "Rechercher votre ville…"), color = PtGray, fontSize = 15.sp)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                val q = query.trim().lowercase()
                val visible = PrayerCities.all.filter {
                    q.isEmpty() || it.ar.contains(q) || it.fr.lowercase().contains(q)
                }
                if (visible.isEmpty()) {
                    Text(
                        tr("لا توجد مدينة بهذا الاسم.", "Aucune ville trouvée."),
                        fontSize = 14.sp, color = PtGray
                    )
                }
                // المدن مجمّعة حسب الجهة
                for ((regAr, regFr) in PrayerCities.regions) {
                    val inRegion = visible.filter { it.regionAr == regAr }
                    if (inRegion.isEmpty()) continue
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(PtCard)
                            .border(2.dp, PtBorder, RoundedCornerShape(20.dp))
                    ) {
                        Text(
                            text = if (ar) regAr else regFr,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = PtPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(PtSoft)
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                        inRegion.forEachIndexed { k, c ->
                            val on = pending?.id == c.id
                            Text(
                                text = if (ar) c.ar else c.fr,
                                fontSize = 16.sp,
                                fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                                color = if (on) PtPrimary else PtText,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (on) PtSoft else Color.Transparent)
                                    .clickable { pending = c }
                                    .padding(horizontal = 16.dp, vertical = 13.dp)
                            )
                            if (k < inRegion.lastIndex) PtHLine()
                        }
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().padding(16.dp)) {
            PtButton(
                text = tr("حفظ", "Enregistrer"),
                filled = pending != null,
                modifier = Modifier.fillMaxWidth()
            ) { pending?.let(onSave) }
        }
    }
}

@Composable
private fun PtButton(text: String, filled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .height(54.dp)
            .clip(shape)
            .background(if (filled) PtPrimary else PtCard)
            .border(1.5.dp, if (filled) PtPrimary else PtBorder, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = if (filled) Color.White else PtPrimary,
            maxLines = 1
        )
    }
}
