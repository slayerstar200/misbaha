package com.misbaha.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.State
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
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
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import android.app.Activity
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.util.Locale
import java.util.TimeZone

/**
 * تفضيلات هذه الشاشة فقط (المدينة). اللغة صارت من الإعدادات. ملف SharedPreferences مستقل،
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
private val PtBg: Color get() = AppTheme.colors.background
private val PtCard: Color get() = AppTheme.colors.card
private val PtBorder: Color get() = AppTheme.colors.border
private val PtPrimary: Color get() = AppTheme.colors.accent
private val PtSoft: Color get() = AppTheme.colors.soft
private val PtText: Color get() = AppTheme.colors.text
private val PtGray: Color get() = AppTheme.colors.textMuted
private val PtPrimaryDark: Color get() = AppTheme.colors.accentStrong
private val PtTile: Color get() = AppTheme.colors.cardAlt

private val PtNamesAr = listOf("الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء")
private val PtNamesFr = listOf("Fajr", "Shurooq", "Dhuhr", "Asr", "Maghrib", "Isha")

/** ساعة المدينة: تُحدَّث عند بداية كل ثانية تماماً (للعدّاد التنازلي). */
@Composable
private fun rememberNow(zone: ZoneId): State<ZonedDateTime> {
    val state = remember(zone) { mutableStateOf(ZonedDateTime.now(zone)) }
    LaunchedEffect(zone) {
        while (true) {
            val n = ZonedDateTime.now(zone)
            state.value = n
            delay(1000L - n.nano / 1_000_000L)
        }
    }
    return state
}

/** اسم المدينة للعرض: الأسماء القديمة المحفوظة كانت تحمل الإحداثيات بين قوسين، تُزال هنا. */
private val PtCoordSuffix = Regex("\\s*\\(\\s*-?\\d+(\\.\\d+)?\\s*,\\s*-?\\d+(\\.\\d+)?\\s*\\)\\s*$")

private fun ptName(city: PrayerCity, ar: Boolean): String {
    if (city.id != "custom") {
        // مدن القائمة كلها مغربية: "وجدة، المغرب" / "Oujda, Maroc"
        return if (ar) "${city.ar}، المغرب" else "${city.fr}, Maroc"
    }
    val raw = if (ar) city.ar else city.fr
    val clean = raw.replace(PtCoordSuffix, "").trim()
    return clean.ifEmpty { if (ar) "موقعي الحالي" else "Ma position" }
}

/** الإحداثيات المستعملة فعلاً في الحساب (خط العرض ثم الطول) بتنسيق مستقل ثابت الاتجاه. */
private fun ptCoords(city: PrayerCity): String = Fmt.coords(city.lat, city.lng)

