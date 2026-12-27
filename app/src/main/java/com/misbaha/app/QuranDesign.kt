package com.misbaha.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

internal val MushafNight = Color(0xFF06150F)
internal val MushafPanel = Color(0xFF0B2118)
internal val MushafText = Color(0xFFF6F2E6)
internal val MushafMuted = Color(0xFFAFBDB4)
internal val Gold = Color(0xFFE6C46A)
internal val Emerald = Color(0xFF18A879)
private val Orange = Color(0xFFF28C28)

/** ألوان المصحف ثابتة (داكنة) للقوائم المنسدلة والنوافذ أيضاً. */
@Composable
internal fun MushafTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(primary = Gold, onPrimary = MushafNight, surface = MushafPanel,
            onSurface = MushafText, background = MushafNight, onBackground = MushafText),
        typography = MaterialTheme.typography
    ) { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl, content = content) }
}

private fun DrawScope.flower(center: Offset, r: Float) {
    drawCircle(MushafNight, r, center)
    for (a in listOf(0f, 90f, 180f, 270f)) rotate(a, center) {
        drawOval(Gold, Offset(center.x - r * 0.28f, center.y - r), Size(r * 0.56f, r * 0.9f))
    }
    for (a in listOf(45f, 135f, 225f, 315f)) rotate(a, center) {
        drawOval(Orange, Offset(center.x - r * 0.16f, center.y - r * 0.75f), Size(r * 0.32f, r * 0.6f))
    }
    drawCircle(Orange, r * 0.28f, center)
}

/** إطار المصحف: خطان ذهبيان وزهرة في كل ركن. يُرسم خلف النص فلا يغطيه. */
internal fun Modifier.mushafFrame(): Modifier = drawBehind {
    for ((inset, width) in listOf(6.dp.toPx() to 2.dp.toPx(), 11.dp.toPx() to 1.dp.toPx()))
        drawRect(Gold.copy(alpha = 0.6f), Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset),
            style = Stroke(width))
    val c = 10.dp.toPx()
    for (x in listOf(c, size.width - c)) for (y in listOf(c, size.height - c)) flower(Offset(x, y), c)
}

/** ترويسة السورة: اسمها بين دائرتي الترتيب وعدد الآيات. */
@Composable
internal fun SuraBanner(name: String, no: Int, count: Int) {
    Row(Modifier.fillMaxWidth().height(84.dp).drawBehind {
        val gold = Gold.copy(alpha = 0.8f)
        var x = 8.dp.toPx()
        while (x < size.width - 4.dp.toPx()) {
            for (y in listOf(3.dp.toPx(), size.height - 3.dp.toPx())) drawCircle(gold, 2.dp.toPx(), Offset(x, y))
            x += 10.dp.toPx()
        }
        val top = 10.dp.toPx()
        drawRoundRect(gold, Offset(0f, top), Size(size.width, size.height - 2 * top), CornerRadius(14.dp.toPx()),
            style = Stroke(1.5.dp.toPx()))
    }.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        BannerMedal("ترتيب", no)
        Text("سورة $name", Modifier.weight(1f), color = Gold, fontSize = 24.sp, fontFamily = ThuluthFont,
            textAlign = TextAlign.Center, maxLines = 1)
        BannerMedal("آيات", count)
    }
}

@Composable
private fun BannerMedal(label: String, value: Int) {
    Column(Modifier.size(56.dp).clip(CircleShape).background(MushafPanel).border(1.5.dp, Gold, CircleShape),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(label, color = MushafText, fontSize = 10.sp, lineHeight = 14.sp)
        Text("$value", color = MushafText, fontSize = 12.sp, lineHeight = 16.sp)
    }
}

