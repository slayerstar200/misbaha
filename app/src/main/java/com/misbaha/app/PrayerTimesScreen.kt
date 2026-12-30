package com.misbaha.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.State
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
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
import java.time.ZoneOffset
import java.time.ZonedDateTime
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
                .putString("c_ar", city.ar)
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
            lat, lng, zone,
            PrayerMethod.valueOf(sp.getString("c_method", "MOROCCO") ?: "MOROCCO")
        )
    } catch (e: Exception) {
        null
    }
}

// اختصارات لألوان الثيم النشط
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

internal fun ptName(city: PrayerCity): String {
    if (city.id != "custom") return "${city.ar}، المغرب"
    return city.ar.replace(PtCoordSuffix, "").trim().ifEmpty { "موقعي الحالي" }
}

/** الإحداثيات المستعملة فعلاً في الحساب (خط العرض ثم الطول) بتنسيق مستقل ثابت الاتجاه. */

/** الإحداثيات للاستخدام داخل نافذة اختيار الموقع فقط، لا في الصفحة الرئيسية. */
private fun ptCoords(city: PrayerCity): String = Fmt.coords(city.lat, city.lng)

// الأحد = 0 … السبت = 6
private val PtDayImages = intArrayOf(
    R.drawable.day_sun, R.drawable.day_mon, R.drawable.day_tue, R.drawable.day_wed,
    R.drawable.day_thu, R.drawable.day_fri, R.drawable.day_sat
)

