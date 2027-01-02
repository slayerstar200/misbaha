package com.misbaha.app

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

internal val RamadanGoals = listOf("ورد القرآن", "أذكار الصباح والمساء", "الصدقة", "قيام الليل", "الصلاة على النبي ﷺ")

/** سنة رمضان المعروضة: الحالي أو القادم، ويبقى المنتهي ظاهراً طوال شوال. */
internal fun ramadanSeason(hijriMonth: Int, hijriYear: Int): Int =
    if (hijriMonth <= 10) hijriYear else hijriYear + 1

/** مساحة رمضانية محلية: لا تحتاج إلى حساب أو اتصال بالإنترنت. */
@Composable
internal fun RamadanHub(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("ramadan_hub", Context.MODE_PRIVATE) }
    var day by remember { mutableStateOf(LocalDate.now()) }
    val today = day.toString()
    val adj = remember { Storage(context).load().settings.hijriAdjust.toLong() }
    val season = remember(today) {
        MoroccoHijri.from(day.plusDays(adj)).let { ramadanSeason(it.month, it.year) }
    }
    // البيانات القديمة (دون سنة) تبقى بمفاتيحها وتُنسب إلى أول سنة؛ ولكل سنة بعدها بادئة خاصة
    val prefix = remember(season) {
        if (!prefs.contains("legacy_season")) prefs.edit().putInt("legacy_season", season).apply()
        if (prefs.getInt("legacy_season", season) == season) "" else "$season-"
    }
    var completed by remember(today) {
        mutableStateOf(RamadanGoals.indices.filter { prefs.getBoolean("$today-goal-$it", false) }.toSet())
    }
    var juz by remember(prefix) { mutableIntStateOf(prefs.getInt("${prefix}khatma_juz", 0).coerceIn(0, 30)) }
    var fastingDays by remember(prefix) {
        mutableStateOf((1..30).filter { prefs.getBoolean("${prefix}fast-$it", false) }.toSet())
    }
    var charity by remember(prefix) { mutableIntStateOf(prefs.getInt("${prefix}charity_total", 0).coerceAtLeast(0)) }
    var qiyam by remember(today) { mutableStateOf(prefs.getBoolean("qiyam-$today", false)) }

    var stage by remember { mutableStateOf(RamadanStage.BEFORE) }
    var showTools by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().background(AppTheme.colors.backgroundBrush)
            .verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PageHeader("برنامج رمضان $season", onBack = onBack, subtitle = "خطّة بسيطة لمتابعة عباداتك وإنجازاتك طوال الشهر.")
        RamadanDashboard { s, date -> stage = s; day = date }
        if (stage == RamadanStage.AFTER) RamadanReport(day)
        if (stage != RamadanStage.DURING) AppChip(if (showTools) "إخفاء أدوات المتابعة" else "عرض أدوات المتابعة", Modifier.fillMaxWidth()) { showTools = !showTools }
        if (stage == RamadanStage.DURING || showTools) {

        NightCard(Modifier.fillMaxWidth()) {
            Text("رمضان شهر القرآن والإحسان", color = AppTheme.colors.accent, fontSize = 20.sp,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Text("تابع تقدّمك اليومي، وسجّل ما أنجزته. كل بياناتك محفوظة على هاتفك.",
                color = AppTheme.colors.textMuted, fontSize = 13.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 5.dp))
        }

        SectionTitleRamadan("أهداف اليوم")
        NightCard(Modifier.fillMaxWidth()) {
            Text("${completed.size} من ${RamadanGoals.size} أهداف مكتملة", color = AppTheme.colors.text,
                fontWeight = FontWeight.Bold, fontSize = 14.sp)
            RamadanGoals.forEachIndexed { index, goal ->
                val checked = index in completed
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .clickable {
                            val next = if (checked) completed - index else completed + index
                            completed = next
                            prefs.edit().putBoolean("$today-goal-$index", index in next).apply()
                        }.padding(vertical = 9.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    androidx.compose.material3.Icon(
                        if (checked) Icons.Default.CheckCircle else Icons.Default.Favorite,
                        contentDescription = null,
                        tint = if (checked) AppTheme.colors.success else AppTheme.colors.textMuted,
                        modifier = Modifier.size(21.dp)
                    )
                    Text(goal, color = AppTheme.colors.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    Text(if (checked) "مكتمل" else "تحديد", color = AppTheme.colors.textMuted, fontSize = 12.sp)
                }
            }
        }

        SectionTitleRamadan("ختمة القرآن")
        NightCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.Icon(Icons.Default.DateRange, null, tint = AppTheme.colors.accent)
                Text("الأجزاء المقروءة", color = AppTheme.colors.text, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text("$juz / 30", color = AppTheme.colors.accent, fontWeight = FontWeight.Bold)
            }
            GoldProgressBar(progress = juz / 30f, modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), barHeight = 7.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                AppChip("− جزء", Modifier.weight(1f), enabled = juz > 0) {
                    juz = (juz - 1).coerceAtLeast(0); prefs.edit().putInt("${prefix}khatma_juz", juz).apply()
                }
                AppChip("+ جزء", Modifier.weight(1f), enabled = juz < 30) {
                    juz = (juz + 1).coerceAtMost(30); prefs.edit().putInt("${prefix}khatma_juz", juz).apply()
                }
            }
            Text("سجّل الجزء بعد إتمام قراءته. يمكنك تعديل العدد في أي وقت.", color = AppTheme.colors.textMuted, fontSize = 11.sp,
                modifier = Modifier.padding(top = 7.dp))
        }

        SectionTitleRamadan("متابعة أيام الصيام")
        NightCard(Modifier.fillMaxWidth()) {
            Text("علّم الأيام التي صمتها بالفعل؛ لا يتم تسجيل أي يوم تلقائياً.", color = AppTheme.colors.textMuted, fontSize = 12.sp)
            (1..30).chunked(6).forEach { days ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    days.forEach { day ->
                        val checked = day in fastingDays
                        Text(
                            day.toString(), color = if (checked) AppTheme.colors.onHero else AppTheme.colors.text,
                            fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f).clip(CircleShape)
                                .background(if (checked) AppTheme.colors.accent else AppTheme.colors.cardAlt)
                                .border(1.dp, AppTheme.colors.border, CircleShape)
                                .clickable {
                                    fastingDays = if (checked) fastingDays - day else fastingDays + day
                                    prefs.edit().putBoolean("${prefix}fast-$day", day in fastingDays).apply()
                                }.padding(vertical = 9.dp)
                        )
                    }
                    repeat(6 - days.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Text("${fastingDays.size} يوماً مسجّلاً", color = AppTheme.colors.accent, fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth().padding(top = 5.dp), textAlign = TextAlign.Center)
        }

        SectionTitleRamadan("قيام الليل والصدقة")
        NightCard(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().clickable {
                qiyam = !qiyam; prefs.edit().putBoolean("qiyam-$today", qiyam).apply()
            }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Icon(Icons.Default.Star, null, tint = AppTheme.colors.accent)
                Text("قمت الليل اليوم", color = AppTheme.colors.text, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
                Text(if (qiyam) "تمّ" else "لم أسجّل", color = AppTheme.colors.textMuted, fontSize = 12.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Icon(Icons.Default.Favorite, null, tint = AppTheme.colors.accent)
                Text("الصدقات المسجّلة", color = AppTheme.colors.text, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
                Text("$charity درهم", color = AppTheme.colors.accent, fontWeight = FontWeight.Bold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                listOf(5, 10, 20).forEach { amount ->
                    AppChip("+$amount دراهم", Modifier.weight(1f)) {
                        charity += amount; prefs.edit().putInt("${prefix}charity_total", charity).apply()
                    }
                }
            }
            AppChip("إعادة ضبط المجموع", Modifier.fillMaxWidth(), enabled = charity > 0) {
                charity = 0; prefs.edit().putInt("${prefix}charity_total", 0).apply()
            }
        }

        if (stage != RamadanStage.AFTER) RamadanReport(day)
        }

        SectionTitleRamadan("دعاء الإفطار")
        NightCard(Modifier.fillMaxWidth()) {
            Text("ذَهَبَ الظَّمَأُ، وَابْتَلَّتِ الْعُرُوقُ، وَثَبَتَ الأَجْرُ إِنْ شَاءَ اللَّهُ.",
                color = AppTheme.colors.text, fontSize = 18.sp, lineHeight = 32.sp,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Text("رواه أبو داود", color = AppTheme.colors.textMuted, fontSize = 11.sp,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 5.dp))
            Text("دعاء ليلة القدر", color = AppTheme.colors.accent, fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp), textAlign = TextAlign.Center)
            Text("اللَّهُمَّ إِنَّكَ عَفُوٌّ تُحِبُّ الْعَفْوَ فَاعْفُ عَنِّي.",
                color = AppTheme.colors.text, fontSize = 18.sp, lineHeight = 32.sp,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun SectionTitleRamadan(value: String) {
    Text(value, color = AppTheme.colors.accent, fontSize = 17.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp), textAlign = TextAlign.Center)
}