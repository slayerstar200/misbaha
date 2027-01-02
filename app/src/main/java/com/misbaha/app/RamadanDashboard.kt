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
internal fun RamadanDashboard() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("ramadan_hub", Context.MODE_PRIVATE) }
    var mode by remember {
        mutableStateOf(RamadanMode.entries.firstOrNull { it.name == prefs.getString("mode", null) } ?: RamadanMode.AUTO)
    }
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
    val hijri = MoroccoHijri.from(date.plusDays(adj))
    val tomorrow = MoroccoHijri.from(date.plusDays(adj + 1))
    val afterMaghrib = !now.isBefore(day.times[4])
    val night = if (afterMaghrib) tomorrow else hijri

    NightCard(Modifier.fillMaxWidth()) {
        Text("${hijri.day} ${Fmt.hijriMonth(hijri.month)} ${hijri.year} هـ", color = AppTheme.colors.text, fontWeight = FontWeight.Bold)
        if (!hijri.official) Text("التاريخ الهجري تقديري", color = AppTheme.colors.textMuted, fontSize = 12.sp)

        if (RamadanEngine.active(mode, hijri.month, tomorrow.month, afterMaghrib)) {
            val s = RamadanEngine.state(now, day.times[0], day.times[4], day.times[5], next.times[0],
                taraweehTonight = night.month == 9 || mode == RamadanMode.ON)
            Text(s.phase.title, color = AppTheme.colors.accent, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(s.phase.hint, color = AppTheme.colors.textMuted, fontSize = 13.sp)
            Text("باقي على ${s.nextLabel}: ${PrayerClock.hms(s.seconds)}", color = AppTheme.colors.text, fontSize = 18.sp)
            if (RamadanEngine.oddLastTenNight(night.month, night.day))
                Text("ليلة ${night.day}: من الليالي الوترية، تحرَّ ليلة القدر", color = AppTheme.colors.accent)
            listOf("الإمساك / الفجر" to 0, "الظهر" to 2, "العصر" to 3, "المغرب / الإفطار" to 4, "العشاء" to 5).forEach { (label, i) ->
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(label, color = AppTheme.colors.text)
                    Text(Fmt.time(day.times[i].hour, day.times[i].minute, true), color = AppTheme.colors.text)
                }
            }
            val source = if (day.official) "وزارة الأوقاف" else if (day.web) "هسبريس" else "حساب فلكي (غير رسمي)"
            Text("${city.ar} · المصدر: $source", color = AppTheme.colors.textMuted, fontSize = 11.sp)
        }

        val label = when (mode) { RamadanMode.AUTO -> "تلقائي"; RamadanMode.ON -> "مفعّل يدوياً"; RamadanMode.OFF -> "متوقف" }
        AppChip("وضع رمضان: $label", Modifier.fillMaxWidth()) {
            mode = RamadanMode.entries[(mode.ordinal + 1) % 3]
            prefs.edit().putString("mode", mode.name).apply()
            AdhanScheduler.reschedule(context)
        }
        var notify by remember { mutableStateOf(prefs.getBoolean("notify", false)) }
        val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            AdhanScheduler.reschedule(context)
        }
        AppChip(if (notify) "تذكيرات رمضان: مفعّلة" else "تذكيرات رمضان: متوقفة", Modifier.fillMaxWidth()) {
            notify = !notify
            prefs.edit().putBoolean("notify", notify).apply()
            if (notify && android.os.Build.VERSION.SDK_INT >= 33) ask.launch("android.permission.POST_NOTIFICATIONS")
            AdhanScheduler.reschedule(context)
        }
    }
}