@Composable
fun PrayerTimesScreen(hijriAdjust: Int) {
    val context = LocalContext.current
    val prefs = remember { PrayerPrefs(context) }
    // اللغة ونمط الأرقام ونظام الساعة تأتي من صفحة الإعدادات
    val lang = LocalAppLang.current
    val use24h = LocalUse24h.current
    val useArabicDigits = LocalArabicDigits.current
    var cityId by remember { mutableStateOf(prefs.cityId) }
    var showCities by remember { mutableStateOf(false) }
    var offset by rememberSaveable { mutableIntStateOf(0) }
    var showInfo by rememberSaveable { mutableStateOf(false) }
    // غير محفوظ عمداً: الصفحة تبدأ من الأعلى عند كل فتح، فتظهر بطاقة العدّاد كاملة
    val scroll = remember { ScrollState(0) }

    // خلفية هذه الصفحة فاتحة دائماً: أيقونات شريط الحالة داكنة هنا فقط، ثم تُستعاد عند الخروج
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val bars = window?.let { WindowCompat.getInsetsController(it, view) }
        val wasLight = bars?.isAppearanceLightStatusBars
        bars?.isAppearanceLightStatusBars = true
        onDispose { if (wasLight != null) bars?.isAppearanceLightStatusBars = wasLight }
    }

    // تُقرأ المدينة من التفضيلات عند تغيّرها فقط (لا كل ثانية)
    val city = remember(cityId, showCities) {
        (if (cityId == "custom") prefs.customCity() else PrayerCities.byId(cityId))
            ?: PrayerCities.guessFromTimeZone(TimeZone.getDefault().id)
    }
    val zone = remember(city.zoneId) { ZoneId.of(city.zoneId) }
    val ar = lang == AppLang.AR

    fun tr(a: String, f: String) = if (ar) a else f
    fun d(s: String) = Fmt.digits(s, useArabicDigits)

    val now by rememberNow(zone)

    val today: LocalDate = now.toLocalDate()
    val selected: LocalDate = today.plusDays(offset.toLong())
    val isToday = offset == 0

    // المواقيت تُعاد فقط عند تغيّر اليوم أو المدينة
    // التصحيح اليدوي يُطبَّق فوق الحساب الفلكي، ومنه تُشتق البطاقات والصلاة القادمة والعدّاد
    val adjust = remember { PrayerAdjustStore(context).load() }
    val todayDay = remember(today, city, adjust) { adjust.apply(PrayerCalc.compute(today, city)) }
    val tomorrowFajr = remember(today, city, adjust) { adjust.apply(PrayerCalc.compute(today.plusDays(1), city)).times[0] }
    val selectedDay = remember(selected, city, adjust) { adjust.apply(PrayerCalc.compute(selected, city)) }
    val adjusted = adjust.enabled && (adjust.allDays || adjust.day == selected.toEpochDay())

    val next = PrayerClock.next(now, todayDay.times, tomorrowFajr)
    val timer = PrayerClock.hms(next.remainingSeconds)

    // التاريخ الهجري والميلادي كلاهما مشتق من اليوم المعروض نفسه، فيتحرّكان معاً دائماً
    val hijri = HijrahDate.from(selected.plusDays(hijriAdjust.toLong()))
    val hDay = hijri.get(ChronoField.DAY_OF_MONTH)
    val hMonth = hijri.get(ChronoField.MONTH_OF_YEAR)
    val hYear = hijri.get(ChronoField.YEAR)
    val hMonthName = Fmt.title(Fmt.hijriMonth(hMonth, lang), lang)
    val dayName = Fmt.title(Fmt.weekday(selected.dayOfWeek.value, lang), lang)
    val gMonthName = Fmt.title(Fmt.gregMonth(selected.monthValue, lang), lang)

    val names = if (ar) PtNamesAr else PtNamesFr
    val countdownLabel = if (ar) {
        if (next.index == 1) "الوقت المتبقي للشروق" else "الوقت المتبقي لأذان ${names[next.index]}"
    } else {
        if (next.index == 1) "Temps restant avant le lever du soleil"
        else "Temps restant avant l'Adhan de ${names[next.index]}"
    }
    val nextLine = names[next.index] + "  ·  " +
        d(Fmt.time(next.time.hour, next.time.minute, use24h, lang)) +
        if (next.isTomorrow) "  ·  " + tr("غداً", "demain") else ""
    val cityName = ptName(city, ar)

    // لا نسمح لتكبير خط النظام بكسر الجدول
    val outer = LocalDensity.current
    CompositionLocalProvider(
        LocalLayoutDirection provides if (ar) LayoutDirection.Rtl else LayoutDirection.Ltr,
        LocalDensity provides Density(outer.density, outer.fontScale.coerceAtMost(1.3f))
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
        } else BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(PtBg, PtBg)))
        ) {
            val compact = maxWidth < 360.dp
            val pad = if (compact) 10.dp else 16.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scroll)
                    .padding(horizontal = pad, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // عمود بعرض أقصى: يبقى الجدول متناسقاً في الأجهزة اللوحية والشاشات العريضة
                Column(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // الموقع الحالي: عنصر صغير أعلى الصفحة (أيقونة + اسم المدينة + الإحداثيات)
                    PtLocationChip(
                        name = cityName,
                        coords = ptCoords(city),
                        description = tr("تغيير المدينة", "Changer de ville"),
                        onClick = { showCities = true }
                    )

                    // بطاقة العدّاد التنازلي للصلاة القادمة
                    val heroShape = RoundedCornerShape(26.dp)
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .shadow(
                                8.dp, heroShape,
                                ambientColor = PtPrimary.copy(alpha = 0.3f),
                                spotColor = PtPrimary.copy(alpha = 0.4f)
                            )
                            .clip(heroShape)
                            .background(Brush.linearGradient(listOf(AppTheme.colors.heroStart, AppTheme.colors.heroEnd)))
                            .padding(vertical = 12.dp, horizontal = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = countdownLabel,
                            fontSize = if (compact) 14.sp else 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.92f),
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        PtFitText(
                            text = d(timer),
                            baseSp = if (compact) 38f else 46f,
                            color = Color.White,
                            weight = FontWeight.Bold,
                            ltr = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = nextLine,
                            fontSize = if (compact) 14.sp else 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.92f),
                            textAlign = TextAlign.Center
                        )
                    }

                    // بطاقة التاريخ: أسطر أفقية، والسهمان على الجانبين
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .shadow(2.dp, RoundedCornerShape(22.dp))
                            .clip(RoundedCornerShape(22.dp))
                            .background(PtCard)
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PtArrow(
                            pointsLeft = !ar,
                            description = tr("اليوم السابق", "Jour précédent")
                        ) { offset -= 1 }
                        val hijriLine = d(hDay.toString()) + " " + hMonthName + " " +
                            d(hYear.toString()) + tr(" هـ", " H")
                        val gregLine = d(selected.dayOfMonth.toString()) + " " + gMonthName + " " +
                            d(selected.year.toString()) + tr(" م", "")
                        Crossfade(
                            targetState = Triple(dayName, hijriLine, gregLine),
                            modifier = Modifier.weight(1f),
                            label = "date"
                        ) { (day, h, g) ->
                            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                PtFitText(day, if (compact) 22f else 26f, PtPrimary, FontWeight.Bold, Modifier.fillMaxWidth())
                                PtFitText(h, 16f, PtText, FontWeight.SemiBold, Modifier.fillMaxWidth())
                                PtFitText(g, 13f, PtGray, FontWeight.Medium, Modifier.fillMaxWidth())
                            }
                        }
                        PtArrow(
                            pointsLeft = ar,
                            description = tr("اليوم التالي", "Jour suivant")
                        ) { offset += 1 }
                    }

                    // المواقيت الستة: شبكة 3 × 2، ويبدأ الترتيب من اليمين في العربية
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (row in 0 until 2) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                for (col in 0 until 3) {
                                    val i = row * 3 + col
                                    val t = selectedDay.times[i]
                                    PtTimeCell(
                                        name = names[i],
                                        time = d(Fmt.clock(t.hour, t.minute, use24h)),
                                        suffix = if (use24h) null else Fmt.meridiem(t.hour, lang),
                                        highlighted = isToday && !next.isTomorrow && i == next.index,
                                        compact = compact,
                                        offsetText = if (adjusted && adjust.minutes[i] != 0) d(PrayerAdjust.label(adjust.minutes[i])) else null,
                                        modifier = Modifier.weight(1f)
                                    )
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

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr("حساب محلي وفق طريقة المغرب", "Calcul local, méthode du Maroc"),
                            fontSize = 12.sp,
                            color = PtGray,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        TextButton(onClick = { showInfo = true }) {
                            Text(tr("التفاصيل", "Détails"), fontSize = 12.sp, color = PtPrimaryDark)
                        }
                    }
                }
            }
            if (showInfo) {
                AlertDialog(
                    onDismissRequest = { showInfo = false },
                    containerColor = PtCard,
                    titleContentColor = PtText,
                    textContentColor = PtText,
                    title = { Text(tr("حول المواقيت", "À propos des horaires"), fontSize = 18.sp) },
                    text = {
                        Text(
                            tr(
                                "الفجر 19° والعشاء 17° (طريقة وزارة الأوقاف). قد تختلف المواقيت دقيقة عن التقويم الرسمي، والتاريخ الهجري يوماً واحداً، ويمكن تصحيحه من الإعدادات.",
                                "Fajr 19°, Isha 17° (ministère des Habous). Écart possible d'une minute avec le calendrier officiel et d'un jour pour la date hégirienne (réglable dans les paramètres)."
                            ),
                            fontSize = 14.sp
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = { showInfo = false }) {
                            Text(tr("حسناً", "OK"), color = PtPrimaryDark)
                        }
                    }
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
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .clip(CircleShape)
            .background(PtCard)
            .border(1.5.dp, PtBorder, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp)
    )
}