@Composable
internal fun MushafChip(text: String, modifier: Modifier = Modifier, on: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(modifier.heightIn(min = 40.dp).clip(shape).background(if (on) Emerald.copy(alpha = 0.3f) else MushafPanel)
        .border(1.dp, Gold.copy(alpha = if (on) 1f else 0.55f), shape).clickable(enabled = enabled, onClick = onClick)
        .padding(horizontal = 8.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
        Text(text, color = if (enabled) MushafText else MushafMuted, fontSize = 12.sp, maxLines = 1,
            overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun PlayButton(playing: Boolean, side: Int, onClick: () -> Unit) {
    Canvas(Modifier.size(side.dp).clip(CircleShape).background(Emerald).border(1.5.dp, Gold, CircleShape)
        .clickable(onClick = onClick).semantics { contentDescription = if (playing) "إيقاف مؤقت" else "تشغيل" }) {
        val w = size.width
        if (playing) for (x in listOf(0.34f, 0.55f)) drawRect(Color.White, Offset(w * x, w * 0.3f), Size(w * 0.11f, w * 0.4f))
        else drawPath(Path().apply { moveTo(w * 0.38f, w * 0.28f); lineTo(w * 0.73f, w * 0.5f); lineTo(w * 0.38f, w * 0.72f); close() }, Color.White)
    }
}

private fun clockText(ms: Int): String {
    val s = ms / 1000
    val h = s / 3600
    val rest = (s / 60 % 60).toString().padStart(2, '0') + ":" + (s % 60).toString().padStart(2, '0')
    return if (h > 0) "$h:$rest" else rest
}

/** مشغّل مستقل أسفل الشاشة. [sura] السورة المفتوحة، و[ayah] الآية المتلوّة (من 0) أو -1. */
@Composable
internal fun QuranPlayerBar(
    modifier: Modifier, sura: Int, names: List<String>, ayah: Int,
    tracking: Boolean, trackingAvailable: Boolean, onTracking: (Boolean) -> Unit,
    onPlay: () -> Unit, onSura: (Int) -> Unit
) {
    val ctx = LocalContext.current
    var pos by remember { mutableIntStateOf(0) }
    var drag by remember { mutableStateOf<Float?>(null) }
    var showVolume by remember { mutableStateOf(false) }
    var reciterMenu by remember { mutableStateOf(false) }
    var suraMenu by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { while (true) { pos = QuranPlayer.position; delay(500) } }
    val mine = QuranPlayer.sura == sura
    val total = if (mine) QuranPlayer.duration else 0
    val now = if (mine) pos else 0
    val reciter = QuranPlayer.reciter
    val compact = LocalConfiguration.current.screenHeightDp < 500
    val key = Downloads.key(reciter, sura)
    LaunchedEffect(key) { Downloads.refresh(ctx, reciter, sura) }
    val saved = Downloads.status[key]
    val shape = RoundedCornerShape(20.dp)

    Column(modifier.fillMaxWidth().clip(shape).background(MushafPanel).border(1.dp, Gold.copy(alpha = 0.7f), shape)
        .padding(horizontal = 10.dp, vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PlayButton(mine && QuranPlayer.playing, 46) { if (mine) QuranPlayer.toggle(ctx) else onPlay() }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Slider(
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp).height(32.dp),
                    enabled = total > 0,
                    value = drag ?: if (total > 0) now.toFloat() / total else 0f,
                    onValueChange = { drag = it },
                    onValueChangeFinished = { drag?.let { QuranPlayer.seek((it * total).toInt()); pos = (it * total).toInt() }; drag = null },
                    colors = SliderDefaults.colors(thumbColor = Gold, activeTrackColor = Gold, inactiveTrackColor = Color.White.copy(alpha = 0.25f))
                )
                Text("${clockText(now)} / ${clockText(total)}", color = MushafText, fontSize = 11.sp)
            }
            Spacer(Modifier.width(6.dp))
            MushafChip("🔊", on = showVolume) { showVolume = !showVolume }
        }
        if (showVolume) Slider(value = QuranPlayer.volume, onValueChange = { QuranPlayer.setLevel(it) },
            modifier = Modifier.height(32.dp),
            colors = SliderDefaults.colors(thumbColor = Emerald, activeTrackColor = Emerald))
        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                when {
                    mine && QuranPlayer.error -> "تعذّر التشغيل: حمّل السورة أو تحقق من الإنترنت"
                    mine && QuranPlayer.loading -> "جارٍ التحميل…"
                    mine && ayah >= 0 -> "تُتلى الآن: الآية ${ayah + 1}"
                    else -> "سورة ${names.getOrElse(sura - 1) { "" }}"
                }, Modifier.weight(1f), color = if (mine && ayah >= 0) Gold else MushafMuted, fontSize = 12.sp, maxLines = 1)
            Text(
                when {
                    !trackingAvailable -> "التتبّع غير متوفر"
                    tracking -> "◉ تتبّع الآيات"
                    else -> "○ تتبّع الآيات"
                }, Modifier.clickable(enabled = trackingAvailable) { onTracking(!tracking) }.padding(6.dp),
                color = if (tracking && trackingAvailable) Emerald else MushafMuted, fontSize = 12.sp)
        }
        if (!compact) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.weight(1.3f)) {
                MushafChip("${reciter.title} (${reciter.riwaya}) ▾", Modifier.fillMaxWidth()) { reciterMenu = true }
                DropdownMenu(reciterMenu, { reciterMenu = false }) {
                    for (r in Reciter.values()) DropdownMenuItem(
                        text = { Text("${r.title} — ${r.riwaya}" + if (r.tracked) "" else " (استماع فقط)") },
                        onClick = { reciterMenu = false; QuranPlayer.select(ctx, r) })
                }
            }
            Box(Modifier.weight(1f)) {
                MushafChip("سورة ${names.getOrElse(sura - 1) { "" }} ▾", Modifier.fillMaxWidth()) { suraMenu = true }
                DropdownMenu(suraMenu, { suraMenu = false }, Modifier.heightIn(max = 360.dp)) {
                    names.forEachIndexed { i, n ->
                        DropdownMenuItem(text = { Text("${i + 1}. $n") }, onClick = { suraMenu = false; onSura(i + 1) })
                    }
                }
            }
            MushafChip(
                when (saved?.state) {
                    DownloadState.RUNNING -> "⏸ ${((saved?.fraction ?: 0f) * 100).toInt()}%"
                    DownloadState.PAUSED -> "⬇ استكمال"
                    DownloadState.DONE -> "✓ محمَّلة"
                    DownloadState.FAILED -> "↻ فشل"
                    else -> "⬇ تحميل"
                }, Modifier.weight(0.8f), enabled = saved?.state != DownloadState.DONE
            ) { if (saved?.state == DownloadState.RUNNING) Downloads.pause(key) else Downloads.download(ctx, reciter, sura) }
        }
    }
}
