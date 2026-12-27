package com.misbaha.app

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray

private class Sura(val no: Int, val name: String, val ayat: List<String>, val page: String)

/** السور المدنية في المصحف. */
private val medinan = setOf(2, 3, 4, 5, 8, 9, 13, 22, 24, 33, 47, 48, 49, 55, 57, 58, 59, 60, 61, 62, 63, 64, 65, 66, 76, 98, 99, 110)

/** النص من ملف مجمع الملك فهد كما هو، دون أي تعديل. */
private fun loadQuran(ctx: Context, file: String): List<Sura> {
    val raw = ctx.assets.open("quran/$file.json").bufferedReader().use { it.readText() }
    val a = JSONArray(raw.removePrefix("\uFEFF"))
    return (0 until a.length()).map { a.getJSONObject(it) }
        .groupBy { it.getInt("sura_no") }
        .map { (no, list) ->
            val ayat = list.sortedBy { it.getInt("aya_no") }
            Sura(no, list[0].getString("sura_name_ar").trim(), ayat.map { it.getString("aya_text") },
                ayat[0].optString("page"))
        }
        .sortedBy { it.no }
}

/** آية واحدة: الضغط المطوّل يفتح نافذة معلوماتها. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AyahText(text: String, on: Boolean, font: FontFamily, size: Int, align: TextAlign, onLong: () -> Unit) {
    Text(text, Modifier.ayahHighlight(on).combinedClickable(onClick = {}, onLongClick = onLong),
        color = MushafText, fontFamily = font, fontSize = size.sp, lineHeight = (size * 2).sp, textAlign = align)
}

@Composable
fun QuranScreen() {
    MushafTheme { Box(Modifier.fillMaxSize().background(MushafNight)) { Mushaf() } }
}

@Composable
private fun Mushaf() {
    val ctx = LocalContext.current
    remember { QuranPlayer.restore(ctx) }
    val prefs = remember { ctx.getSharedPreferences("quran", Context.MODE_PRIVATE) }
    val reciter = QuranPlayer.reciter
    val warsh = reciter.riwaya == "ورش"
    val mushaf = if (warsh) "warsh" else "hafs"
    val font = remember(mushaf) { FontFamily(Font("quran/$mushaf.ttf", ctx.assets)) }
    // لكل مصحف موضع قراءة وعلامات خاصة، لأن ترقيم الآيات يختلف
    val keySuffix = if (warsh) "" else "_hafs"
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
    var browse by rememberSaveable { mutableStateOf(false) }     // تصفّح السورة كاملة أثناء التلاوة
    var heard by rememberSaveable { mutableIntStateOf(QuranPlayer.sura) }
    var downloads by rememberSaveable { mutableStateOf(false) }
    var sheet by rememberSaveable { mutableIntStateOf(-1) }      // آية النافذة (من 0)
    var tafsir by remember { mutableStateOf(Tafsir.values().firstOrNull { it.name == prefs.getString("tafsir", "") } ?: Tafsir.KATHIR) }
    var bookmarks by remember(mushaf) { mutableStateOf(prefs.getStringSet("marks$keySuffix", emptySet())!!.toSet()) }
    var marksMenu by remember { mutableStateOf(false) }
    var jump by remember { mutableIntStateOf(-1) }              // انتقال إلى علامة
    var autoScroll by remember { mutableStateOf(false) }
    val tall = LocalConfiguration.current.screenHeightDp >= 700
    var tools by rememberSaveable { mutableStateOf(prefs.getBoolean("tools", tall)) }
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
    val all = suras ?: run { Text("جارٍ التحميل…", Modifier.padding(24.dp), color = MushafMuted); return }
    if (all.isEmpty()) { Text("تعذّر تحميل المصحف.", Modifier.padding(24.dp), color = Gold); return }
    val inset = LocalBottomInset.current
    val names = remember(all) { all.map { it.name } }

    if (downloads) {
        DownloadsScreen(names, PaddingValues(bottom = inset + 16.dp)) { downloads = false }
        return
    }

    val sura = all.firstOrNull { it.no == open }
    if (sura == null) {
        val active = QuranPlayer.sura != 0
        Column(Modifier.fillMaxSize()) {
            LazyColumn(Modifier.weight(1f).padding(horizontal = 14.dp),
                contentPadding = PaddingValues(bottom = if (active) 8.dp else inset + 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Text("القرآن الكريم", Modifier.fillMaxWidth().padding(top = 10.dp), color = Gold, fontSize = 32.sp,
                        fontFamily = ThuluthFont, textAlign = TextAlign.Center)
                    Text(if (warsh) "المصحف برواية ورش عن نافع" else "المصحف برواية حفص عن عاصم",
                        Modifier.fillMaxWidth().padding(bottom = 8.dp), color = MushafMuted, fontSize = 13.sp, textAlign = TextAlign.Center)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (riwaya in listOf("ورش", "حفص")) MushafChip("مصحف $riwaya", Modifier.weight(1f), on = riwaya == reciter.riwaya) {
                            if (riwaya != reciter.riwaya) QuranPlayer.select(ctx, Reciter.values().first { it.riwaya == riwaya })
                        }
                    }
                    for (r in Reciter.values().filter { it.riwaya == reciter.riwaya }) Text(
                        (if (r == reciter) "◉ " else "○ ") + r.title + if (r.tracked) " (مع تتبّع الآيات)" else " (استماع فقط)",
                        Modifier.fillMaxWidth().clickable { QuranPlayer.select(ctx, r) }.padding(10.dp),
                        color = if (r == reciter) Gold else MushafText, fontSize = 14.sp)
                    MushafChip("⬇ المحتوى دون إنترنت (التفاسير والتلاوة)", Modifier.fillMaxWidth()) { downloads = true }
                    val last = prefs.getInt("sura$keySuffix", 0)
                    all.firstOrNull { it.no == last }?.let { s ->
                        TextButton(onClick = { startAt = prefs.getInt("aya$keySuffix", 0); open = s.no }) {
                            Text("متابعة القراءة: سورة ${s.name}، الآية ${prefs.getInt("aya$keySuffix", 0) + 1}")
                        }
                    }
                    OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().padding(top = 6.dp), singleLine = true,
                        placeholder = { Text("ابحث باسم السورة أو رقمها") })
                }
                val q = query.trim()
                items(all.filter { q.isEmpty() || it.name.contains(q) || it.no.toString() == q }, key = { it.no }) { s ->
                    val shape = RoundedCornerShape(16.dp)
                    Row(Modifier.fillMaxWidth().clip(shape).background(MushafPanel).border(1.dp, Gold.copy(alpha = 0.3f), shape)
                        .clickable { startAt = 0; open = s.no }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${s.no}", color = Gold, fontSize = 14.sp)
                        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                            Text("سورة ${s.name}", color = MushafText, fontSize = 19.sp)
                            Text("${s.ayat.size} آية • ${if (s.no in medinan) "مدنية" else "مكية"}", color = MushafMuted, fontSize = 12.sp)
                        }
                        PlayButton(QuranPlayer.sura == s.no && QuranPlayer.playing, 40) {
                            if (QuranPlayer.sura == s.no) QuranPlayer.toggle(ctx) else QuranPlayer.play(ctx, s.no, names)
                        }
                    }
                }
                item {
                    // نسبة المصدر شرط رخصة CC BY-NC 4.0
                    Text("توقيت الآيات: زاد المسلم (CC BY-NC 4.0)\ngithub.com/Ah-Bassiouny/zad-quran-data\n" +
                        "Quran Ayah Timestamps — Quranically / Sandala Labs (CC BY 4.0)\ngithub.com/wsyedr/quran-ayah-timestamps",
                        Modifier.fillMaxWidth().padding(8.dp), color = MushafMuted, fontSize = 11.sp, textAlign = TextAlign.Center)
                }
            }
            if (active) QuranPlayerBar(
                Modifier.padding(start = 10.dp, end = 10.dp, bottom = inset + 6.dp),
                sura = QuranPlayer.sura, names = names, ayah = -1,
                tracking = tracking, trackingAvailable = reciter.tracked,
                onTracking = { tracking = it; prefs.edit().putBoolean("tracking", it).apply() },
                onPlay = {}, onSura = { startAt = 0; open = it; QuranPlayer.play(ctx, it, names) })
        }
        return
    }

    BackHandler { open = 0 }
    // العنصر 0 هو الترويسة، ثم الآيات
    val list = remember(sura.no, mushaf) { LazyListState(if (startAt == 0) 0 else startAt + 1) }
    LaunchedEffect(list) {
        snapshotFlow { list.firstVisibleItemIndex }.collect {
            prefs.edit().putInt("sura$keySuffix", sura.no).putInt("aya$keySuffix", (it - 1).coerceAtLeast(0)).apply()
        }
    }
    val active = QuranPlayer.sura == sura.no
    val recited = recitedAyah(timings, sura.no, sura.ayat.size, tracking)
    // وضع الآية الواحدة يشمل الاستعاذة والبسملة أيضاً، حتى لا تظهر السورة كاملة ثم تختفي
    val reciting = tracking && active && !QuranPlayer.error && timings != null &&
        timings.matches(sura.no, sura.ayat.size, QuranPlayer.duration)
    val single = reciting && !browse
    // قائمة مستقلة لكل آية متلوّة، فيبقى موضع القراءة في السورة كما هو
    val singleList = remember(sura.no, recited) { LazyListState() }
    var lastHeard by remember(sura.no, mushaf) { mutableIntStateOf(-1) }
    LaunchedEffect(single, reciting, recited) {
        if (single && recited >= 0) {
            lastHeard = recited
            prefs.edit().putInt("sura$keySuffix", sura.no).putInt("aya$keySuffix", recited).apply()
        } else if (!reciting && lastHeard >= 0) {
            list.scrollToItem(lastHeard + 1)   // بعد الإيقاف: نعود إلى حيث وصل القارئ
            lastHeard = -1
        }
    }
    LaunchedEffect(sura.no, tracking) { following = true }
    LaunchedEffect(list) {
        list.interactionSource.interactions.collect {
            if (it is DragInteraction.Start) { following = false; autoScroll = false }
        }
    }
    if (single) FollowAyah(singleList, timings, sura.no, recited, true, index = 1)
    else FollowAyah(list, timings, sura.no, recited, following && !autoScroll)
    val step = with(LocalDensity.current) { 0.4.dp.toPx() }
    LaunchedEffect(autoScroll, list, single) {
        while (autoScroll && !single) { list.scrollBy(step); delay(16) }
    }

    LaunchedEffect(jump, list) { if (jump >= 0) { list.scrollToItem(jump + 1); jump = -1 } }

    fun resize(d: Int) { size = (size + d).coerceIn(18, 44); prefs.edit().putInt("size", size).apply() }
    fun mark(i: Int) {
        val id = "${sura.no}:$i"
        bookmarks = if (id in bookmarks) bookmarks - id else bookmarks + id
        prefs.edit().putStringSet("marks$keySuffix", bookmarks).apply()
    }
    // الآية المقصودة بأزرار التفسير: المتلوّة، وإلا أول آية ظاهرة
    fun current() = if (recited >= 0) recited else (list.firstVisibleItemIndex - 1).coerceIn(0, sura.ayat.size - 1)
    fun openTafsir(t: Tafsir, i: Int) { tafsir = t; prefs.edit().putString("tafsir", t.name).apply(); sheet = i }
    fun play() { following = true; browse = false; autoScroll = false; QuranPlayer.play(ctx, sura.no, names) }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            MushafChip("السور") { open = 0 }
            Text("القرآن الكريم", Modifier.weight(1f), color = Gold, fontSize = 22.sp, fontFamily = ThuluthFont, textAlign = TextAlign.Center)
            MushafChip(if (tools) "إخفاء الأدوات" else "الأدوات", on = tools) { tools = !tools; prefs.edit().putBoolean("tools", tools).apply() }
        }
        if (tools) Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("سورة ${sura.name} • ${if (sura.no in medinan) "مدنية" else "مكية"} • ${sura.ayat.size} آية" +
                if (sura.page.isNotEmpty()) " • الصفحة ${sura.page}" else "",
                Modifier.fillMaxWidth(), color = Gold, fontSize = 13.sp, textAlign = TextAlign.Center)
            Text("اضغط مطولاً على أي آية لعرض التفسير", Modifier.fillMaxWidth(), color = MushafMuted, fontSize = 11.sp, textAlign = TextAlign.Center)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (t in Tafsir.values()) MushafChip("📖 ${t.title.removePrefix("تفسير ")}", Modifier.weight(1f)) { openTafsir(t, current()) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MushafChip("⬇ المحتوى", Modifier.weight(1f)) {
                    autoScroll = false; startAt = (list.firstVisibleItemIndex - 1).coerceAtLeast(0); downloads = true
                }
                Box(Modifier.weight(1f)) {
                    MushafChip("🔖 العلامات", Modifier.fillMaxWidth()) { marksMenu = true }
                    DropdownMenu(marksMenu, { marksMenu = false }, Modifier.heightIn(max = 360.dp)) {
                        val sorted = bookmarks.mapNotNull { m ->
                            val p = m.split(':').mapNotNull { it.toIntOrNull() }
                            if (p.size == 2) p[0] to p[1] else null
                        }.sortedWith(compareBy<Pair<Int, Int>>({ it.first }, { it.second }))
                        if (sorted.isEmpty()) DropdownMenuItem(text = { Text("لا علامات بعد: اضغط مطولاً على آية") }, onClick = { marksMenu = false })
                        for ((s, a) in sorted) DropdownMenuItem(
                            text = { Text("سورة ${names.getOrElse(s - 1) { "" }}، الآية ${a + 1}") },
                            onClick = {
                                marksMenu = false; browse = true; following = false
                                if (s == sura.no) { jump = a } else { startAt = a; open = s }
                            })
                    }
                }
                MushafChip("⇅ تمرير", Modifier.weight(1f), on = autoScroll, enabled = !single) { autoScroll = !autoScroll; following = false }
                MushafChip("أ−") { resize(-2) }
                MushafChip("أ+") { resize(2) }
            }
        }
        if (reciting) MushafChip(if (browse) "◎ عرض الآية المتلوّة فقط" else "☰ تصفّح السورة كاملة",
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)) { browse = !browse; following = true }

        LazyColumn(Modifier.weight(1f).fillMaxWidth().mushafFrame().padding(horizontal = 20.dp, vertical = 18.dp),
            state = if (single) singleList else list, contentPadding = PaddingValues(bottom = 8.dp)) {
            item {
                SuraBanner(sura.name, sura.no, sura.ayat.size)
                if (sura.no != 1 && sura.no != 9) Text("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                    Modifier.fillMaxWidth().padding(vertical = 12.dp), color = Gold, fontFamily = font,
                    fontSize = size.sp, lineHeight = (size * 2).sp, textAlign = TextAlign.Center)
            }
            if (single) {
                // وضع التلاوة: اعرض الآية التي ينطق بها القارئ فقط
                item(key = "recited-ayah-${sura.no}-$recited") {
                    if (recited < 0) Text("تبدأ التلاوة…", Modifier.fillMaxWidth().padding(24.dp),
                        color = MushafMuted, fontSize = 14.sp, textAlign = TextAlign.Center)
                    else {
                        AyahText(sura.ayat[recited], true, font, size, TextAlign.Center) { sheet = recited }
                        Text("الآية ${recited + 1} من ${sura.ayat.size}", Modifier.fillMaxWidth().padding(top = 8.dp),
                            color = MushafMuted, fontSize = 12.sp, textAlign = TextAlign.Center)
                    }
                }
            } else {
                items(sura.ayat.size) { i ->
                    AyahText(sura.ayat[i], i == recited, font, size, TextAlign.Start) { sheet = i }
                }
            }
        }
        if (reciting && !single && !following) MushafChip("↩ العودة إلى الآية التي تُتلى",
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp)) { following = true; autoScroll = false }
        QuranPlayerBar(
            Modifier.padding(start = 10.dp, end = 10.dp, bottom = inset + 6.dp),
            sura = sura.no, names = names, ayah = recited,
            tracking = tracking, trackingAvailable = reciter.tracked && (!timingsReady || timings != null),
            onTracking = { tracking = it; prefs.edit().putBoolean("tracking", it).apply() },
            onPlay = { play() },
            onSura = {
                // اختيار المستخدم وحده ينقل إلى سورة أخرى
                val wasPlaying = QuranPlayer.playing
                startAt = 0; open = it
                if (wasPlaying) { browse = false; QuranPlayer.play(ctx, it, names) }
            })
    }

    if (sheet >= 0) {
        val index = sheet.coerceAtMost(sura.ayat.size - 1)
        // التفاسير مرقّمة كحفص: لمصحف ورش نطابق الآيات
        val map by produceState<List<IntRange>?>(null, sura.no, mushaf) {
            value = null
            value = withContext(Dispatchers.Default) {
                if (!warsh) sura.ayat.indices.map { it..it }
                else runCatching { warshToHafs(sura.ayat, loadQuran(ctx, "hafs")[sura.no - 1].ayat, sura.no) }.getOrNull()
            }
        }
        AyahSheet(sura.no, sura.name, index, sura.ayat.size, sura.ayat[index], font, map?.getOrNull(index), warsh,
            tafsir, "${sura.no}:$index" in bookmarks,
            onTafsir = { openTafsir(it, index) }, onAyah = { sheet = it }, onBookmark = { mark(index) },
            onDismiss = { sheet = -1 })
    }
}
