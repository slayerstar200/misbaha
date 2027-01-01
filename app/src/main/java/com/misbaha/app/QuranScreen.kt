package com.misbaha.app

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.interaction.MutableInteractionSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private val Context.quranUi by preferencesDataStore("quran_ui")
private val TOOLS_KEY = booleanPreferencesKey("tools")

/** آية واحدة: الضغط المطوّل يفتح نافذة معلوماتها. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AyahText(text: String, on: Boolean, font: FontFamily, size: Int, align: TextAlign,
                     onTap: () -> Unit, onLong: () -> Unit) {
    Text(text, Modifier.ayahHighlight(on).combinedClickable(onClick = onTap, onLongClick = onLong),
        color = MushafText, fontFamily = font, fontSize = size.sp, lineHeight = (size * 2).sp, textAlign = align)
}

@Composable
fun QuranScreen() {
    MushafTheme { Box(Modifier.fillMaxSize().background(MushafNight)) { Mushaf() } }
}

@Composable
private fun Mushaf() {
    val ctx = LocalContext.current
    remember {
        QuranPlayer.restore(ctx)
        QuranStyle.black = ctx.getSharedPreferences("quran", Context.MODE_PRIVATE).getBoolean("black", true)
    }
    val prefs = remember { ctx.getSharedPreferences("quran", Context.MODE_PRIVATE) }
    val reciter = QuranPlayer.reciter
    // التطبيق يعتمد حصرياً على مصحف ورش؛ لا يوجد تبديل إلى مصحف آخر.
    val mushaf = "warsh"
    val font = remember { FontFamily(Font("quran/warsh.ttf", ctx.assets)) }
    val keySuffix = ""
    val loaded by produceState<Pair<String, List<Sura>>?>(null, mushaf) {
        value = mushaf to withContext(Dispatchers.IO) { runCatching { loadQuran(ctx, mushaf) }.getOrDefault(emptyList()) }
    }
    val suras = loaded?.takeIf { it.first == mushaf }?.second
    var open by rememberSaveable { mutableIntStateOf(0) }
    var startAt by rememberSaveable { mutableIntStateOf(0) }
    var divisionEndSura by rememberSaveable { mutableIntStateOf(0) }
    var divisionEndAyah by rememberSaveable { mutableIntStateOf(0) }
    var divisionTitle by rememberSaveable { mutableStateOf("") }
    var size by remember { mutableIntStateOf(prefs.getInt("size", 26)) }
    var query by rememberSaveable { mutableStateOf("") }
    var tracking by remember { mutableStateOf(prefs.getBoolean("tracking", true)) }
    var following by rememberSaveable { mutableStateOf(true) }   // false بعد التمرير اليدوي
    var browse by rememberSaveable { mutableStateOf(false) }     // تصفّح السورة كاملة أثناء التلاوة
    var heard by rememberSaveable { mutableIntStateOf(QuranPlayer.sura) }
    var downloads by rememberSaveable { mutableStateOf(false) }
    var chrome by rememberSaveable { mutableStateOf(false) }     // الأدوات ظاهرة فوق القراءة؟
    var sheet by rememberSaveable { mutableIntStateOf(-1) }      // آية النافذة (من 0)
    var tafsir by remember { mutableStateOf(Tafsir.values().firstOrNull { it.name == prefs.getString("tafsir", "") } ?: Tafsir.KATHIR) }
    var bookmarks by remember(mushaf) { mutableStateOf(prefs.getStringSet("marks$keySuffix", emptySet())!!.toSet()) }
    var marksMenu by remember { mutableStateOf(false) }
    var juzMenu by remember { mutableStateOf(false) }
    var jump by remember { mutableIntStateOf(-1) }              // انتقال إلى علامة
    var autoScroll by remember { mutableStateOf(false) }
    var pageMode by remember { mutableStateOf(prefs.getBoolean("page_mode", true)) }
    val tall = LocalConfiguration.current.screenHeightDp >= 700
    // حالة الأدوات في DataStore: مخفية ما لم يُظهرها المستخدم
    val scope = rememberCoroutineScope()
    val tools by remember {
        ctx.quranUi.data.catch { emit(emptyPreferences()) }.map { it[TOOLS_KEY] ?: false }
    }.collectAsState(false)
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

    /** فتح سورة على آية: تصفّح دون أن يسحبنا التتبّع. */
    fun openAt(no: Int, ayah: Int) {
        divisionEndSura = 0
        startAt = ayah; open = no; jump = ayah; browse = true; following = false
    }

    fun openDivision(startSura: Int, startAyah: Int, endSura: Int, endAyah: Int, title: String) {
        if (pageMode) { sheet = -1; openAt(startSura, startAyah); return }
        startAt = startAyah
        open = startSura
        divisionEndSura = endSura
        divisionEndAyah = endAyah
        divisionTitle = title
        jump = -1
        browse = true
        following = false
        sheet = -1
    }

    if (divisionEndSura > 0) {
        DivisionReader(all, open, startAt, divisionEndSura, divisionEndAyah, divisionTitle) {
            divisionEndSura = 0; divisionEndAyah = 0; open = 0
        }
        return
    }

    val sura = all.firstOrNull { it.no == open }
    if (sura == null) {
        val active = QuranPlayer.sura != 0
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                QuranHome(all, PaddingValues(bottom = inset + 6.dp),
                    onOpen = { no, ayah ->
                        openAt(no, ayah)
                        if (ayah == 0) { jump = -1; browse = false; following = true }
                    },
                    onDownloads = { downloads = true },
                    onOpenDivision = { ss, sa, es, ea, title -> openDivision(ss, sa, es, ea, title) },
                    player = {
                        if (active) QuranPlayerBar(
                            Modifier.padding(start = 10.dp, end = 10.dp, bottom = 6.dp),
                            sura = QuranPlayer.sura, names = names,
                            onPlay = {}, onSura = { startAt = 0; open = it; QuranPlayer.play(ctx, it, names) })
                    })
            }
        }
        return
    }

    BackHandler { open = 0 }
    ReaderMode.Effect(!chrome)
    fun toggleChrome() { chrome = !chrome }
    LaunchedEffect(Unit) {
        if (!prefs.getBoolean("tap_hint", false)) {
            Toast.makeText(ctx, "اضغط على الشاشة لإظهار الأدوات أو إخفائها", Toast.LENGTH_LONG).show()
            prefs.edit().putBoolean("tap_hint", true).apply()
        }
    }
    // العنصر 0 هو الترويسة، ثم الآيات
    val list = remember(sura.no, mushaf) { LazyListState(if (startAt == 0) 0 else startAt + 1) }
    LaunchedEffect(list) {
        snapshotFlow { list.firstVisibleItemIndex }.collect {
            prefs.edit().putInt("sura$keySuffix", sura.no).putInt("aya$keySuffix", (it - 1).coerceAtLeast(0))
                .putLong("readAt", System.currentTimeMillis()).apply()
        }
    }
    val active = QuranPlayer.sura == sura.no
    val recited = recitedAyah(timings, sura.no, sura.ayat.size, tracking)
    // وضع الآية الواحدة يشمل الاستعاذة والبسملة أيضاً، حتى لا تظهر السورة كاملة ثم تختفي
    val reciting = tracking && active && !QuranPlayer.error && timings != null &&
        timings.matches(sura.no, sura.ayat.size, QuranPlayer.duration)
    val single = reciting && !browse && !pageMode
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
    LaunchedEffect(sura.no, tracking) { if (jump < 0) following = true }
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

    fun soon() = Toast.makeText(ctx, "غير متوفر بعد: لم يُضف مصدر موثوق له", Toast.LENGTH_SHORT).show()
    fun leave() { autoScroll = false; if (!pageMode) startAt = (list.firstVisibleItemIndex - 1).coerceAtLeast(0); downloads = true }
    fun resize(d: Int) { size = (size + d).coerceIn(18, 44); prefs.edit().putInt("size", size).apply() }
    fun mark(i: Int) {
        val id = "${sura.no}:$i"
        bookmarks = if (id in bookmarks) bookmarks - id else bookmarks + id
        prefs.edit().putStringSet("marks$keySuffix", bookmarks).apply()
    }
    // الآية المقصودة بأزرار التفسير: المتلوّة، وإلا أول آية ظاهرة
    fun current() = if (recited >= 0) recited
        else (if (pageMode) startAt else list.firstVisibleItemIndex - 1).coerceIn(0, sura.ayat.size - 1)
    fun openTafsir(t: Tafsir, i: Int) { tafsir = t; prefs.edit().putString("tafsir", t.name).apply(); sheet = i }
    fun play() { following = true; browse = false; autoScroll = false; QuranPlayer.play(ctx, sura.no, names) }

    Column(Modifier.fillMaxSize()) {
        // من اليمين: رجوع، المحتوى، العنوان، إخفاء الأدوات
        if (chrome) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.clickable { open = 0 }.padding(8.dp)) { GlyphIcon(Glyph.BACK, MushafText, 24) }
            Box(Modifier.clickable { leave() }.padding(8.dp)) { GlyphIcon(Glyph.DOWNLOAD, Gold, 24) }
            Text("القرآن الكريم", Modifier.weight(1f), color = MushafText, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, maxLines = 1)
            GoldCard(on = true, title = if (tools) "إخفاء الأدوات" else "إظهار الأدوات") {
                scope.launch { ctx.quranUi.edit { it[TOOLS_KEY] = !(it[TOOLS_KEY] ?: false) } }
            }
        }
        QuranPlayerBar(
            Modifier.padding(start = 10.dp, end = 10.dp, bottom = 4.dp),
            sura = sura.no, names = names,
            onPlay = { play() },
            onSura = {
                // اختيار المستخدم وحده ينقل إلى سورة أخرى
                val engaged = QuranPlayer.sura != 0 && QuranPlayer.wantPlay   // تشمل التحميل
                startAt = 0; open = it
                if (engaged) { browse = false; QuranPlayer.play(ctx, it, names) }
                else if (QuranPlayer.sura != it) QuranPlayer.stop(ctx)
            })
        // الأدوات تحت المشغّل؛ تُمرَّر على الشاشات القصيرة حتى يبقى للآيات مكان.
        val controlsMax = (LocalConfiguration.current.screenHeightDp * 0.5f).dp
        Column(Modifier.fillMaxWidth().heightIn(max = controlsMax).verticalScroll(rememberScrollState())) {
        if (tools) Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp).panelFrame()
            .padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val page = sura.pages.getOrElse(current()) { 0 }
            val canTrack = reciter.tracked && (!timingsReady || timings != null)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (active && recited >= 0) "تُتلى الآن: الآية ${recited + 1}" else "مصحف ورش",
                    Modifier.weight(1f), color = MushafMuted, fontSize = 12.sp)
                MushafChip(if (!canTrack) "التتبّع غير متوفر" else if (tracking) "◉ تتبّع الآيات" else "○ تتبّع الآيات",
                    on = tracking && canTrack, enabled = canTrack) {
                    tracking = !tracking; prefs.edit().putBoolean("tracking", tracking).apply()
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                FlowerMark(26)
                Text("سورة ${sura.name} • ${kind(sura.no)} • ${sura.ayat.size} آية" + if (page > 0) " • الصفحة $page" else "",
                    Modifier.weight(1f), color = Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center, maxLines = 1)
                FlowerMark(26)
            }
            MushafChip(if (pageMode) "▤ عرض الصفحات (اضغط لعرض الآيات)" else "☰ عرض الآيات (اضغط لعرض الصفحات)",
                Modifier.fillMaxWidth()) {
                val first = current()
                pageMode = !pageMode; prefs.edit().putBoolean("page_mode", pageMode).apply()
                autoScroll = false; startAt = first; jump = first
            }
            Text("يمكنك الضغط مطولاً على أي آية لعرض التفسير", Modifier.fillMaxWidth(), color = MushafMuted,
                fontSize = 11.sp, textAlign = TextAlign.Center)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GoldCard(Modifier.weight(1f), title = "التفسير") {
                    openTafsir(if (tafsir.science) Tafsir.KATHIR else tafsir, current())
                }
                GoldCard(Modifier.weight(1f), title = "الترجمة") { soon() }
                GoldCard(Modifier.weight(1f), title = "العلوم") {
                    openTafsir(if (tafsir.science) tafsir else Tafsir.ASBAB, current())
                }
                GoldCard(Modifier.weight(1f), title = "التجويد") { soon() }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (t in Tafsir.values().filter { !it.science }) GoldCard(Modifier.weight(1f).height(48.dp), on = t == tafsir,
                    glyph = Glyph.BOOK, title = "تفسير", subtitle = t.title.removePrefix("تفسير ")) { openTafsir(t, current()) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GoldCard(Modifier.width(38.dp), on = autoScroll, glyph = Glyph.LINES, tint = Emerald) {
                    if (!single) { autoScroll = !autoScroll; following = false }
                }
                GoldCard(Modifier.width(38.dp), glyph = Glyph.LIST, tint = Emerald) { open = 0 }
                Box {
                    GoldCard(Modifier.width(38.dp), glyph = Glyph.BOOKMARK, tint = Emerald) { marksMenu = true }
                    DropdownMenu(marksMenu, { marksMenu = false }, Modifier.heightIn(max = 360.dp)) {
                        DropdownMenuItem(text = { Text("إضافة / إزالة علامة للآية ${current() + 1}") },
                            onClick = { marksMenu = false; mark(current()) })
                        val sorted = bookmarks.mapNotNull { m ->
                            val p = m.split(':').mapNotNull { it.toIntOrNull() }
                            if (p.size == 2) p[0] to p[1] else null
                        }.sortedWith(compareBy<Pair<Int, Int>>({ it.first }, { it.second }))
                        for ((n, a) in sorted) DropdownMenuItem(
                            text = { Text("سورة ${names.getOrElse(n - 1) { "" }}، الآية ${a + 1}") },
                            onClick = { marksMenu = false; openAt(n, a) })
                    }
                }
                if (AppTheme.colors.dark) GoldCard(Modifier.width(38.dp), glyph = Glyph.MOON) {
                    QuranStyle.black = !QuranStyle.black; prefs.edit().putBoolean("black", QuranStyle.black).apply()
                }
                Box(Modifier.weight(1f)) {
                    GoldCard(Modifier.fillMaxWidth(), title = "التقسيم") { juzMenu = true }
                    DropdownMenu(juzMenu, { juzMenu = false }, Modifier.heightIn(max = 360.dp)) {
                        for (j in 1..30) DropdownMenuItem(text = { Text("الجزء $j") }, onClick = {
                            juzMenu = false
                            val startId = warshJuzStarts[j - 1]
                            val endId = if (j < 30) warshJuzStarts[j] - 1 else 6214
                            val start = warshPosition(all, startId)
                            val end = warshPosition(all, endId)
                            openDivision(start.first, start.second, end.first, end.second, "الجزء $j")
                        })
                    }
                }
                val shape = RoundedCornerShape(12.dp)
                Row(Modifier.weight(1.4f).heightIn(min = 40.dp).clip(shape).background(MushafPanel)
                    .border(1.dp, Gold.copy(alpha = 0.65f), shape), verticalAlignment = Alignment.CenterVertically) {
                    Text("+", Modifier.clickable { resize(2) }.padding(horizontal = 10.dp, vertical = 8.dp), color = Emerald, fontSize = 18.sp)
                    Text("الخط $size", Modifier.weight(1f), color = MushafText, fontSize = 12.sp, textAlign = TextAlign.Center, maxLines = 1)
                    Text("−", Modifier.clickable { resize(-2) }.padding(horizontal = 10.dp, vertical = 8.dp), color = Emerald, fontSize = 18.sp)
                }
            }
        }
        if (reciting && !pageMode) MushafChip(if (browse) "◎ عرض الآية المتلوّة فقط" else "☰ تصفّح السورة كاملة",
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)) { browse = !browse; following = true }

        if (reciting && !single && !following) MushafChip("↩ العودة إلى الآية التي تُتلى",
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp)) { following = true; autoScroll = false }
        }
        }

        if (pageMode) MushafPages(
            all, sura.no, startAt.coerceIn(0, sura.ayat.size - 1), font, recited, following,
            onTap = { toggleChrome() },
            onPage = { s, x ->
                startAt = x; open = s; jump = -1
                prefs.edit().putInt("sura$keySuffix", s).putInt("aya$keySuffix", x)
                    .putLong("readAt", System.currentTimeMillis()).apply()
            },
            onLong = { s, x -> startAt = x; open = s; sheet = x },
            onDrag = { following = false },
            modifier = Modifier.weight(1f).fillMaxWidth().padding(bottom = inset))
        else LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(bottom = inset + 6.dp).mushafFrame()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { toggleChrome() }
            .padding(horizontal = 20.dp, vertical = 16.dp),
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
                        AyahText(sura.ayat[recited], true, font, size, TextAlign.Center, { toggleChrome() }) { sheet = recited }
                        Text("الآية ${recited + 1} من ${sura.ayat.size}", Modifier.fillMaxWidth().padding(top = 8.dp),
                            color = MushafMuted, fontSize = 12.sp, textAlign = TextAlign.Center)
                    }
                }
            } else {
                items(sura.ayat.size) { i ->
                    AyahText(sura.ayat[i], i == recited, font, size, TextAlign.Start, { toggleChrome() }) { sheet = i }
                }
            }
        }
    }

    if (sheet >= 0) {
        val index = sheet.coerceAtMost(sura.ayat.size - 1)
        // نستخدم خريطة مراجع التفسير المولّدة لآيات ورش دون تضمين مصحف آخر
        val map by produceState<List<IntRange>?>(null, sura.no, mushaf) {
            value = null
            value = withContext(Dispatchers.Default) {
                runCatching { loadTafsirAyahMap(ctx, sura.no) }.getOrNull()
            }
        }
        AyahSheet(sura.no, sura.name, index, sura.ayat.size, sura.ayat[index], font, map?.getOrNull(index),
            tafsir, "${sura.no}:$index" in bookmarks,
            onTafsir = { openTafsir(it, index) }, onAyah = { sheet = it }, onBookmark = { mark(index) },
            onDismiss = { sheet = -1 })
    }
}

