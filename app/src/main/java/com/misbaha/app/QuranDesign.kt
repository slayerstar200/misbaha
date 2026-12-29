package com.misbaha.app

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import android.widget.Toast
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

/** ألوان المصحف ثابتة (داكنة) للقوائم المنسدلة والنوافذ أيضاً. */
@Composable
internal fun MushafTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = (if (AppTheme.colors.dark) darkColorScheme() else androidx.compose.material3.lightColorScheme()).copy(
            primary = Gold, onPrimary = OnGold, surface = MushafPanel,
            onSurface = MushafText, surfaceContainer = MushafPanel, surfaceContainerHigh = MushafPanel,
            surfaceContainerLow = MushafPanel, onSurfaceVariant = MushafMuted, background = MushafNight, onBackground = MushafText),
        typography = MaterialTheme.typography
    ) { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl, content = content) }
}

/** ترويسة السورة: صفّا معيّنات، ولوحة بأطراف مقوّسة، ودائرتا الترتيب وعدد الآيات. */
@Composable
internal fun SuraBanner(name: String, no: Int, count: Int) {
    Row(Modifier.fillMaxWidth().height(92.dp).drawBehind {
        var x = 6.dp.toPx()
        while (x < size.width - 4.dp.toPx()) {
            for (y in listOf(5.dp.toPx(), size.height - 5.dp.toPx())) {
                val c = Offset(x, y)
                rotate(45f, c) { drawRect(Gold, Offset(x - 2.dp.toPx(), y - 2.dp.toPx()), Size(4.dp.toPx(), 4.dp.toPx())) }
                drawCircle(Gold, 1.dp.toPx(), Offset(x + 6.dp.toPx(), y))
            }
            x += 12.dp.toPx()
        }
        fun panel(inset: Float) = Path().apply {
            val top = 13.dp.toPx() + inset
            val bottom = size.height - 13.dp.toPx() - inset
            val left = 36.dp.toPx() + inset
            val right = size.width - left
            val mid = size.height / 2
            moveTo(left + 16.dp.toPx(), top); lineTo(right - 16.dp.toPx(), top)
            quadraticBezierTo(right - 14.dp.toPx(), mid - 12.dp.toPx(), right, mid)
            quadraticBezierTo(right - 14.dp.toPx(), mid + 12.dp.toPx(), right - 16.dp.toPx(), bottom)
            lineTo(left + 16.dp.toPx(), bottom)
            quadraticBezierTo(left + 14.dp.toPx(), mid + 12.dp.toPx(), left, mid)
            quadraticBezierTo(left + 14.dp.toPx(), mid - 12.dp.toPx(), left + 16.dp.toPx(), top)
            close()
        }
        drawPath(panel(0f), Gold, style = Stroke(2.dp.toPx()))
        drawPath(panel(5.dp.toPx()), Gold.copy(alpha = 0.6f), style = Stroke(1.dp.toPx()))
    }.padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        BannerMedal("ترتيب", no)
        Text("سورة $name", Modifier.weight(1f), color = GoldSoft, fontSize = 25.sp, fontFamily = ThuluthFont,
            textAlign = TextAlign.Center, maxLines = 1)
        BannerMedal("آيات", count)
    }
}

@Composable
private fun BannerMedal(label: String, value: Int) {
    Column(Modifier.size(62.dp).clip(CircleShape).background(MushafNight).border(1.5.dp, Gold, CircleShape)
        .drawBehind {
            for (i in 0 until 28) rotate(i * 360f / 28) { drawCircle(Gold, 1.2.dp.toPx(), Offset(center.x, 5.dp.toPx())) }
        },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(label, color = MushafText, fontSize = 11.sp, lineHeight = 15.sp)
        Text("$value", color = MushafText, fontSize = 12.sp, lineHeight = 16.sp)
    }
}

