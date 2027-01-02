package com.misbaha.app

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.ZoneOffset
import java.time.ZonedDateTime
import kotlinx.coroutines.delay

@Composable
internal fun RamadanDashboard(onStage: (RamadanStage, java.time.LocalDate) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("ramadan_hub", Context.MODE_PRIVATE) }
    var mode by remember { mutableStateOf(ramadanMode(context)) }
    val adj = remember { Storage(context).load().settings.hijriAdjust.toLong() }
    val city = remember {
        HabousPrayerTimesService.load(context.applicationContext)
        HespressData.load(context.applicationContext)
        AdhanScheduler.currentCity(context)
    }
    fun clock() = ZonedDateTime.now(MoroccoTime.zone(city.zoneId, java.time.LocalDate.now(ZoneOffset.UTC)))
    var now by remember { mutableStateOf(clock()) }
    LaunchedEffect(Unit) { while (true) { delay(1000); now = clock() } }

    val date = now.toLocalDate()
    // يُعاد الحساب كل دقيقة ليلتقط تغيّر البيانات والتعديل اليدوي
    val (day, next) = remember(date, now.minute) {
        val a = PrayerAdjustStore(context).load()
        a.apply(PrayerCalc.compute(date, city)) to a.apply(PrayerCalc.compute(date.plusDays(1), city))
    }
    LaunchedEffect(date) { mode = ramadanMode(context) }
    val hijri = MoroccoHijri.from(date.plusDays(adj))
    val tomorrow = MoroccoHijri.from(date.plusDays(adj + 1))
    val afterMaghrib = !now.isBefore(day.times[4])
    val night = if (afterMaghrib) tomorrow else hijri

    val active = RamadanEngine.active(mode, hijri.month, tomorrow.month, afterMaghrib)
    val stage = RamadanEngine.stage(active, hijri.month)
    LaunchedEffect(stage, date) { onStage(stage, java.time.LocalDate.now()) }
    val daysLeft = remember(date) { (0..400).firstOrNull { MoroccoHijri.from(date.plusDays(adj + it)).month == 9 } }
    var showTimes by remember { mutableStateOf(false) }

    NightCard(Modifier.fillMaxWidth()) {
        Text("${hijri.day} ${Fmt.hijriMonth(hijri.month)} ${hijri.year} هـ", color = AppTheme.colors.text, fontWeight = FontWeight.Bold)
        Text(if (adj != 0L) "التاريخ معدّل يدوياً" else if (hijri.official) "حسب إعلان وزارة الأوقاف" else "تاريخ تقديري", color = AppTheme.colors.textMuted, fontSize = 11.sp)

        if (active) {
            if (mode == RamadanMode.ON && hijri.month != 9)
                Text("معاينة يدوية: رمضان لم يبدأ بعد", color = AppTheme.colors.accent, fontSize = 12.sp)
            val s = RamadanEngine.state(now, day.times[0], day.times[4], day.times[5], next.times[0],
                taraweehTonight = night.month == 9 || mode == RamadanMode.ON)
            Text(s.phase.title, color = AppTheme.colors.accent, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(s.phase.hint, color = AppTheme.colors.textMuted, fontSize = 13.sp)
            Text("باقي على ${s.nextLabel}: ${PrayerClock.hms(s.seconds)}", color = AppTheme.colors.text, fontSize = 18.sp)
            if (RamadanEngine.oddLastTenNight(night.month, night.day))
                Text("ليلة ${night.day}: من الليالي الوترية، تحرَّ ليلة القدر", color = AppTheme.colors.accent)
        } else if (stage == RamadanStage.AFTER) {
            Text("تقبّل الله منا ومنكم، هذا ملخص إنجازاتك", color = AppTheme.colors.accent, fontSize = 18.sp)
        } else if (mode == RamadanMode.OFF && hijri.month == 9) {
            Text("أوقفتَ وضع رمضان يدوياً", color = AppTheme.colors.textMuted)
        } else {
            Text(daysLeft?.let { "باقي على رمضان: $it يوماً تقريباً" } ?: "", color = AppTheme.colors.accent, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("استعد: اقضِ ما عليك من صيام، وابدأ ورداً من القرآن", color = AppTheme.colors.textMuted, fontSize = 13.sp)
        }
        if (active) {
            AppChip(if (showTimes) "إخفاء المواقيت" else "عرض المواقيت", Modifier.fillMaxWidth()) { showTimes = !showTimes }
            if (showTimes) listOf("الإمساك / الفجر" to 0, "الظهر" to 2, "العصر" to 3, "المغرب / الإفطار" to 4, "العشاء" to 5).forEach { (label, i) ->
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(label, color = AppTheme.colors.text)
                    Text(Fmt.time(day.times[i].hour, day.times[i].minute, true), color = AppTheme.colors.text)
                }
            }
            val source = if (day.official) "وزارة الأوقاف" else if (day.web) "هسبريس" else "حساب فلكي (غير رسمي)"
            Text("${city.ar} · المصدر: $source", color = AppTheme.colors.textMuted, fontSize = 11.sp)
        }

        Spacer(Modifier.height(8.dp))

        if (active || mode != RamadanMode.AUTO || (daysLeft != null && daysLeft <= 3)) {
            val label = when (mode) { RamadanMode.AUTO -> "تلقائي (يبدأ مع رمضان)"; RamadanMode.ON -> "معاينة يدوية (اليوم فقط)"; RamadanMode.OFF -> "موقوف لهذا الشهر" }
            AppChip("الوضع: $label", Modifier.fillMaxWidth()) {
                mode = RamadanMode.entries[(mode.ordinal + 1) % 3]
                prefs.edit().putString("mode", mode.name)
                    .putString("mode_day", java.time.LocalDate.now().toString())
                    .putString("mode_month", "${hijri.year}-${hijri.month}").apply()
                AdhanScheduler.reschedule(context)
            }
        }

        Spacer(Modifier.height(8.dp))
        var notify by remember { mutableStateOf(prefs.getBoolean("notify", false)) }
        val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            AdhanScheduler.reschedule(context)
        }
        if (active || notify || (daysLeft != null && daysLeft <= 7)) {
            AppChip(if (mode == RamadanMode.OFF) "التذكيرات موقوفة مع الوضع" else if (!notify) "تفعيل تذكيرات رمضان" else if (active) "التذكيرات تعمل ✓" else "التذكيرات ستبدأ مع رمضان ✓", Modifier.fillMaxWidth()) {
                notify = !notify
                prefs.edit().putBoolean("notify", notify).apply()
                if (notify && android.os.Build.VERSION.SDK_INT >= 33) ask.launch("android.permission.POST_NOTIFICATIONS")
                AdhanScheduler.reschedule(context)
            }
        }
    }
}

/** وصف مدخل «برنامج رمضان» حسب الوقت الفعلي. */
@Composable
internal fun ramadanEntrySubtitle(): String {
    val context = LocalContext.current
    val date = java.time.LocalDate.now()
    val adj = remember { Storage(context).load().settings.hijriAdjust.toLong() }
    val month = MoroccoHijri.from(date.plusDays(adj)).month
    if (month == 9) return "رمضان كريم: تابع عباداتك اليوم"
    if (month == 10) return "ملخص إنجازاتك في رمضان"
    val days = remember(date) { (0..400).firstOrNull { MoroccoHijri.from(date.plusDays(adj + it)).month == 9 } }
    return days?.let { "باقي على رمضان $it يوماً تقريباً" } ?: "الاستعداد لرمضان"
}