/** عنصر الموقع: صغير وأنيق. الاسم بخط أكبر والإحداثيات تحته بخط أصغر وباتجاه LTR ثابت. */
@Composable
private fun PtLocationChip(name: String, coords: String, description: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(PtCard)
            .border(1.5.dp, PtBorder, shape)
            .clickable(onClickLabel = description, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Default.LocationOn,
            contentDescription = null,
            tint = PtPrimary,
            modifier = Modifier.size(20.dp)
        )
        Column(Modifier.weight(1f, fill = false)) {
            Text(
                text = name,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = PtPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = coords,
                style = TextStyle(textDirection = TextDirection.Ltr, fontSize = 11.sp),
                color = PtGray,
                maxLines = 1
            )
        }
    }
}

/**
 * نص في سطر واحد يصغّر خطه تلقائياً ليناسب عرض الخلية فلا يُقتطع أبداً
 * (يُقدَّر عرض الحرف بـ 0.6 من حجم الخط، وهو تقدير متحفّظ للعربية والفرنسية والأرقام).
 * ltr = true للأوقات والأرقام: اتجاه ثابت من اليسار لليمين حتى داخل واجهة RTL.
 */
@Composable
private fun PtFitText(
    text: String,
    baseSp: Float,
    color: Color,
    weight: FontWeight,
    modifier: Modifier = Modifier,
    ltr: Boolean = false
) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val fit = maxWidth.value / (text.length.coerceAtLeast(1) * 0.6f)
        val size = minOf(baseSp, fit).coerceAtLeast(10f)
        Text(
            text = text,
            style = TextStyle(
                fontSize = size.sp,
                fontWeight = weight,
                textDirection = if (ltr) TextDirection.Ltr else TextDirection.Content,
                fontFeatureSettings = "tnum"
            ),
            color = color,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.Center
        )
    }
}