@Composable
fun PrayerTimesScreen(hijriAdjust: Int) {
    val context = LocalContext.current
    val prefs = remember { PrayerPrefs(context) }
    // اللغة ونمط الأرقام ونظام الساعة تأتي من صفحة الإعدادات
    val use24h = LocalUse24h.current
    var cityId by remember { mutableStateOf(prefs.cityId) }
    var showCities by rememberSaveable { mutableStateOf(false) }
    androidx.activity.compose.BackHandler(enabled = showCities) { showCities = false }
    var offset by rememberSaveable { mutableIntStateOf(0) }
    var showInfo by rememberSaveable { mutableStateOf(false) }
    // غير محفوظ عمداً: الصفحة تبدأ من الأعلى عند كل فتح، فتظهر بطاقة العدّاد كاملة
    val scroll = remember { ScrollState(0) }

    // تُقرأ المدينة من التفضيلات عند تغيّرها فقط (لا كل ثانية)
    val city = remember(cityId, showCities) {
        (if (cityId == "custom") prefs.customCity() else PrayerCities.byId(cityId))
            ?: PrayerCities.guessFromTimeZone(TimeZone.getDefault().id)
    }
    val zone = remember(city.zoneId) { MoroccoTime.zone(city.zoneId, LocalDate.now(ZoneOffset.UTC)) }


    val now by rememberNow(zone)

    val today: LocalDate = now.toLocalDate()
    val selected: LocalDate = today.plusDays(offset.toLong())
    val isToday = offset == 0

    // المواقيت تُعاد فقط عند تغيّر اليوم أو المدينة
    // التصحيح اليدوي يُطبَّق فوق الحساب الفلكي، ومنه تُشتق البطاقات والصلاة القادمة والعدّاد
    val adjust = remember { PrayerAdjustStore(context).load() }
    val webContext = LocalContext.current
    LaunchedEffect(city.id) {
        HabousPrayerTimesService.refresh(webContext)
        HespressData.refresh(webContext)
    }
    val habousVersion = HabousPrayerTimesService.version
    val todayDay = remember(today, city, adjust, HespressData.version, habousVersion) { adjust.apply(PrayerCalc.compute(today, city)) }
    val tomorrowFajr = remember(today, city, adjust, HespressData.version, habousVersion) { adjust.apply(PrayerCalc.compute(today.plusDays(1), city)).times[0] }
    val selectedDay = remember(selected, city, adjust, HespressData.version, habousVersion) { adjust.apply(PrayerCalc.compute(selected, city)) }

    val next = PrayerClock.next(now, todayDay.times, tomorrowFajr)
    val timer = PrayerClock.hms(next.remainingSeconds)

    // التاريخ الهجري والميلادي كلاهما مشتق من اليوم المعروض نفسه، فيتحرّكان معاً دائماً
    val hijri = MoroccoHijri.from(selected.plusDays(hijriAdjust.toLong()))
    val hDay = hijri.day
    val hMonth = hijri.month
    val hYear = hijri.year
    val hMonthName = Fmt.hijriMonth(hMonth)
    val dayName = Fmt.weekday(selected.dayOfWeek.value)
    val gMonthName = Fmt.gregMonth(selected.monthValue)

    val names = PtNamesAr
    val countdownLabel = if (next.index == 1) "باقي للشروق" else "باقي لأذان ${names[next.index]}"
    val nextLine = names[next.index] + "  ·  " +
        Fmt.time(next.time.hour, next.time.minute, use24h) +
        if (next.isTomorrow) "  ·  " + "غداً" else ""
    val cityName = ptName(city)

    // لا نسمح لتكبير خط النظام بكسر الجدول
    val outer = LocalDensity.current
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalDensity provides Density(outer.density, outer.fontScale.coerceAtMost(1.3f))
    ) {
        if (showCities) {
            PtCitySetup(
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
                .background(AppTheme.colors.backgroundBrush)
        ) {
            val compact = maxWidth < 360.dp
            val pad = if (compact) 10.dp else 16.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scroll).padding(bottom = LocalBottomInset.current)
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
                    PtCityCard(name = cityName, onClick = { showCities = true })

                    PtRosnama {
                        // السنة الهجرية، اسم اليوم، السنة الميلادية (من اليمين)
                        PtRow(104) {
                            PtSideYear(hYear.toString())
                            PtVLine()
                            Box(Modifier.weight(1f).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
                                // صورة الخط تُلوَّن بلون الواجهة: بنفسجي في الفاتح وذهبي في الداكن
                                androidx.compose.foundation.Image(
                                    painter = androidx.compose.ui.res.painterResource(PtDayImages[selected.dayOfWeek.value % 7]),
                                    contentDescription = dayName,
                                    modifier = Modifier.fillMaxWidth().height(92.dp),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(PtPrimary)
                                )
                            }
                            PtVLine()
                            PtSideYear(selected.year.toString())
                        }
                        PtTableLine()
                        PtRow(48) {
                            PtFitText(hMonthName, 20f, PtText, FontWeight.Bold, Modifier.weight(1f))
                            PtVLine()
                            PtFitText(gMonthName, 20f, PtText, FontWeight.Bold, Modifier.weight(1f))
                        }
                        PtTableLine()
                        PtRow(76) {
                            PtArrow(pointsLeft = false, description = "اليوم السابق") { offset -= 1 }
                            PtFitText(hDay.toString(), 48f, PtPrimary, FontWeight.Bold, Modifier.weight(1f), ltr = true)
                            PtVLine()
                            PtFitText(selected.dayOfMonth.toString(), 48f, PtPrimary, FontWeight.Bold, Modifier.weight(1f), ltr = true)
                            PtArrow(pointsLeft = true, description = "اليوم التالي") { offset += 1 }
                        }
                        PtTableLine()
                        // العدّ التنازلي للصلاة القادمة
                        Column(
                            Modifier.fillMaxWidth()
                                .background(AppTheme.colors.heroStart)
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                PtFitText(countdownLabel, 18f, AppTheme.colors.onHero, FontWeight.Bold, Modifier.weight(1.8f))
                                PtFitText(timer, 22f, AppTheme.colors.countdown, FontWeight.Bold, Modifier.weight(1f), ltr = true)
                            }
                            if (next.isTomorrow || !isToday) Text(nextLine, fontSize = 12.sp, color = PtGray)
                        }
                        PtTableLine()
                        // المواقيت الستة في صف واحد
                        Row(Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            for (i in 0 until 6) {
                                val t = selectedDay.times[i]
                                PtTimeCell(
                                    name = names[i],
                                    time = Fmt.clock(t.hour, t.minute, use24h),
                                    suffix = if (use24h) null else Fmt.meridiem(t.hour),
                                    highlighted = isToday && !next.isTomorrow && i == next.index,
                                    compact = compact,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    if (!isToday) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            PtChip(
                                text = "العودة إلى اليوم",
                                onClick = { offset = 0 }
                            )
                        }
                    }

                    if (hMonth == 9) PtRamadanCard(selectedDay, hijri.official, use24h)

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (selectedDay.official) "المصدر: وزارة الأوقاف" else if (selectedDay.web) "مواقيت من موقع هسبريس" else "حساب محلي وفق طريقة المغرب",
                            fontSize = 12.sp,
                            color = PtGray,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        TextButton(onClick = { showInfo = true }) {
                            Text("التفاصيل", fontSize = 12.sp, color = PtPrimaryDark)
                        }
                    }
                    PtHabousStatus(city, selected, selectedDay, adjust, habousVersion)
                }
            }
            if (showInfo) {
                AlertDialog(
                    onDismissRequest = { showInfo = false },
                    containerColor = PtCard,
                    titleContentColor = PtText,
                    textContentColor = PtText,
                    title = { Text("حول المواقيت", fontSize = 18.sp) },
                    text = {
                        Text(
                            "تُعرض مواقيت وزارة الأوقاف عند توفرها، وإلا تُحسب محلياً (الفجر 19° والعشاء 17°) وقد تختلف بدقائق قليلة. التاريخ الهجري حسب إعلانات الوزارة، وما بعد آخر شهر معلن تقديري ويمكن تصحيحه من الإعدادات.",
                            fontSize = 14.sp
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = { showInfo = false }) {
                            Text("حسناً", color = PtPrimaryDark)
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

/** وضع رمضان: يظهر تلقائياً حين يكون اليوم المعروض من رمضان. */
@Composable
private fun PtRamadanCard(day: PrayerDay, hijriOfficial: Boolean, use24h: Boolean) {
    val times = RamadanTimes(day)
    PremiumCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("رمضان", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = PtPrimary)
            Text("الإمساك (الفجر): " + Fmt.time(times.imsak.hour, times.imsak.minute, use24h), fontSize = 16.sp, color = PtText)
            Text("الإفطار (المغرب): " + Fmt.time(times.iftar.hour, times.iftar.minute, use24h), fontSize = 16.sp, color = PtText)
            if (!day.official) Text("أوقات غير رسمية", fontSize = 12.sp, color = PtGray)
            if (!hijriOfficial) Text("تاريخ رمضان تقديري إلى حين إعلان الوزارة", fontSize = 12.sp, color = PtGray)
        }
    }
}

/** مصدر البيانات وتاريخ آخر تحديث وآخر خطأ. */
@Composable
private fun PtHabousStatus(city: PrayerCity, date: LocalDate, day: PrayerDay, adjust: PrayerAdjust, version: Int) {
    val context = LocalContext.current
    var busy by remember { mutableStateOf(false) }
    val id = PrayerCalc.dataCityId(city)
    val month = java.time.YearMonth.from(date)
    val downloaded = remember(id, date, version) { id != null && HabousStore.times(id, date) != null }
    val updated = remember(month, version) { HabousStore.updatedAt(month) }
    val error = remember(version) { HabousPrayerTimesService.lastError(context) }
    val adjusted = remember(city, date, day, adjust, version) {
        val plain = PrayerCalc.compute(date, city)
        plain.official && adjust.apply(plain).times != plain.times
    }
    val lines = buildList {
        if (downloaded && updated != null) {
            add(HabousStore.url(month))
            add("آخر تحديث: " + java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).format(java.util.Date(updated)))
        } else if (day.official) {
            add("بيانات رسمية مدمجة في التطبيق")
        } else if (id == null || id !in HabousStore.CITIES) {
            add("هذه المدينة ليست في قائمة الوزارة")
        } else {
            add("لا توجد بيانات رسمية محفوظة لهذا اليوم")
        }
        if (adjusted)
            add("تنبيه: الأوقات المعروضة تشمل تصحيحك اليدوي")
        if (error != null) add("تعذّر التحديث — $error")
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        lines.forEach { Text(it, fontSize = 11.sp, color = PtGray, textAlign = TextAlign.Center) }
        TextButton(enabled = !busy, onClick = {
            busy = true
            HabousPrayerTimesService.refresh(context, force = true) { busy = false }
        }) {
            Text(if (busy) "جارٍ التحديث…" else "تحديث من وزارة الأوقاف", fontSize = 12.sp, color = PtPrimaryDark)
        }
    }
}

/** بطاقة المدينة الحالية؛ الضغط يفتح اختيار المدينة. */
@Composable
private fun PtCityCard(name: String, onClick: () -> Unit) {
    PremiumCard(Modifier.fillMaxWidth(), onClick = onClick, onClickLabel = "تغيير المدينة") {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("مدينتك الحالية", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PtText)
            Text(name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = PtPrimary,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text("⋮", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = PtPrimary)
        }
    }
}

/** بطاقة الروزنامة: عنوان، جدول بإطار، وطبقتان أسفلها كأوراق التقويم. */
@Composable
private fun PtRosnama(content: @Composable ColumnScope.() -> Unit) {
    val frame = RoundedCornerShape(16.dp)
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        PremiumCard(Modifier.fillMaxWidth(), pattern = false, contentPadding = PaddingValues(8.dp)) {
            Text("الرضوان", color = PtPrimary, fontFamily = ThuluthFont, fontWeight = FontWeight.Normal,
                fontSize = 34.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 8.dp))
            Column(Modifier.fillMaxWidth().clip(frame).border(1.5.dp, PtBorder, frame), content = content)
        }
        for ((inset, alpha) in listOf(6 to 1f, 12 to 0.6f)) {
            Box(
                Modifier.fillMaxWidth().padding(horizontal = inset.dp).height(5.dp)
                    .clip(RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp))
                    .background(AppTheme.colors.stack.copy(alpha = alpha))
            )
        }
    }
}

