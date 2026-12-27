package com.misbaha.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val Emerald = Color(0xFF18A879)
private val Deep = Color(0xFF071C16)
private val Gold = Color(0xFFE6C46A)
internal val MushafNight = Color(0xFF121210)
internal val MushafText = Color(0xFFF4F1E8)
internal val MushafMuted = Color(0xFFA9A79E)

/** إطار المصحف: خطان ذهبيان وزهرة صغيرة في كل ركن. يُرسم خلف النص فلا يغطيه. */
internal fun Modifier.mushafFrame(): Modifier = drawBehind {
    val line = Gold.copy(alpha = 0.55f)
    for ((inset, width) in listOf(6.dp.toPx() to 2.dp.toPx(), 11.dp.toPx() to 1.dp.toPx()))
        drawRect(line, Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset), style = Stroke(width))
    val c = 9.dp.toPx()
    for (x in listOf(c, size.width - c)) for (y in listOf(c, size.height - c)) {
        val center = Offset(x, y)
        drawCircle(MushafNight, 9.dp.toPx(), center)
        for (a in listOf(0f, 90f, 180f, 270f)) rotate(a, center) {
            drawOval(Gold, Offset(x - 2.5.dp.toPx(), y - 9.dp.toPx()), Size(5.dp.toPx(), 8.dp.toPx()))
        }
        drawCircle(Color(0xFFF28C28), 3.dp.toPx(), center)
    }
}

private val Night = Brush.linearGradient(listOf(Emerald, Deep))

/** نجمة ثمانية: مربعان متقاطعان. */
private fun DrawScope.star(center: Offset, side: Float, color: Color, width: Float) {
    for (a in listOf(0f, 45f)) rotate(a, center) {
        drawRect(color, Offset(center.x - side / 2, center.y - side / 2), Size(side, side), style = Stroke(width))
    }
}

@Composable
internal fun QuranHero() {
    Box(Modifier.fillMaxWidth().padding(vertical = 10.dp).clip(RoundedCornerShape(26.dp)).background(Night)
        .border(1.5.dp, Gold, RoundedCornerShape(26.dp))) {
        Canvas(Modifier.matchParentSize()) {
            for (x in listOf(0f, size.width)) star(Offset(x, size.height / 2), size.height * 0.8f, Gold.copy(alpha = 0.22f), 3f)
        }
        Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("القرآن الكريم", color = Gold, fontSize = 34.sp, fontFamily = ThuluthFont)
            Text(if (QuranPlayer.reciter.riwaya == "ورش") "المصحف برواية ورش عن نافع" else "المصحف برواية حفص عن عاصم", color = Color.White, fontSize = 15.sp)
            Text("بصوت ${QuranPlayer.reciter.title} (${QuranPlayer.reciter.riwaya})", color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
        }
    }
}

@Composable
internal fun StarBadge(no: Int) {
    Box(Modifier.size(46.dp), contentAlignment = Alignment.Center) {
        val accent = AppTheme.colors.accent
        Canvas(Modifier.matchParentSize()) { star(center, size.width * 0.68f, accent, 2.5f) }
        Text("$no", color = AppTheme.colors.text, fontSize = 13.sp)
    }
}

@Composable
internal fun PlayButton(playing: Boolean, side: Int, onClick: () -> Unit) {
    Canvas(Modifier.size(side.dp).clip(CircleShape).background(Gold).clickable(onClick = onClick)
        .semantics { contentDescription = if (playing) "إيقاف مؤقت" else "تشغيل" }) {
        val w = size.width
        if (playing) for (x in listOf(0.34f, 0.55f)) drawRect(Color.White, Offset(w * x, w * 0.3f), Size(w * 0.11f, w * 0.4f))
        else drawPath(Path().apply { moveTo(w * 0.38f, w * 0.28f); lineTo(w * 0.73f, w * 0.5f); lineTo(w * 0.38f, w * 0.72f); close() }, Color.White)
    }
}

private fun clockText(ms: Int): String {
    val s = ms / 1000
    val h = s / 3600
    val ms2 = (s / 60 % 60).toString().padStart(2, '0') + ":" + (s % 60).toString().padStart(2, '0')
    return if (h > 0) "$h:$ms2" else ms2
}

@Composable
internal fun QuranPlayerBar(
    modifier: Modifier, tracking: Boolean, trackingAvailable: Boolean, onTracking: (Boolean) -> Unit
) {
    val ctx = LocalContext.current
    var pos by remember { mutableIntStateOf(0) }
    var drag by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(Unit) { while (true) { pos = QuranPlayer.position; delay(500) } }
    val total = QuranPlayer.duration
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF111310))
        .border(1.dp, Gold.copy(alpha = 0.72f), RoundedCornerShape(20.dp)).padding(horizontal = 12.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            when {
                QuranPlayer.error -> "تعذّر التشغيل، تحقق من الإنترنت"
                QuranPlayer.loading -> "جارٍ تحميل سورة ${QuranPlayer.name}…"
                else -> "سورة ${QuranPlayer.name}"
            }, color = Color.White, fontSize = 15.sp, textAlign = TextAlign.Center)
        TextButton(onClick = { onTracking(!tracking) }, enabled = trackingAvailable) {
            Text(
                when {
                    !QuranPlayer.reciter.tracked -> "التتبّع غير متوفر لهذا القارئ"
                    !trackingAvailable -> "تتبّع الآيات غير متوفر"
                    tracking -> "◉ تتبّع الآيات: مفعّل"
                    else -> "○ تتبّع الآيات: متوقف"
                }, color = if (tracking && trackingAvailable) Gold else Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Slider(
                modifier = Modifier.height(30.dp),
                value = drag ?: if (total > 0) pos.toFloat() / total else 0f,
                onValueChange = { drag = it },
                onValueChangeFinished = { drag?.let { QuranPlayer.seek((it * total).toInt()); pos = (it * total).toInt() }; drag = null },
                colors = SliderDefaults.colors(thumbColor = Gold, activeTrackColor = Gold, inactiveTrackColor = Color.White.copy(alpha = 0.25f))
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(clockText(pos), color = Color.White, fontSize = 12.sp)
                Text(clockText(total), color = Color.White, fontSize = 12.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlayButton(QuranPlayer.playing, 54) { QuranPlayer.toggle(ctx) }
                TextButton(onClick = { QuranPlayer.stop(ctx) }) { Text("✕", color = Color.White, fontSize = 18.sp) }
            }
        }
    }
}

@Composable
internal fun ReciterPicker() {
    val ctx = LocalContext.current
    val c = AppTheme.colors
    val riwaya = QuranPlayer.reciter.riwaya
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (name in listOf("ورش", "حفص")) {
                val on = name == riwaya
                Text("مصحف $name",
                    Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if (on) c.accent.copy(alpha = 0.18f) else c.card)
                        .clickable { if (!on) QuranPlayer.select(ctx, Reciter.values().first { it.riwaya == name }) }.padding(12.dp),
                    color = if (on) c.accent else c.text, fontSize = 16.sp, textAlign = TextAlign.Center)
            }
        }
        for (r in Reciter.values().filter { it.riwaya == riwaya }) {
            val on = r == QuranPlayer.reciter
            Text(
                (if (on) "◉ " else "○ ") + r.title + if (r.tracked) " (مع تتبّع الآيات)" else " (استماع فقط)",
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { QuranPlayer.select(ctx, r) }.padding(12.dp),
                color = if (on) c.accent else c.text, fontSize = 14.sp)
        }
    }
}
