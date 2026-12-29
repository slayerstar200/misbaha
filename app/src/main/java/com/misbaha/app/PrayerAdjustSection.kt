package com.misbaha.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.TimeZone
import kotlin.math.abs

/** خلفية الصفحة: فحمية في الداكن، عاجية في الفاتح. */
internal val AdjustBackground: Brush get() = Brush.verticalGradient(
    if (AppTheme.colors.dark) listOf(Color(0xFF17171A), Color(0xFF0D0D0F), Color(0xFF070708))
    else listOf(Color(0xFFFBF8EF), Color(0xFFF4EEDD)))

private val PrayerNames = listOf("الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء")
private val DayNames = listOf("الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت", "الأحد")

@Composable
fun PrayerAdjustSection(onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember { PrayerAdjustStore(context) }
    var saved by remember { mutableStateOf(store.load()) }
    var editing by remember { mutableIntStateOf(-1) }
    var confirm by remember { mutableStateOf(false) }
    var rejected by remember { mutableStateOf(false) }
    val use24h = LocalUse24h.current

    val city = remember {
        val p = PrayerPrefs(context)
        (if (p.cityId == "custom") p.customCity() else PrayerCities.byId(p.cityId))
            ?: PrayerCities.guessFromTimeZone(TimeZone.getDefault().id)
    }
    val today = MoroccoTime.today(city.zoneId)
    val original = remember(today, city) { PrayerCalc.compute(today, city) }
    fun times(m: List<Int>) = original.times.mapIndexed { i, t -> t.plusMinutes(m[i].toLong()) }
    val shown = times(saved.minutes)
    val appliedToday = saved.apply(original) !== original
    val expired = !saved.allDays && saved.weekdays.isEmpty() && saved.day != today.toEpochDay() && saved.minutes.any { it != 0 }

    // حفظ تلقائي، ثم إعادة جدولة الأذان حتى يتبع الأوقات المعدّلة
    fun persist(a: PrayerAdjust) {
        store.save(a)
        saved = a
        AdhanScheduler.reschedule(context)
    }

    fun set(i: Int, value: Int) {
        val m = value.coerceIn(-PrayerAdjust.MAX, PrayerAdjust.MAX)
        val next = saved.minutes.toMutableList().also { it[i] = m }
        val t = times(next)
        val valid = t.all { it.toLocalDate() == today } && (1 until t.size).all { t[it].isAfter(t[it - 1]) }
        // نقبل دائماً تقليص التعديل، ونرفض ما يخلّ بترتيب الصلوات أو يتجاوز اليوم
        rejected = !valid && abs(m) >= abs(saved.minutes[i])
        if (!rejected) persist(saved.copy(enabled = true, day = today.toEpochDay(), minutes = next))
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // الرأس: زر رجوع وعنوان وزخرفة نجمة ثمانية
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).shadow(6.dp, CircleShape).background(MushafPanel, CircleShape)
                .border(1.dp, Gold.copy(alpha = 0.4f), CircleShape).clip(CircleShape).clickable(onClick = onBack)
                .semantics { contentDescription = "رجوع" }, contentAlignment = Alignment.Center) {
                GlyphIcon(Glyph.BACK, Gold, 22)
            }
            Text("تصحيح المواقيت", Modifier.weight(1f), color = MushafText, fontSize = 30.sp,
                fontFamily = ThuluthFont, textAlign = TextAlign.Center)
            Spacer(Modifier.size(48.dp))
        }
        Ornament()

        AdjustCard(saved.enabled) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("تفعيل التصحيح", color = MushafText, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("تطبيق التعديل على مواقيت الصلاة", color = MushafMuted, fontSize = 12.sp)
                }
                Switch(saved.enabled, { persist(saved.copy(enabled = it, day = today.toEpochDay())) },
                    colors = SwitchDefaults.colors(checkedThumbColor = OnGold, checkedTrackColor = Gold))
            }
        }

        AdjustCard(false) {
            Row(Modifier.fillMaxWidth().background(MushafText.copy(alpha = 0.06f), CircleShape).padding(4.dp)) {
                AdjustPill("جميع الأيام", saved.allDays, Modifier.weight(1f)) { persist(saved.copy(allDays = true)) }
                AdjustPill("أيام محددة", !saved.allDays, Modifier.weight(1f)) {
                    persist(saved.copy(allDays = false, day = today.toEpochDay()))
                }
            }
            AnimatedVisibility(!saved.allDays) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (line in listOf(listOf(7, 1, 2, 3), listOf(4, 5, 6))) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (d in line) AdjustPill(DayNames[d - 1], d in saved.weekdays, Modifier.weight(1f)) {
                                val days = if (d in saved.weekdays) saved.weekdays - d else saved.weekdays + d
                                persist(saved.copy(weekdays = days, day = today.toEpochDay()))
                            }
                            repeat(4 - line.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                    Text(
                        if (saved.weekdays.isEmpty()) "لم تختر أياماً: يطبَّق على يوم التعديل فقط."
                        else "كل أسبوع: " + listOf(7, 1, 2, 3, 4, 5, 6).filter { it in saved.weekdays }.joinToString("، ") { DayNames[it - 1] },
                        color = Gold, fontSize = 12.sp)
                }
            }
        }

        if (expired) {
            Text("انتهى تصحيح اليوم السابق.", color = MushafMuted, fontSize = 13.sp)
            TextButton(onClick = { persist(saved.copy(day = today.toEpochDay())) }) { Text("تطبيقه اليوم", color = Gold) }
        }
        Text(when {
            !saved.enabled -> "التصحيح متوقف: الأوقات أدناه معاينة فقط."
            !appliedToday -> "التصحيح لا يشمل اليوم: الأوقات أدناه معاينة."
            else -> "التصحيح مطبَّق على أوقات اليوم."
        }, color = if (appliedToday) Emerald else MushafMuted, fontSize = 12.sp)
        if (rejected) Text("لا يمكن: يجب أن يبقى ترتيب الصلوات وألا يتجاوز اليوم.",
            color = MaterialTheme.colorScheme.error, fontSize = 13.sp)

        PrayerNames.forEachIndexed { i, name ->
            val changed = saved.minutes[i] != 0
            AdjustCard(changed) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PrayerIcon(i, Modifier.size(42.dp))
                    Text(name, Modifier.weight(1f).padding(horizontal = 10.dp), color = MushafText,
                        fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    TimeColumn("الأصلي", Fmt.time(original.times[i].hour, original.times[i].minute, use24h), MushafMuted)
                    Spacer(Modifier.width(16.dp))
                    TimeColumn("بعد التعديل", Fmt.time(shown[i].hour, shown[i].minute, use24h), if (changed) Gold else MushafText)
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Step("−", "إنقاص دقيقة: $name") { set(i, saved.minutes[i] - 1) }
                        Text(PrayerAdjust.label(saved.minutes[i]),
                            Modifier.weight(1f).clickable(onClickLabel = "كتابة القيمة") { editing = i }.padding(vertical = 10.dp),
                            color = if (changed) Gold else MushafMuted, fontSize = 20.sp, textAlign = TextAlign.Center)
                        Step("+", "زيادة دقيقة: $name") { set(i, saved.minutes[i] + 1) }
                    }
                }
            }
        }

        TextButton(onClick = { confirm = true }, Modifier.fillMaxWidth()) {
            Text("إعادة ضبط جميع الصلوات", color = Gold)
        }
        Text("تُحفظ التغييرات تلقائياً", Modifier.fillMaxWidth(), color = MushafMuted, fontSize = 11.sp, textAlign = TextAlign.Center)
    }

    if (editing >= 0) {
        val i = editing
        var text by remember(i) { mutableStateOf(abs(saved.minutes[i]).toString()) }
        var minus by remember(i) { mutableStateOf(saved.minutes[i] < 0) }
        AlertDialog(
            onDismissRequest = { editing = -1 },
            title = { Text("دقائق ${PrayerNames[i]}") },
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
                rejected = false
                persist(saved.copy(minutes = List(6) { 0 }))
                confirm = false
            }) { Text("إعادة ضبط") }
        },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("إلغاء") } }
    )
}