/** سهم تنقّل مرسوم يدوياً: لا يتأثر بقلب الرموز ‹ › في الواجهات RTL. */
@Composable
private fun PtArrow(pointsLeft: Boolean, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(onClickLabel = description, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(20.dp)) {
            val w = size.width
            val h = size.height
            val tip = if (pointsLeft) w * 0.25f else w * 0.75f
            val tail = if (pointsLeft) w * 0.75f else w * 0.25f
            val stroke = 3.dp.toPx()
            drawLine(PtPrimary, Offset(tail, h * 0.1f), Offset(tip, h * 0.5f), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(PtPrimary, Offset(tail, h * 0.9f), Offset(tip, h * 0.5f), strokeWidth = stroke, cap = StrokeCap.Round)
        }
    }
}

/** خلية صلاة واحدة: الاسم ثم الوقت HH:mm كاملاً (ثم ص/م أو AM/PM في نظام 12 ساعة). */
@Composable
private fun PtTimeCell(
    name: String,
    time: String,
    suffix: String?,
    highlighted: Boolean,
    compact: Boolean,
    offsetText: String?,
    modifier: Modifier
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .shadow(if (highlighted) 4.dp else 1.dp, shape)
            .clip(shape)
            .background(if (highlighted) PtSoft else PtCard)
            .border(1.5.dp, if (highlighted) PtPrimary else Color.Transparent, shape)
            .heightIn(min = 68.dp)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        PtFitText(
            text = name,
            baseSp = if (compact) 12f else 14f,
            color = if (highlighted) PtPrimaryDark else PtGray,
            weight = FontWeight.SemiBold,
            modifier = Modifier.fillMaxWidth()
        )
        PtFitText(
            text = time,
            baseSp = if (compact) 19f else 22f,
            color = if (highlighted) PtPrimaryDark else PtText,
            weight = FontWeight.Bold,
            ltr = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (suffix != null) Text(text = suffix, fontSize = 11.sp, color = PtGray)
        if (offsetText != null) Text(
            text = offsetText,
            style = TextStyle(textDirection = TextDirection.Ltr, fontSize = 11.sp),
            color = PtPrimaryDark
        )
    }
}

@Composable
private fun PtHLine() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(PtSoft))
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
            if (loc == null || !PrayerPlace.isValid(loc.latitude, loc.longitude)) {
                status = tr(
                    "تعذّر الحصول على موقعك. تأكد أن الموقع مفعّل وأنك لست داخل مبنى مغلق، ثم أعد المحاولة أو اختر مدينتك يدوياً.",
                    "Position introuvable. Vérifiez que la localisation est activée, puis réessayez ou choisissez la ville manuellement."
                )
            } else {
                // الاسم = أقرب مدينة معروفة؛ الإحداثيات تُعرض منفصلة بنص LTR (الإشارة السالبة تنقلب في RTL)
                val place = PrayerPlace.label(loc.latitude, loc.longitude)
                pending = PrayerLocator.toCity(loc, place.ar, place.fr)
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
                PtArrow(pointsLeft = !ar, description = tr("رجوع", "Retour"), onClick = onBack)
                Text(
                    text = tr("تغيير المدينة الحالية", "Changer la ville actuelle"),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = PtText,
                    modifier = Modifier.weight(1f)
                )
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
                    text = ptName(shown, ar),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = PtPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = ptCoords(shown),
                    style = TextStyle(textDirection = TextDirection.Ltr, fontSize = 13.sp),
                    color = PtGray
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
                    Text(it, fontSize = 12.sp, color = AppTheme.colors.danger, textAlign = TextAlign.Center)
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
            color = if (filled) AppTheme.colors.onAccent else PtPrimary,
            maxLines = 1
        )
    }
}
