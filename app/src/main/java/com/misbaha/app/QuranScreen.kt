package com.misbaha.app

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

private class Sura(val no: Int, val name: String, val ayat: List<String>)

/** النص من ملف مجمع الملك فهد كما هو، دون أي تعديل. */
private fun loadQuran(ctx: Context, file: String): List<Sura> {
    val raw = ctx.assets.open("quran/$file.json").bufferedReader().use { it.readText() }
    val a = JSONArray(raw.removePrefix("\uFEFF"))
    return (0 until a.length()).map { a.getJSONObject(it) }
        .groupBy { it.getInt("sura_no") }
        .map { (no, list) ->
            Sura(no, list[0].getString("sura_name_ar").trim(),
                list.sortedBy { it.getInt("aya_no") }.map { it.getString("aya_text") })
        }
        .sortedBy { it.no }
}

@Composable
fun QuranScreen() {
    val ctx = LocalContext.current
    val c = AppTheme.colors
    remember { QuranPlayer.restore(ctx) }
    val prefs = remember { ctx.getSharedPreferences("quran", Context.MODE_PRIVATE) }
    val reciter = QuranPlayer.reciter
    val mushaf = if (reciter.riwaya == "ورش") "warsh" else "hafs"
    val font = remember(mushaf) { FontFamily(Font("quran/$mushaf.ttf", ctx.assets)) }
    // لكل مصحف موضع قراءة خاص، لأن ترقيم الآيات يختلف
    val keySuffix = if (mushaf == "warsh") "" else "_hafs"
    val loaded by produceState<Pair<String, List<Sura>>?>(null, mushaf) {
        value = mushaf to withContext(Dispatchers.IO) { runCatching { loadQuran(ctx, mushaf) }.getOrDefault(emptyList()) }
    }
    val suras = loaded?.takeIf { it.first == mushaf }?.second
    var open by rememberSaveable { mutableIntStateOf(0) }
    var startAt by rememberSaveable { mutableIntStateOf(0) }
    var size by remember { mutableIntStateOf(prefs.getInt("size", 26)) }
    var query by rememberSaveable { mutableStateOf("") }
    var tracking by remember { mutableStateOf(prefs.getBoolean("tracking", true)) }
    var following by rememberSaveable { mutableStateOf(true) }   // false بعد التمرير اليدوي
    var heard by rememberSaveable { mutableIntStateOf(QuranPlayer.sura) }
    val loadedTimings by produceState<Pair<Reciter, AyahTimings?>?>(null, reciter) {
        value = reciter to withContext(Dispatchers.IO) { loadAyahTimings(ctx, reciter) }
    }
    // لا نستعمل أبداً توقيت القارئ السابق ريثما يُحمَّل الجديد
    val timingsReady = loadedTimings?.first == reciter
    val timings = loadedTimings?.takeIf { timingsReady }?.second
    // عند انتقال التلاوة إلى سورة أخرى ننتقل معها، إلا إن كان المستخدم يقرأ موضعاً آخر
    LaunchedEffect(QuranPlayer.sura) {
        val now = QuranPlayer.sura
        if (now != 0 && now != heard && tracking && following && open != 0 && open == heard) { startAt = 0; open = now }
        heard = now
    }
    val all = suras ?: run { Text("جارٍ التحميل…", Modifier.padding(24.dp), color = c.textMuted); return }
    if (all.isEmpty()) { Text("تعذّر تحميل المصحف.", Modifier.padding(24.dp), color = c.danger); return }
    val inset = LocalBottomInset.current
    val active = QuranPlayer.sura != 0
    val names = remember(all) { all.map { it.name } }
    val card = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.card)

    val sura = all.firstOrNull { it.no == open }
    // مشغّل ثابت ومنفصل أسفل الشاشة، لا يُدرج داخل نص السورة.
    val barVisible = active
    val showReturn = active && tracking && timings != null &&
        (sura?.no != QuranPlayer.sura || (!following && QuranPlayer.error))
    val bottom = PaddingValues(bottom = if (barVisible || showReturn) 12.dp else inset + 16.dp)
    // صفحة المصحف داكنة دائماً، مهما كانت سمة التطبيق
    Column(Modifier.fillMaxSize().then(if (sura != null) Modifier.background(MushafNight) else Modifier)) {
    Box(Modifier.weight(1f)) {
    if (sura == null) {
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = bottom,
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                QuranHero()
                ReciterPicker()
                val last = prefs.getInt("sura$keySuffix", 0)
                all.firstOrNull { it.no == last }?.let { s ->
                    TextButton(onClick = { startAt = prefs.getInt("aya$keySuffix", 0); open = s.no }) {
                        Text("متابعة القراءة: سورة ${s.name}، الآية ${prefs.getInt("aya$keySuffix", 0) + 1}")
                    }
                }
                OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                    placeholder = { Text("ابحث باسم السورة أو رقمها") })
            }
            val q = query.trim()
            items(all.filter { q.isEmpty() || it.name.contains(q) || it.no.toString() == q }, key = { it.no }) { s ->
                Row(card.clickable { startAt = 0; open = s.no }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    StarBadge(s.no)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text("سورة ${s.name}", color = c.text, fontSize = 19.sp)
                        Text("${s.ayat.size} آية", color = c.textMuted, fontSize = 12.sp)
                    }
                    PlayButton(QuranPlayer.sura == s.no && QuranPlayer.playing, 42) {
                        if (QuranPlayer.sura == s.no) QuranPlayer.toggle(ctx) else QuranPlayer.play(ctx, s.no, names)
                    }
                }
            }
            item {
                // نسبة المصدر شرط رخصة CC BY-NC 4.0
                Text("توقيت الآيات: زاد المسلم (CC BY-NC 4.0)\ngithub.com/Ah-Bassiouny/zad-quran-data\n" +
                    "Quran Ayah Timestamps — Quranically / Sandala Labs (CC BY 4.0)\ngithub.com/wsyedr/quran-ayah-timestamps",
                    Modifier.fillMaxWidth().padding(8.dp), color = c.textMuted, fontSize = 11.sp, textAlign = TextAlign.Center)
            }
        }
    } else {
        BackHandler { open = 0 }
        // العنصر 0 هو الترويسة، ثم الآيات
        val list = remember(sura.no) { androidx.compose.foundation.lazy.LazyListState(if (startAt == 0) 0 else startAt + 1) }
        LaunchedEffect(list) {
            snapshotFlow { list.firstVisibleItemIndex }.collect {
                prefs.edit().putInt("sura$keySuffix", sura.no).putInt("aya$keySuffix", (it - 1).coerceAtLeast(0)).apply()
            }
        }
        fun resize(d: Int) { size = (size + d).coerceIn(18, 44); prefs.edit().putInt("size", size).apply() }
        val recited = recitedAyah(timings, sura.no, sura.ayat.size, tracking)
        // وضع الآية الواحدة يشمل الاستعاذة والبسملة أيضاً، حتى لا تظهر السورة كاملة ثم تختفي
        val single = tracking && active && sura.no == QuranPlayer.sura && !QuranPlayer.error &&
            timings != null && timings.matches(sura.no, sura.ayat.size, QuranPlayer.duration)
        // قائمة مستقلة لكل آية متلوّة، فيبقى موضع القراءة في السورة كما هو
        val singleList = remember(sura.no, recited) { androidx.compose.foundation.lazy.LazyListState() }
        var lastHeard by remember(sura.no) { mutableIntStateOf(-1) }
        LaunchedEffect(single, recited) {
            if (single && recited >= 0) {
                lastHeard = recited
                prefs.edit().putInt("sura$keySuffix", sura.no).putInt("aya$keySuffix", recited).apply()
            } else if (!single && lastHeard >= 0) {
                list.scrollToItem(lastHeard + 1)   // بعد الإيقاف: نعود إلى حيث وصل القارئ
                lastHeard = -1
            }
        }
        LaunchedEffect(sura.no, tracking) { following = true }
        LaunchedEffect(list) {
            list.interactionSource.interactions.collect { if (it is DragInteraction.Start) following = false }
        }
        if (single) FollowAyah(singleList, timings, sura.no, recited, true, index = 1)
        else FollowAyah(list, timings, sura.no, recited, following)
        LazyColumn(Modifier.fillMaxSize()
            .padding(bottom = if (barVisible || showReturn) 0.dp else inset)
            .mushafFrame().padding(horizontal = 20.dp, vertical = 16.dp),
            state = if (single) singleList else list, contentPadding = PaddingValues(bottom = 8.dp)) {
            item {
                Column(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 14.dp)
                    .clip(RoundedCornerShape(18.dp)).background(Color(0xFF151512))
                    .border(1.dp, Color(0xFFB99A4A).copy(alpha = 0.8f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { open = 0 }) { Text("‹ السور", color = Color(0xFF28A77D)) }
                        Text("۞ سورة ${sura.name} ۞", Modifier.weight(1f), color = Color(0xFFE6C46A),
                            fontSize = 24.sp, fontFamily = ThuluthFont, textAlign = TextAlign.Center)
                        TextButton(onClick = { resize(-2) }) { Text("أ−", color = Color(0xFFE6C46A)) }
                        TextButton(onClick = { resize(2) }) { Text("أ+", color = Color(0xFFE6C46A)) }
                    }
                    Text("${sura.ayat.size} آية  •  ترتيب ${sura.no}", color = Color.LightGray, fontSize = 12.sp)
                    if (QuranPlayer.sura != sura.no) Row(Modifier.padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        PlayButton(false, 40) { following = true; QuranPlayer.play(ctx, sura.no, names) }
                        Text("استمع إلى السورة", Modifier.padding(horizontal = 10.dp), color = Color.White, fontSize = 13.sp)
                    }
                }
                if (sura.no != 1 && sura.no != 9) Text("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                    Modifier.fillMaxWidth().padding(vertical = 18.dp), color = Color(0xFFE6C46A), fontFamily = font,
                    fontSize = size.sp, lineHeight = (size * 2).sp, textAlign = TextAlign.Center)
            }
            if (single) {
                // وضع التلاوة: اعرض الآية التي ينطق بها القارئ فقط، لا بقية آيات السورة.
                item(key = "recited-ayah-${sura.no}-$recited") {
                    if (recited < 0) Text("تبدأ التلاوة…", Modifier.fillMaxWidth().padding(24.dp),
                        color = MushafMuted, fontSize = 14.sp, textAlign = TextAlign.Center)
                    else {
                        Text(sura.ayat[recited], Modifier.ayahHighlight(true), color = MushafText,
                            fontFamily = font, fontSize = size.sp, lineHeight = (size * 2).sp, textAlign = TextAlign.Center)
                        Text("الآية ${recited + 1} من ${sura.ayat.size}", Modifier.fillMaxWidth().padding(top = 8.dp),
                            color = MushafMuted, fontSize = 12.sp, textAlign = TextAlign.Center)
                    }
                }
            } else {
                items(sura.ayat.size) { i ->
                    Text(sura.ayat[i], Modifier.ayahHighlight(i == recited), color = MushafText,
                        fontFamily = font, fontSize = size.sp, lineHeight = (size * 2).sp, textAlign = TextAlign.Center)
                }
            }
        }
    }
    }
    // صف مستقل أسفل المصحف، حتى لا يحجب أي آية
    if (showReturn) TextButton(
        onClick = { following = true; if (open != QuranPlayer.sura) { startAt = 0; open = QuranPlayer.sura } },
        Modifier.fillMaxWidth().padding(bottom = if (barVisible) 0.dp else inset)
    ) { Text("↩ العودة إلى الآية التي تُتلى", color = Color(0xFF28A77D)) }
    if (barVisible) QuranPlayerBar(
        Modifier.padding(start = 12.dp, end = 12.dp, bottom = inset + 8.dp),
        tracking = tracking, trackingAvailable = reciter.tracked && (!timingsReady || timings != null),
        onTracking = { tracking = it; prefs.edit().putBoolean("tracking", it).apply() })
    }
}
