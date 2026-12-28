package com.misbaha.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.SwitchDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.util.TimeZone
import kotlin.math.abs

@Composable
fun PrayerAdjustSection() {
    val context = LocalContext.current
    val store = remember { PrayerAdjustStore(context) }
    var saved by remember { mutableStateOf(store.load()) }
    var draft by remember { mutableStateOf(saved.minutes) }
    var allDays by remember { mutableStateOf(saved.allDays) }
    var weekdays by remember { mutableStateOf(saved.weekdays) }
    var editing by remember { mutableStateOf(-1) }
    var confirm by remember { mutableStateOf(false) }

    val use24h = LocalUse24h.current

    val city = remember {
        val p = PrayerPrefs(context)
        (if (p.cityId == "custom") p.customCity() else PrayerCities.byId(p.cityId))
            ?: PrayerCities.guessFromTimeZone(TimeZone.getDefault().id)
    }
    val today = MoroccoTime.today(city.zoneId)
    val original = remember(today, city) { PrayerCalc.compute(today, city) }

    // معاينة المسودة على اليوم، مع رفض أي ترتيب أو وقت غير صالح
    val raw = original.times.mapIndexed { i, t -> t.plusMinutes(draft[i].toLong()) }
    val valid = raw.all { it.toLocalDate() == today } &&
        (1 until raw.size).all { raw[it].isAfter(raw[it - 1]) }
    val dirty = draft != saved.minutes || allDays != saved.allDays || weekdays != saved.weekdays
    val expired = !saved.allDays && saved.weekdays.isEmpty() && saved.day != today.toEpochDay() && saved.minutes.any { it != 0 }

    val names = listOf("الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء")
    val icons = listOf("🌅", "🌄", "☀️", "⛅", "🌇", "🌙")

    // الأذان يُعاد جدولته حتى يتبع الأوقات المعدّلة
    fun persist(a: PrayerAdjust) {
        store.save(a)
        saved = a
        AdhanScheduler.reschedule(context)
    }

    fun set(i: Int, m: Int) {
        draft = draft.toMutableList().also { it[i] = m.coerceIn(-PrayerAdjust.MAX, PrayerAdjust.MAX) }
    }

    fun clock(t: java.time.ZonedDateTime) = Fmt.time(t.hour, t.minute, use24h)

    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF020B08), Color(0xFF06261A), Color(0xFF020705))))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("☾ تصحيح المواقيت ☾", Modifier.fillMaxWidth(), color = Gold, fontSize = 30.sp,
            fontFamily = ThuluthFont, textAlign = TextAlign.Center)
        Image(painterResource(R.drawable.adjust_header), null,
            Modifier.fillMaxWidth().aspectRatio(941f / 236f).clip(RoundedCornerShape(16.dp)),
            contentScale = ContentScale.Crop)

        Panel(saved.enabled) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("تفعيل التصحيح", color = MushafText, fontWeight = FontWeight.Bold)
                    Text("تطبيق التعديل على مواقيت الصلاة", color = MushafMuted, fontSize = 12.sp)
                }
                Switch(saved.enabled, { persist(saved.copy(enabled = it)) },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Emerald))
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MushafChip("جميع الأيام", Modifier.weight(1f), on = allDays) { allDays = true }
            MushafChip("أيام محددة", Modifier.weight(1f), on = !allDays) { allDays = false }
        }
        if (!allDays) {
            val dayNames = listOf("اثنين", "ثلاثاء", "أربعاء", "خميس", "جمعة", "سبت", "أحد")
            listOf(listOf(7, 1, 2, 3), listOf(4, 5, 6)).forEach { line ->
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    line.forEach { d ->
                        MushafChip(dayNames[d - 1], Modifier.weight(1f), on = d in weekdays) {
                            weekdays = if (d in weekdays) weekdays - d else weekdays + d
                        }
                    }
                }
            }
            Text(if (weekdays.isEmpty()) "لم تختر أياماً: يطبَّق على اليوم فقط." else "يتكرر كل أسبوع في الأيام المختارة.",
                color = MushafMuted, fontSize = 12.sp)
        }
        if (expired) Text("انتهى تصحيح اليوم السابق. اضغط «حفظ» لتطبيقه اليوم.", color = Color(0xFFFF8A80), fontSize = 12.sp)

        names.forEachIndexed { i, name ->
            val changed = draft[i] != 0
            Panel(changed) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${icons[i]}  $name", Modifier.weight(1f), color = MushafText, fontWeight = FontWeight.Bold)
                    Text(clock(original.times[i]), color = MushafMuted, fontSize = 13.sp)
                    Text("  ←  ", color = Gold)
                    Text(clock(raw[i]), color = if (changed) Emerald else MushafText, fontWeight = FontWeight.Bold)
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Round("−", "إنقاص دقيقة: $name") { set(i, draft[i] - 1) }
                        Text(PrayerAdjust.label(draft[i]),
                            Modifier.weight(1f).clickable(onClickLabel = "كتابة القيمة") { editing = i },
                            color = if (changed) Gold else MushafMuted, fontSize = 20.sp, textAlign = TextAlign.Center)
                        Round("+", "زيادة دقيقة: $name") { set(i, draft[i] + 1) }
                    }
                }
            }
        }

        if (!valid) Text("وقت غير صالح: يجب أن يبقى ترتيب الصلوات وألا يتجاوز اليوم.", color = Color(0xFFFF8A80), fontSize = 12.sp)
        if (dirty) Text("تعديلات غير محفوظة", color = Gold, fontSize = 12.sp)
        Button(
            enabled = valid,
            onClick = {
                persist(saved.copy(enabled = true, allDays = allDays, day = today.toEpochDay(),
                    minutes = draft, weekdays = weekdays))
            },
            colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Color(0xFF14100A)),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
        ) { Text("💾  حفظ التعديلات", fontWeight = FontWeight.Bold) }
        MushafChip("↻  إعادة ضبط جميع الصلوات", Modifier.fillMaxWidth()) { confirm = true }
    }

    if (editing >= 0) {
        val i = editing
        var text by remember(i) { mutableStateOf(abs(draft[i]).toString()) }
        var minus by remember(i) { mutableStateOf(draft[i] < 0) }
        AlertDialog(
            onDismissRequest = { editing = -1 },
            title = { Text("دقائق ${names[i]}") },
            text = {
                Column {
                    OutlinedTextField(
                        value = text,
                        // أرقام عربية أو غربية
                        onValueChange = { v ->
                            text = v.map { Character.digit(it, 10) }.filter { it >= 0 }.take(3).joinToString("")
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    TextButton(onClick = { minus = !minus }) {
                        Text(if (minus) "الاتجاه: تقديم (−)" else "الاتجاه: تأخير (+)")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val m = text.toIntOrNull() ?: 0
                    set(i, if (minus) -m else m)
                    editing = -1
                }) { Text("تم") }
            },
            dismissButton = { TextButton(onClick = { set(i, 0); editing = -1 }) { Text("تصفير") } }
        )
    }

    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("إعادة ضبط الكل؟") },
        text = { Text("ستُحذف جميع التصحيحات المحفوظة.") },
        confirmButton = {
            TextButton(onClick = {
                draft = List(6) { 0 }
                persist(saved.copy(minutes = draft))
                confirm = false
            }) { Text("إعادة ضبط") }
        },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("إلغاء") } }
    )
}

@Composable
private fun Panel(on: Boolean, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0x26FFFFFF), Color(0x0AFFFFFF))))
            .border(1.5.dp, if (on) Emerald else HomeLine, shape).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp), content = content
    )
}

@Composable
private fun Round(sign: String, description: String, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Color(0xFFF6D57A), Color(0xFFB8860B))))
            .clickable(onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text(sign, color = Color(0xFF14100A), fontSize = 24.sp, fontWeight = FontWeight.Bold) }
}