/** بطاقة زجاجية خفيفة بظل ناعم. */
@Composable
internal fun AdjustCard(on: Boolean, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    val edge by animateColorAsState(if (on) Gold.copy(alpha = 0.75f) else MushafText.copy(alpha = 0.10f), tween(350), label = "edge")
    Column(
        Modifier.fillMaxWidth().shadow(8.dp, shape).background(MushafPanel, shape)
            .background(Brush.linearGradient(listOf(MushafText.copy(alpha = 0.07f), Color.Transparent)), shape)
            .border(1.dp, edge, shape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp), content = content
    )
}

@Composable
private fun AdjustPill(text: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val fill by animateColorAsState(if (on) Gold else Color.Transparent, tween(300), label = "pill")
    Box(modifier.heightIn(min = 44.dp).clip(CircleShape).background(fill)
        .border(1.dp, Gold.copy(alpha = if (on) 1f else 0.25f), CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center) {
        Text(text, color = if (on) OnGold else MushafText, fontSize = 13.sp, maxLines = 1,
            fontWeight = if (on) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
private fun TimeColumn(label: String, time: String, color: Color) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(label, color = MushafMuted, fontSize = 10.sp)
    Text(time, color = color, fontSize = 16.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun Step(sign: String, description: String, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).shadow(6.dp, CircleShape)
        .background(Brush.linearGradient(listOf(MushafPanel, MushafNight)), CircleShape)
        .border(1.dp, Gold.copy(alpha = 0.5f), CircleShape).clip(CircleShape)
        .clickable(onClickLabel = description, onClick = onClick)
        .semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        Text(sign, color = Gold, fontSize = 24.sp)
    }
}

@Composable
internal fun Ornament() {
    val gold = Gold
    Canvas(Modifier.fillMaxWidth().height(16.dp)) {
        val c = center
        val s = size.height * 0.55f
        for (a in listOf(0f, 45f)) rotate(a, c) {
            drawRect(gold, Offset(c.x - s / 2, c.y - s / 2), Size(s, s), style = Stroke(1.dp.toPx()))
        }
        for (dir in listOf(-1f, 1f)) drawLine(gold.copy(alpha = 0.4f), Offset(c.x + dir * s, c.y),
            Offset(c.x + dir * size.width * 0.22f, c.y), 1.dp.toPx())
    }
}

/** أيقونة ذهبية مجسّمة: فجر، شروق، ظهر، عصر، مغرب، عشاء. */
@Composable
private fun PrayerIcon(index: Int, modifier: Modifier) {
    val light = Color(0xFFFFEDAE)
    val mid = Color(0xFFDDAF3F)
    val deep = Color(0xFF8C6210)
    Canvas(modifier) {
        val w = size.width
        val ball = Brush.radialGradient(listOf(light, mid, deep), Offset(w * 0.4f, w * 0.35f), w * 0.55f)
        if (index == 5) {
            val full = Path().apply { addOval(Rect(Offset(w * 0.47f, w * 0.53f), w * 0.36f)) }
            val bite = Path().apply { addOval(Rect(Offset(w * 0.66f, w * 0.38f), w * 0.29f)) }
            drawPath(Path().apply { op(full, bite, PathOperation.Difference) }, ball)
            drawCircle(light, w * 0.04f, Offset(w * 0.76f, w * 0.3f))
        } else {
            // الفجر والشروق والمغرب: نصف قرص فوق الأفق؛ الظهر والعصر: قرص كامل
            val horizon = index == 0 || index == 1 || index == 4
            val center = Offset(w * 0.5f, if (horizon) w * 0.68f else if (index == 3) w * 0.56f else w * 0.5f)
            val r = w * if (index == 0) 0.2f else 0.24f
            val rays = if (index == 0) 3 else if (horizon) 5 else 8
            for (i in 0 until rays) {
                val a = if (horizon) Math.PI + Math.PI * (i + 0.5) / rays else i * Math.PI / 4
                val d = Offset(kotlin.math.cos(a).toFloat(), kotlin.math.sin(a).toFloat())
                drawLine(mid, center + d * (r * 1.35f), center + d * (r * 1.75f), w * 0.07f, StrokeCap.Round)
            }
            if (horizon) {
                drawArc(ball, 180f, 180f, true, Offset(center.x - r, center.y - r), Size(r * 2, r * 2))
                drawLine(deep, Offset(w * 0.1f, w * 0.76f), Offset(w * 0.9f, w * 0.76f), w * 0.07f, StrokeCap.Round)
                if (index == 4) drawLine(mid, Offset(w * 0.28f, w * 0.9f), Offset(w * 0.72f, w * 0.9f), w * 0.06f, StrokeCap.Round)
            } else drawCircle(ball, r, center)
        }
    }
}
