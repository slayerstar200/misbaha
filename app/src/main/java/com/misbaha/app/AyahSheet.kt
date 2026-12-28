package com.misbaha.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** نص التفسير للمرجع الموافق للآية، أو null إن لم يُنزَّل. */
private class TafsirPage(val parts: List<String>?, val group: IntRange?)

/** نافذة معلومات الآية مع مرجعها في مصدر التفسير. */
@Composable
internal fun AyahSheet(
    sura: Int, suraName: String, ayah: Int, count: Int, text: String, font: FontFamily, sourceAyahRange: IntRange?,
    tafsir: Tafsir, bookmarked: Boolean,
    onTafsir: (Tafsir) -> Unit, onAyah: (Int) -> Unit, onBookmark: () -> Unit, onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    val key = Downloads.key(tafsir)
    LaunchedEffect(tafsir) { withContext(Dispatchers.IO) { Downloads.refresh(ctx, tafsir) } }
    val status = Downloads.status[key]
    // يُعاد التحميل عند تبدّل التفسير أو الآية أو تقدّم التنزيل
    val page by produceState<TafsirPage?>(null, tafsir, sura, sourceAyahRange, status?.done) {
        value = null
        if (sourceAyahRange != null) value = withContext(Dispatchers.IO) {
            val all = Downloads.tafsirSura(ctx, tafsir, sura)
            if (all == null) TafsirPage(null, null) else {
                val parts = sourceAyahRange.map { all.getOrElse(it) { "" } }.filter { it.isNotBlank() }.distinct()
                // المصدر يكرّر النص نفسه للآيات المفسَّرة معاً
                var from = sourceAyahRange.first
                var to = sourceAyahRange.last
                while (from > 0 && !all.getOrNull(from - 1).isNullOrBlank() && all.getOrNull(from - 1) == all.getOrNull(from)) from--
                while (!all.getOrNull(to + 1).isNullOrBlank() && all.getOrNull(to + 1) == all.getOrNull(to)) to++
                TafsirPage(parts.flatMap { it.split('\n') }.filter { it.isNotBlank() },
                    if (from != sourceAyahRange.first || to != sourceAyahRange.last) from..to else null)
            }
        }
    }
    val scroll = remember(tafsir, sura, ayah) { LazyListState() }
    val shape = RoundedCornerShape(22.dp)

    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false)) {
        MushafTheme {
            Column(Modifier.fillMaxWidth(0.95f).fillMaxHeight(0.9f).clip(shape).background(MushafNight)
                .border(1.5.dp, Gold, shape).padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("سورة $suraName • الآية ${ayah + 1}", Modifier.weight(1f), color = Gold, fontSize = 16.sp)
                    MushafChip(if (bookmarked) "★ علامة" else "☆ علامة", on = bookmarked, onClick = onBookmark)
                    Spacer(Modifier.width(6.dp))
                    MushafChip("✕", onClick = onDismiss)
                }
                Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (t in Tafsir.values().filter { it.science == tafsir.science })
                        MushafChip(t.title.removePrefix("تفسير "), Modifier.weight(1f), on = t == tafsir) { onTafsir(t) }
                }
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = scroll) {
                    item {
                        Text(text, Modifier.fillMaxWidth().padding(vertical = 6.dp), color = MushafText, fontFamily = font,
                            fontSize = 24.sp, lineHeight = 48.sp, textAlign = TextAlign.Center)
                        Text("${tafsir.title} — ${tafsir.author}\n${tafsir.source}",
                            Modifier.fillMaxWidth().padding(bottom = 8.dp), color = MushafMuted, fontSize = 11.sp, textAlign = TextAlign.Center)
                        if (sourceAyahRange != null) Text(
                            "مرجع الآية في مصدر التفسير: " + if (sourceAyahRange.first == sourceAyahRange.last) "الآية ${sourceAyahRange.first + 1}"
                            else "الآيات ${sourceAyahRange.first + 1}–${sourceAyahRange.last + 1}", color = MushafMuted, fontSize = 11.sp)
                        page?.group?.let { Text("هذا المقطع يفسّر الآيات ${it.first + 1}–${it.last + 1} معاً", color = Gold, fontSize = 12.sp) }
                    }
                    val parts = page?.parts
                    when {
                        page == null -> item { Text("جارٍ التحميل…", color = MushafMuted) }
                        parts == null -> item { DownloadCard(tafsir.title, "يُحمَّل مرة واحدة ثم يعمل دون إنترنت",
                            status, onStart = { Downloads.download(ctx, tafsir) }, onPause = { Downloads.pause(key) }, onDelete = null) }
                        parts.isEmpty() -> item { Text("لا يوجد نص لهذه الآية في المصدر.", color = MushafMuted) }
                        else -> items(parts) { p ->
                            SelectionContainer { Text(p, Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                color = MushafText, fontSize = 16.sp, lineHeight = 30.sp) }
                        }
                    }
                }
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MushafChip("→ الآية السابقة", Modifier.weight(1f), enabled = ayah > 0) { onAyah(ayah - 1) }
                    MushafChip("الآية التالية ←", Modifier.weight(1f), enabled = ayah < count - 1) { onAyah(ayah + 1) }
                }
            }
        }
    }
}
