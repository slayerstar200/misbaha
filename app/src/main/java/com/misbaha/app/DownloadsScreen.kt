package com.misbaha.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private fun sizeText(bytes: Long) = if (bytes <= 0) "الحجم غير معروف" else
    String.format(Locale.US, "%.1f م.ب", bytes / 1_048_576.0)

@Composable
internal fun DownloadCard(
    title: String, note: String, status: DownloadStatus?,
    onStart: () -> Unit, onPause: () -> Unit, onDelete: (() -> Unit)?
) {
    val state = status?.state ?: DownloadState.NONE
    var confirm by remember(state) { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(shape).background(MushafPanel)
        .border(1.dp, Gold.copy(alpha = 0.45f), shape).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = MushafText, fontSize = 16.sp)
                val label = when (state) {
                    DownloadState.NONE -> "لم يبدأ"
                    DownloadState.RUNNING -> "جارٍ التنزيل ${((status?.fraction ?: 0f) * 100).toInt()}%"
                    DownloadState.PAUSED -> "متوقف، يمكن استكماله"
                    DownloadState.DONE -> "مكتمل"
                    DownloadState.FAILED -> "فشل: ${status?.message}"
                }
                Text("$label • ${sizeText(status?.total ?: 0)}", color = if (state == DownloadState.FAILED) Gold else MushafMuted, fontSize = 12.sp)
                if (note.isNotEmpty()) Text(note, color = MushafMuted, fontSize = 11.sp)
            }
            when (state) {
                DownloadState.RUNNING -> MushafChip("إيقاف", onClick = onPause)
                DownloadState.DONE -> Unit
                DownloadState.PAUSED -> MushafChip("استكمال", on = true, onClick = onStart)
                DownloadState.FAILED -> MushafChip("إعادة", on = true, onClick = onStart)
                DownloadState.NONE -> MushafChip("تحميل", on = true, onClick = onStart)
            }
            if (onDelete != null && state != DownloadState.NONE && state != DownloadState.RUNNING) {
                Spacer(Modifier.width(6.dp))
                MushafChip(if (confirm) "تأكيد الحذف" else "حذف") {
                    if (confirm) { onDelete() } else { confirm = true }
                }
            }
        }
        if (state == DownloadState.RUNNING || state == DownloadState.PAUSED)
            LinearProgressIndicator(progress = { status?.fraction ?: 0f }, Modifier.fillMaxWidth().padding(top = 8.dp),
                color = Emerald, trackColor = MushafNight)
    }
}

/** المحتوى دون إنترنت: التفاسير، ثم تلاوة القارئ المختار سورةً سورة. */
@Composable
internal fun DownloadsScreen(names: List<String>, bottom: PaddingValues, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val reciter = QuranPlayer.reciter
    BackHandler(onBack = onBack)
    LaunchedEffect(Unit) { withContext(Dispatchers.IO) { Tafsir.values().forEach { Downloads.refresh(ctx, it) } } }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 14.dp), contentPadding = bottom) {
        item {
            Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("المحتوى دون إنترنت", Modifier.weight(1f), color = Gold, fontSize = 22.sp, fontFamily = ThuluthFont)
                MushafChip("رجوع", onClick = onBack)
            }
            Text("مصحف ورش وتوقيتات التلاوة المعتمدة عليه مضمَّنة في التطبيق، ولا تحتاج إلى تحميل.", color = MushafMuted, fontSize = 13.sp)
            Text("التفاسير وعلوم القرآن", Modifier.padding(top = 12.dp), color = Gold, fontSize = 16.sp)
            for (t in Tafsir.values()) DownloadCard(t.title, if (t.science) "من علوم القرآن" else "", Downloads.status[Downloads.key(t)],
                onStart = { Downloads.download(ctx, t) }, onPause = { Downloads.pause(Downloads.key(t)) },
                onDelete = { Downloads.delete(ctx, t) })
            Text("التلاوة: ${reciter.title} (${reciter.riwaya})", Modifier.padding(top = 12.dp), color = Gold, fontSize = 16.sp)
            Text("لتغيير القارئ ارجع إلى المشغّل أو قائمة السور.", color = MushafMuted, fontSize = 12.sp)
        }
        itemsIndexed(names, key = { i, _ -> "${reciter.name}-$i" }) { i, name ->
            val sura = i + 1
            val key = Downloads.key(reciter, sura)
            // الحجم يُطلب من الخادم للسور الظاهرة فقط
            LaunchedEffect(key) {
                Downloads.refresh(ctx, reciter, sura)
                if (Downloads.status[key]?.state == DownloadState.NONE) {
                    val size = Downloads.remoteSize(ctx, reciter, sura)
                    if (Downloads.status[key]?.state == DownloadState.NONE)
                        Downloads.status[key] = DownloadStatus(DownloadState.NONE, 0, size)
                }
            }
            DownloadCard("$sura. سورة $name", "", Downloads.status[key],
                onStart = { Downloads.download(ctx, reciter, sura) }, onPause = { Downloads.pause(key) },
                onDelete = { Downloads.delete(ctx, reciter, sura) })
        }
    }
}