/** قارئ نطاق التقسيم: يعرض آيات الجزء/الحزب/الربع المختار عبر حدود السور. */
@Composable
private fun DivisionReader(
    all: List<Sura>,
    startSura: Int,
    startAyah: Int,
    endSura: Int,
    endAyah: Int,
    title: String,
    onBack: () -> Unit
) {
    val ctx = LocalContext.current
    val font = remember { FontFamily(Font("quran/warsh.ttf", ctx.assets)) }
    val prefs = remember { ctx.getSharedPreferences("quran", Context.MODE_PRIVATE) }
    val size = remember { prefs.getInt("size", 26).coerceIn(18, 44) }
    var chrome by rememberSaveable { mutableStateOf(false) }
    ReaderMode.Effect(!chrome)
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().background(MushafNight)) {
        if (chrome) Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text("رجوع", Modifier.clickable(onClick = onBack).padding(10.dp), color = Gold, fontSize = 15.sp)
            Text(title, Modifier.weight(1f), color = MushafText, fontSize = 19.sp,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text("ورش", Modifier.padding(10.dp), color = Gold, fontSize = 13.sp)
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth().mushafFrame()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { chrome = !chrome }
            .padding(horizontal = 18.dp, vertical = 18.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
            for (sura in all.filter { it.no in startSura..endSura }) {
                val from = if (sura.no == startSura) startAyah.coerceIn(0, sura.ayat.lastIndex) else 0
                val until = if (sura.no == endSura) endAyah.coerceIn(0, sura.ayat.lastIndex) else sura.ayat.lastIndex
                if (from <= until) {
                    item(key = "division-header-${sura.no}") {
                        SuraBanner(sura.name, sura.no, sura.ayat.size)
                        if (sura.no != 1 && sura.no != 9 && from == 0) {
                            Text("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                                Modifier.fillMaxWidth().padding(vertical = 12.dp), color = Gold,
                                fontFamily = font, fontSize = size.sp, lineHeight = (size * 2).sp,
                                textAlign = TextAlign.Center)
                        }
                    }
                    items(until - from + 1, key = { "division-ayah-${sura.no}-${it + from}" }) { index ->
                        val ayahIndex = from + index
                        Text(sura.ayat[ayahIndex], Modifier.fillMaxWidth().padding(vertical = 5.dp),
                            color = MushafText, fontFamily = font, fontSize = size.sp,
                            lineHeight = (size * 2).sp, textAlign = TextAlign.Start)
                    }
                }
            }
        }
    }
}