/** بطاقة ذهبية الحواف: أيقونة وسطر أو سطران. */
@Composable
internal fun GoldCard(
    modifier: Modifier = Modifier, on: Boolean = false, glyph: Glyph? = null, tint: Color = Gold,
    title: String = "", subtitle: String = "", onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Row(modifier.heightIn(min = 40.dp).clip(shape).background(if (on) Emerald.copy(alpha = 0.3f) else MushafPanel)
        .border(1.dp, Gold.copy(alpha = if (on) 1f else 0.65f), shape).clickable(onClick = onClick)
        .semantics { if (title.isEmpty()) contentDescription = glyph?.name ?: "" }
        .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        if (glyph != null) GlyphIcon(glyph, tint, 20)
        if (title.isNotEmpty()) Column(Modifier.padding(start = if (glyph != null) 6.dp else 0.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, color = MushafText, fontSize = 13.sp, lineHeight = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotEmpty()) Text(subtitle, color = MushafText, fontSize = 12.sp, lineHeight = 15.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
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

/** مشغّل بسطر واحد (40dp). [sura] السورة المفتوحة. */
@Composable
internal fun QuranPlayerBar(
    modifier: Modifier, sura: Int, names: List<String>,
    onPlay: () -> Unit, onSura: (Int) -> Unit
) {
    val ctx = LocalContext.current
    var pos by remember { mutableIntStateOf(0) }
    var volumeMenu by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var page by remember { mutableStateOf("") }   // "" الرئيسية، "reciter"، "sura"
    LaunchedEffect(Unit) { while (true) { pos = QuranPlayer.position; delay(500) } }
    val mine = QuranPlayer.sura == sura
    val total = if (mine) QuranPlayer.duration else 0
    val now = if (mine) pos else 0
    val reciter = QuranPlayer.reciter
    val key = Downloads.key(reciter, sura)
    LaunchedEffect(key) { Downloads.refresh(ctx, reciter, sura) }
    val saved = Downloads.status[key]
    val failed = mine && QuranPlayer.error
    LaunchedEffect(failed) {
        if (failed) Toast.makeText(ctx, "تعذّر التشغيل: حمّل السورة أو تحقق من الإنترنت", Toast.LENGTH_LONG).show()
    }
    val shape = RoundedCornerShape(12.dp)

    Row(modifier.fillMaxWidth().height(40.dp).clip(shape).background(MushafPanel)
        .border(1.dp, Gold.copy(alpha = 0.7f), shape).padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically) {
        PlayButton(mine && (QuranPlayer.playing || QuranPlayer.loading && QuranPlayer.wantPlay), 30) {
            if (mine) QuranPlayer.toggle(ctx) else onPlay()
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            ThinProgress(now, total, Modifier.weight(1f).padding(horizontal = 8.dp)) {
                QuranPlayer.seek(it); pos = it
            }
            Text(when {
                failed -> "خطأ"
                mine && QuranPlayer.loading -> "…"
                else -> "${clockText(now)} / ${clockText(total)}"
            }, color = MushafText, fontSize = 10.sp, maxLines = 1)
        }
        Box {
            Box(Modifier.size(34.dp, 38.dp).clickable { volumeMenu = true }
                .semantics { contentDescription = "مستوى الصوت" }, contentAlignment = Alignment.Center) {
                GlyphIcon(Glyph.SPEAKER, Gold, 20)
            }
            DropdownMenu(volumeMenu, { volumeMenu = false }) {
                Slider(value = QuranPlayer.volume, onValueChange = { QuranPlayer.setLevel(it) },
                    modifier = Modifier.width(200.dp).padding(horizontal = 12.dp),
                    colors = SliderDefaults.colors(thumbColor = Emerald, activeTrackColor = Emerald))
            }
        }
        Box {
            Box(Modifier.size(34.dp, 38.dp).clickable { page = ""; menu = true }
                .semantics { contentDescription = "القارئ والسورة والتحميل" }, contentAlignment = Alignment.Center) {
                Text("⋮", color = Gold, fontSize = 22.sp)
            }
            DropdownMenu(menu, { menu = false }, Modifier.heightIn(max = 360.dp)) {
                    when (page) {
                        "reciter" -> Reciter.values().forEach { r -> DropdownMenuItem(
                            text = { Text((if (r == reciter) "✓ " else "") + r.title + if (r.tracked) "" else " (استماع فقط)") },
                            onClick = { menu = false; QuranPlayer.select(ctx, r) }) }
                        "sura" -> names.forEachIndexed { i, n ->
                            DropdownMenuItem(text = { Text("${i + 1}. $n") }, onClick = { menu = false; onSura(i + 1) })
                        }
                        else -> {
                            DropdownMenuItem(text = { Text("القارئ: ${reciter.title}") }, onClick = { page = "reciter" })
                            DropdownMenuItem(text = { Text("السورة: ${names.getOrElse(sura - 1) { "" }}") },
                                onClick = { page = "sura" })
                            DropdownMenuItem(text = {
                                Text(when (saved?.state) {
                                    DownloadState.RUNNING -> "إيقاف التحميل ${((saved?.fraction ?: 0f) * 100).toInt()}%"
                                    DownloadState.PAUSED -> "استكمال التحميل"
                                    DownloadState.DONE -> "✓ السورة محمَّلة"
                                    DownloadState.FAILED -> "فشل التحميل، أعد المحاولة"
                                    else -> "تحميل السورة دون إنترنت"
                                })
                            }, onClick = {
                                if (saved?.state == DownloadState.RUNNING) Downloads.pause(key)
                                else if (saved?.state != DownloadState.DONE) Downloads.download(ctx, reciter, sura)
                            })
                        }
                    }
            }
        }
    }
}

/** خط تقدم رفيع (3dp) بمساحة لمس بارتفاع الشريط: نقر أو سحب للتقديم. */
@Composable
private fun ThinProgress(now: Int, total: Int, modifier: Modifier, onSeek: (Int) -> Unit) {
    var drag by remember { mutableStateOf<Float?>(null) }
    val part = drag ?: if (total > 0) (now.toFloat() / total).coerceIn(0f, 1f) else 0f
    Canvas(modifier.height(38.dp)
        .semantics {
            contentDescription = "موضع التلاوة"
            progressBarRangeInfo = ProgressBarRangeInfo(part, 0f..1f)
            if (total > 0) setProgress { onSeek((it.coerceIn(0f, 1f) * total).toInt()); true }
        }
        .pointerInput(total) {
            if (total > 0) detectTapGestures { onSeek((it.x / size.width * total).toInt()) }
        }
        .pointerInput(total) {
            if (total > 0) detectHorizontalDragGestures(
                onDragEnd = { drag?.let { onSeek((it * total).toInt()) }; drag = null },
                onDragCancel = { drag = null }
            ) { change, _ -> drag = (change.position.x / size.width).coerceIn(0f, 1f) }
        }) {
        val y = center.y
        val x = size.width * part
        drawLine(MushafText.copy(alpha = 0.25f), Offset(0f, y), Offset(size.width, y), 3.dp.toPx(), StrokeCap.Round)
        drawLine(Gold, Offset(0f, y), Offset(x, y), 3.dp.toPx(), StrokeCap.Round)
        drawCircle(Gold, 4.dp.toPx(), Offset(x, y))
    }
}
