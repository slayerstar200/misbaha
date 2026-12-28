package com.misbaha.app

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class HomeTab(val title: String) { SURA("سورة"), JUZ("جزء"), HIZB("الأحزاب"), MARKS("العلامات"), CONTENT("المحتوى") }

@Composable
private fun HomeBox(modifier: Modifier = Modifier, onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(modifier.clip(shape).background(HomeCard).border(1.dp, HomeLine, shape).clickable(onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center, content = content)
}

/** صفحة الفهرس. [onOpen] تفتح السورة على آية (من 0). */
@Composable
internal fun QuranHome(
    all: List<Sura>, bottom: PaddingValues, onOpen: (Int, Int) -> Unit, onDownloads: () -> Unit,
    onOpenAt: (Int, Int) -> Unit   // حزب أو جزء: الموضع المختار نفسه، دون تتبّع التلاوة
) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("quran", Context.MODE_PRIVATE) }
    val reciter = QuranPlayer.reciter
    val warsh = reciter.riwaya == "ورش"
    val keySuffix = if (warsh) "" else "_hafs"
    var tab by rememberSaveable { mutableStateOf(HomeTab.SURA) }
    var query by rememberSaveable { mutableStateOf("") }
    var ask by remember { mutableStateOf("") }          // "ayah" أو "page"
    var reciterMenu by remember { mutableStateOf(false) }
    val names = remember(all) { all.map { it.name } }
    val hits by produceState<List<Hit>>(emptyList(), query, all) {
        value = emptyList()
        if (query.trim().length >= 2) {
            delay(300)
            value = withContext(Dispatchers.Default) {
                runCatching { searchQuran(all, loadQuran(ctx, "hafs"), warsh, query) }.getOrDefault(emptyList())
            }
        }
    }
    val lastSura = all.firstOrNull { it.no == prefs.getInt("sura$keySuffix", 0) }
    val lastAyah = prefs.getInt("aya$keySuffix", 0)
    val marks = prefs.getStringSet("marks$keySuffix", emptySet())!!.mapNotNull { m ->
        val p = m.split(':').mapNotNull { it.toIntOrNull() }
        if (p.size == 2) p[0] to p[1] else null
    }.sortedWith(compareBy<Pair<Int, Int>>({ it.first }, { it.second }))

    Column(Modifier.fillMaxSize().background(HomeNight)) {
        LazyColumn(Modifier.weight(1f).padding(horizontal = 14.dp), state = rememberLazyListState(),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Text("القرآن الكريم", Modifier.fillMaxWidth().padding(vertical = 10.dp), color = MushafText,
                    fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Box(Modifier.fillMaxWidth()) {
                    val shape = RoundedCornerShape(12.dp)
                    Column(Modifier.fillMaxWidth().padding(top = 28.dp).clip(shape).background(HomeCard)
                        .border(1.dp, HomeLine, shape).padding(start = 18.dp, end = 18.dp, top = 62.dp, bottom = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FlowerMark()
                            Text("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", Modifier.weight(1f), color = Gold, fontSize = 25.sp,
                                fontFamily = ThuluthFont, textAlign = TextAlign.Center)
                            FlowerMark()
                        }
                        Box(Modifier.padding(vertical = 6.dp).size(width = 18.dp, height = 3.dp)
                            .clip(RoundedCornerShape(2.dp)).background(Gold))
                        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Emerald)
                            .clickable { if (lastSura != null) onOpen(lastSura.no, lastAyah) else onOpen(1, 0) }
                            .padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                            Text("ابدأ القراءة", color = MushafText, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        }
                        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (r in listOf("ورش", "حفص")) {
                                val on = r == reciter.riwaya
                                val pill = RoundedCornerShape(10.dp)
                                Box(Modifier.weight(1f).clip(pill).background(if (on) Gold else HomeCard)
                                    .border(1.dp, Gold, pill)
                                    .clickable { QuranPlayer.selectRiwaya(ctx, r) }
                                    .padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                                    Text("مصحف $r", color = if (on) HomeNight else MushafText,
                                        fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Box {
                            Text("القارئ: ${reciter.title}  ▾",
                                Modifier.clickable { reciterMenu = true }.padding(8.dp), color = MushafMuted, fontSize = 12.sp)
                            DropdownMenu(reciterMenu, { reciterMenu = false }) {
                                for (r in Reciter.values().filter { it.riwaya == reciter.riwaya }) DropdownMenuItem(
                                    text = { Text("${r.title} — ${r.riwaya}" + if (r.tracked) "" else " (استماع فقط)") },
                                    onClick = { reciterMenu = false; QuranPlayer.select(ctx, r) })
                            }
                        }
                    }
                    OpenBook(Modifier.align(Alignment.TopCenter))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    val shape = RoundedCornerShape(12.dp)
                    Row(Modifier.weight(1f).clip(shape).background(HomeCard).border(1.dp, HomeLine, shape)
                        .padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        GlyphIcon(Glyph.SEARCH, MushafMuted, 18)
                        Box(Modifier.weight(1f).padding(start = 8.dp)) {
                            if (query.isEmpty()) Text("ابحث عن كلمة في القرآن الكريم", color = MushafMuted, fontSize = 12.sp, maxLines = 1)
                            BasicTextField(query, { query = it }, singleLine = true,
                                textStyle = TextStyle(color = MushafText, fontSize = 14.sp), cursorBrush = SolidColor(Gold),
                                modifier = Modifier.fillMaxWidth())
                        }
                        if (query.isNotEmpty()) Text("✕", Modifier.clickable { query = "" }, color = MushafMuted)
                    }
                    HomeBox(onClick = { ask = "ayah" }) { Text("الآية", color = MushafText, fontSize = 13.sp) }
                    HomeBox(onClick = { ask = "page" }) { Text("الصفحة", color = MushafText, fontSize = 13.sp) }
                }
            }
            if (query.trim().length >= 2) {
                item { Text(if (hits.isEmpty()) "لا نتائج بعد" else "النتائج: ${hits.size}" + if (hits.size == 100) "+" else "",
                    color = MushafMuted, fontSize = 12.sp) }
                items(hits) { h ->
                    HomeBox(Modifier.fillMaxWidth(), onClick = { onOpen(h.sura, h.ayah) }) {
                        Column(Modifier.weight(1f)) {
                            Text("سورة ${names.getOrElse(h.sura - 1) { "" }} • الآية ${h.ayah + 1}", color = Gold, fontSize = 13.sp)
                            Text(h.text, color = MushafText, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            } else {
                item {
                    Row(Modifier.fillMaxWidth()) {
                        for (t in HomeTab.values()) Column(Modifier.weight(1f).clickable { tab = t },
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(t.title, Modifier.padding(vertical = 10.dp), color = if (t == tab) Gold else MushafMuted,
                                fontSize = 15.sp, fontWeight = if (t == tab) FontWeight.Bold else FontWeight.Normal)
                            Box(Modifier.fillMaxWidth().height(if (t == tab) 3.dp else 1.dp)
                                .background(if (t == tab) Gold else HomeLine))
                        }
                    }
                }
                when (tab) {
                    HomeTab.SURA -> items(all, key = { "s${it.no}" }) { s ->
                        HomeBox(Modifier.fillMaxWidth(), onClick = { onOpen(s.no, 0) }) {
                            SuraStar(s.no)
                            Text(s.name, Modifier.weight(1f).padding(horizontal = 14.dp), color = MushafText,
                                fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            Text("${kind(s.no)} • ${s.ayat.size} ${if (s.ayat.size <= 10) "آيات" else "آية"}",
                                color = MushafMuted, fontSize = 13.sp)
                            Spacer(Modifier.width(14.dp))
                            GlyphIcon(Glyph.NEXT, MushafText, 16)
                        }
                    }
                    HomeTab.JUZ -> items((1..30).toList(), key = { "j$it" }) { j ->
                        val start = juzStart(j, warsh)
                        HomeBox(Modifier.fillMaxWidth(), onClick = { start.let { onOpenAt(it.first, it.second) } }) {
                            SuraStar(j)
                            Text("الجزء $j", Modifier.weight(1f).padding(horizontal = 14.dp), color = MushafText, fontSize = 18.sp)
                            Text("${names[start.first - 1]} • ${start.second + 1}", color = MushafMuted, fontSize = 13.sp)
                        }
                    }
                    HomeTab.HIZB -> items((1..30).toList(), key = { "h$it" }) { j ->
                        JuzQuarters(j, all, if (warsh) rubWarsh else rubHafs, onOpenAt)
                    }
                    HomeTab.MARKS -> {
                        if (marks.isEmpty()) item { Text("لا علامات بعد: اضغط مطولاً على آية.", color = MushafMuted) }
                        items(marks, key = { "m${it.first}:${it.second}" }) { (s, a) ->
                            HomeBox(Modifier.fillMaxWidth(), onClick = { onOpen(s, a) }) {
                                GlyphIcon(Glyph.BOOKMARK, Gold)
                                Text("سورة ${names.getOrElse(s - 1) { "" }} • الآية ${a + 1}",
                                    Modifier.weight(1f).padding(horizontal = 14.dp), color = MushafText, fontSize = 16.sp)
                            }
                        }
                    }
                    HomeTab.CONTENT -> item {
                        HomeBox(Modifier.fillMaxWidth(), onClick = onDownloads) {
                            GlyphIcon(Glyph.DOWNLOAD, Gold)
                            Text("تحميل التفاسير والتلاوة للعمل دون إنترنت",
                                Modifier.weight(1f).padding(horizontal = 14.dp), color = MushafText, fontSize = 15.sp)
                        }
                    }
                }
            }
            item {
                // نسبة المصدر شرط رخصة CC BY-NC 4.0
                Text("توقيت الآيات: زاد المسلم (CC BY-NC 4.0)\ngithub.com/Ah-Bassiouny/zad-quran-data\n" +
                    "Quran Ayah Timestamps — Quranically / Sandala Labs (CC BY 4.0)\ngithub.com/wsyedr/quran-ayah-timestamps",
                    Modifier.fillMaxWidth().padding(8.dp), color = MushafMuted.copy(alpha = 0.6f), fontSize = 10.sp,
                    textAlign = TextAlign.Center)
            }
        }
        val readAt = prefs.getLong("readAt", 0L)
        Column(Modifier.fillMaxWidth().padding(top = 8.dp).padding(bottom = bottom.calculateBottomPadding()),
            horizontalAlignment = Alignment.CenterHorizontally) {
            if (readAt > 0) {
                val minutes = ((System.currentTimeMillis() - readAt) / 60_000).coerceAtLeast(0)
                val ago = when {
                    minutes < 1 -> "منذ لحظات"
                    minutes < 60 -> "منذ $minutes دقيقة"
                    minutes < 1440 -> "منذ ${minutes / 60} ساعة"
                    else -> "منذ ${minutes / 1440} يوم"
                }
                Text("آخر مرة قرأت القرآن $ago", color = Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(DateTimeFormatter.ofPattern("EEEE - d / M / yyyy - HH:mm", Locale("ar", "MA"))
                    .format(Instant.ofEpochMilli(readAt).atZone(ZoneId.systemDefault())), color = MushafMuted, fontSize = 12.sp)
            }
        }
    }

    if (ask.isNotEmpty()) GoToDialog(ask == "page", all, onDismiss = { ask = "" }) { s, a -> ask = ""; onOpen(s, a) }
}

/** الانتقال إلى آية (سورة ورقم) أو إلى صفحة المصحف. */
@Composable
private fun GoToDialog(page: Boolean, all: List<Sura>, onDismiss: () -> Unit, onGo: (Int, Int) -> Unit) {
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    val numbers = KeyboardOptions(keyboardType = KeyboardType.Number)
    val target: Pair<Int, Int>? = if (page) {
        val p = first.toIntOrNull()
        if (p == null) null else firstAyah(all) { s, i -> s.pages[i] == p }
    } else {
        val s = all.getOrNull((first.toIntOrNull() ?: 0) - 1)
        val a = second.toIntOrNull() ?: 1
        if (s != null && a in 1..s.ayat.size) s.no to (a - 1) else null
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (page) "الانتقال إلى صفحة" else "الانتقال إلى آية") },
        text = {
            Column {
                OutlinedTextField(first, { first = it }, singleLine = true, keyboardOptions = numbers,
                    label = { Text(if (page) "رقم الصفحة (1–604)" else "رقم السورة (1–114)") })
                if (!page) OutlinedTextField(second, { second = it }, singleLine = true, keyboardOptions = numbers,
                    label = { Text("رقم الآية") })
            }
        },
        confirmButton = { TextButton(enabled = target != null, onClick = { target?.let { onGo(it.first, it.second) } }) { Text("انتقال") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
