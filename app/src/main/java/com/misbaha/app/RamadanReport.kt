package com.misbaha.app

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import java.time.LocalDate

/** صلوات اليوم، ليالي العشر الأواخر، وملخص اليوم والشهر. */
@Composable
internal fun RamadanReport(date: LocalDate, during: Boolean) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("ramadan_hub", Context.MODE_PRIVATE) }
    var version by remember { mutableIntStateOf(0) }
    val adj = remember { Storage(context).load().settings.hijriAdjust.toLong() }
    val hijri = MoroccoHijri.from(date.plusDays(adj))
    val season = ramadanSeason(hijri.month, hijri.year)
    val prefix = if (prefs.getInt("legacy_season", season) == season) "" else "$season-"
    fun done(key: String) = version >= 0 && prefs.getBoolean(key, false)
    fun toggle(key: String) { prefs.edit().putBoolean(key, !done(key)).apply(); version++ }
    val prayers = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")

        if (during) {
        NightCard(Modifier.fillMaxWidth()) {
            Text("صلوات اليوم", color = AppTheme.colors.accent, fontWeight = FontWeight.Bold)
            prayers.forEachIndexed { i, name ->
                val key = "$date-prayer-$i"
                AppChip((if (done(key)) "✓ " else "") + name, Modifier.fillMaxWidth()) { toggle(key) }
            }
        }
        }

    // تاريخ أول رمضان القادم أو الحالي
    val start = remember(date, adj) {
        (-90L..400L).map { date.plusDays(it) }.firstOrNull {
            val h = MoroccoHijri.from(it.plusDays(adj)); h.month == 9 && h.day == 1 && h.year == season
        }
    }
    if (during && hijri.day >= 20 && start != null) NightCard(Modifier.fillMaxWidth()) {
        Text("العشر الأواخر (الليلة تبدأ مغرب اليوم السابق)", color = AppTheme.colors.accent, fontWeight = FontWeight.Bold)
        (21..30).forEach { n ->
            val eve = start.plusDays(n - 2L)
            val h = MoroccoHijri.from(start.plusDays(n - 1L + adj))
            if (h.month == 9) {
                val odd = if (n % 2 == 1) " ★ وترية" else ""
                val key = "$season-night-$n"
                AppChip((if (done(key)) "✓ " else "") + "ليلة $n: مساء $eve$odd", Modifier.fillMaxWidth()) { toggle(key) }
            }
        }
        Text("التواريخ تقديرية إلى حين إعلان رؤية الهلال.", color = AppTheme.colors.textMuted)
    }
    NightCard(Modifier.fillMaxWidth()) {
        if (during) {
            Text("ملخص اليوم", color = AppTheme.colors.accent, fontWeight = FontWeight.Bold)
            Text("الصلوات: ${prayers.indices.count { done("$date-prayer-$it") }} / 5", color = AppTheme.colors.text)
            Text("أهداف اليوم: ${RamadanGoals.indices.count { done("$date-goal-$it") }} / ${RamadanGoals.size}", color = AppTheme.colors.text)
        }

        Text("تقرير رمضان", color = AppTheme.colors.accent, fontWeight = FontWeight.Bold)
        Text("أيام الصيام: ${(1..30).count { done("${prefix}fast-$it") }}", color = AppTheme.colors.text)
        Text("أجزاء الختمة: ${prefs.getInt("${prefix}khatma_juz", 0)} / 30", color = AppTheme.colors.text)
        Text("الصدقة: ${prefs.getInt("${prefix}charity_total", 0)} درهم", color = AppTheme.colors.text)
        Text("ليالٍ أحييتها من العشر: ${(21..30).count { done("$season-night-$it") }}", color = AppTheme.colors.text)
        AppChip("تحديث الملخص", Modifier.fillMaxWidth()) { version++ }
    }
}