@Composable
private fun PtRow(height: Int, content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().height(height.dp), verticalAlignment = Alignment.CenterVertically, content = content)
}

@Composable
private fun PtTableLine() {
    Box(Modifier.fillMaxWidth().height(1.5.dp).background(PtBorder))
}

@Composable
private fun PtVLine() {
    Box(Modifier.width(1.5.dp).fillMaxHeight().background(PtBorder))
}

/** السنة مكتوبة رأسياً على جانبي اسم اليوم. */
@Composable
private fun PtSideYear(year: String) {
    Box(Modifier.width(58.dp), contentAlignment = Alignment.Center) {
        Text(year, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = PtText,
            maxLines = 1, softWrap = false, modifier = Modifier.rotate(90f))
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
    ltr: Boolean = false,
    font: FontFamily = AppFont
) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val fit = maxWidth.value / (text.length.coerceAtLeast(1) * 0.6f)
        val size = minOf(baseSp, fit).coerceAtLeast(10f)
        Text(
            text = text,
            style = TextStyle(
                fontFamily = font,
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
        val arrow = if (AppTheme.colors.dark) PtText else AppTheme.colors.stack
        Canvas(Modifier.size(20.dp)) {
            val w = size.width
            val h = size.height
            val tip = if (pointsLeft) w * 0.25f else w * 0.75f
            val tail = if (pointsLeft) w * 0.75f else w * 0.25f
            val stroke = 3.dp.toPx()
            drawLine(arrow, Offset(tail, h * 0.1f), Offset(tip, h * 0.5f), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(arrow, Offset(tail, h * 0.9f), Offset(tip, h * 0.5f), strokeWidth = stroke, cap = StrokeCap.Round)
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
    modifier: Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier
            .clip(shape)
            .background(if (highlighted) PtSoft else Color.Transparent)
            .border(1.5.dp, if (highlighted) PtBorder else Color.Transparent, shape)
            .heightIn(min = 68.dp)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        PtFitText(
            text = name,
            baseSp = if (compact) 12f else 14f,
            color = if (highlighted) PtText else PtGray,
            weight = FontWeight.SemiBold,
            modifier = Modifier.fillMaxWidth()
        )
        PtFitText(
            text = time,
            baseSp = if (compact) 19f else 22f,
            color = if (highlighted) AppTheme.colors.time else PtText,
            weight = FontWeight.Bold,
            ltr = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (suffix != null) Text(text = suffix, fontSize = 11.sp, color = PtGray)
    }
}

@Composable
private fun PtHLine() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(PtSoft))
}

/** شاشة «تغيير المدينة الحالية»: تحديد آلي بالموقع أو يدوي من القائمة، ثم حفظ. */
@Composable
private fun PtCitySetup(
    current: PrayerCity,
    onBack: () -> Unit,
    onSave: (PrayerCity) -> Unit
) {
    val context = LocalContext.current
    var pending by remember { mutableStateOf<PrayerCity?>(null) }
    var manual by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }


    // 0 = لا شيء، 1 = زر فتح إعدادات التطبيق، 2 = زر فتح إعدادات الموقع
    var fixKind by remember { mutableStateOf(0) }

    fun locate() {
        busy = true
        status = null
        fixKind = 0
        PrayerLocator.fetch(context) { loc ->
            busy = false
            if (loc == null || !PrayerPlace.isValid(loc.latitude, loc.longitude)) {
                status = "تعذّر الحصول على موقعك. تأكد أن الموقع مفعّل وأنك لست داخل مبنى مغلق، ثم أعد المحاولة أو اختر مدينتك يدوياً."
            } else {
                // الاسم = أقرب مدينة معروفة؛ الإحداثيات تُعرض منفصلة بنص LTR (الإشارة السالبة تنقلب في RTL)
                val place = PrayerPlace.label(loc.latitude, loc.longitude)
                pending = PrayerLocator.toCity(loc, place.ar)
                manual = false
            }
        }
    }

    // بعد منح الإذن: نتأكد أن خدمة الموقع مفعّلة ثم نبدأ
    fun proceedWithLocation() {
        if (!PrayerLocator.isLocationEnabled(context)) {
            status = "خدمة الموقع (GPS) مغلقة في هاتفك. فعّلها ثم اضغط «تحديد آلي» من جديد."
            fixKind = 2
        } else {
            locate()
        }
    }

    var askWhy by remember { mutableStateOf(false) }
    var permTick by remember { mutableIntStateOf(0) }
    val resume = rememberResumeTick()
    val approxOnly = remember(resume, permTick) { PrayerLocator.hasPermission(context) && !PrayerLocator.hasFine(context) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        permTick++
        if (result.values.any { it } || PrayerLocator.hasPermission(context)) {
            proceedWithLocation()
        } else {
            status = "تم رفض إذن الموقع. فعّله من إعدادات التطبيق ثم أعد المحاولة، أو اختر مدينتك يدوياً."
            fixKind = 1
        }
    }

    fun startAuto() {
        status = null
        fixKind = 0
        when {
            !PrayerLocator.isDeclaredInManifest(context) -> status = "إذن الموقع غير مضاف في ملف AndroidManifest.xml. أضف السطر: <uses-permission android:name=\"android.permission.ACCESS_COARSE_LOCATION\" /> داخل <manifest> ثم أعد بناء التطبيق."
            PrayerLocator.hasFine(context) -> proceedWithLocation()
            else -> askWhy = true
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

    if (askWhy) androidx.compose.material3.AlertDialog(
        onDismissRequest = { askWhy = false },
        title = { Text("استخدام موقعك") },
        text = { Text("نحتاج موقعك الدقيق لحساب مواقيت الصلاة حسب مكانك، أثناء استخدام التطبيق فقط.") },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = {
                askWhy = false
                launcher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }) { Text("متابعة") }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = { askWhy = false }) { Text("إلغاء") }
        }
    )

    Column(Modifier.fillMaxSize().background(AppTheme.colors.backgroundBrush).padding(bottom = LocalBottomInset.current)) {
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                PtArrow(pointsLeft = false, description = "رجوع", onClick = onBack)
                Text(
                    text = "تغيير المدينة الحالية",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = PtText,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = "يؤثر تغيير مدينتك على أوقات الصلاة والتواريخ بناءً على موقعك الجغرافي.",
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
                    text = if (pending == null) "الرجاء تحديد مدينتك الحالية"
                    else "المدينة المختارة",
                    fontSize = 16.sp,
                    color = PtGray,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = ptName(shown),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = PtPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = ptCoords(shown),
                    style = TextStyle(fontFamily = AppFont, textDirection = TextDirection.Ltr, fontSize = 13.sp),
                    color = PtGray
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PtButton(
                        text = if (busy) "جارٍ التحديد…" else "تحديد آلي",
                        filled = true,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (!busy) startAuto()
                    }
                    PtButton(
                        text = "تحديد يدوي",
                        filled = false,
                        modifier = Modifier.weight(1f)
                    ) { manual = !manual }
                }
                status?.let {
                    Text(it, fontSize = 12.sp, color = AppTheme.colors.danger, textAlign = TextAlign.Center)
                }
                if (approxOnly) {
                    Text(
                        "الموقع التقريبي فقط مفعّل. للحصول على نتيجة أدق، فعّل «الموقع الدقيق» من إعدادات التطبيق.",
                        fontSize = 12.sp, color = AppTheme.colors.danger, textAlign = TextAlign.Center
                    )
                    if (fixKind != 1) PtButton(
                        text = "فتح إعدادات التطبيق",
                        filled = false,
                        modifier = Modifier.fillMaxWidth()
                    ) { openSettings(1) }
                }
                if (fixKind != 0) {
                    PtButton(
                        text = if (fixKind == 1) "فتح إعدادات التطبيق"
                        else "فتح إعدادات الموقع",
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
                    textStyle = androidx.compose.ui.text.TextStyle(fontFamily = AppFont, color = PtText, fontSize = 16.sp),
                    placeholder = {
                        Text("ابحث عن مدينتك…", color = PtGray, fontSize = 15.sp)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                val q = query.trim().lowercase()
                val visible = PrayerCities.all.filter {
                    q.isEmpty() || it.ar.contains(q)
                }
                if (visible.isEmpty()) {
                    Text(
                        "لا توجد مدينة بهذا الاسم.",
                        fontSize = 14.sp, color = PtGray
                    )
                }
                // المدن مجمّعة حسب الجهة
                for (region in PrayerCities.regions) {
                    val inRegion = visible.filter { it.regionAr == region }
                    if (inRegion.isEmpty()) continue
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(PtCard)
                            .border(2.dp, PtBorder, RoundedCornerShape(20.dp))
                    ) {
                        Text(
                            text = region,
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
                                text = c.ar,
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
                text = "حفظ",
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
