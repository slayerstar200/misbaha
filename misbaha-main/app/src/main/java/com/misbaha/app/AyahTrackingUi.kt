package com.misbaha.app

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.math.abs

/** يُقرأ من ملفات التطبيق، فلا يحتاج إلى الإنترنت. */
internal fun loadAyahTimings(ctx: Context, reciter: Reciter): AyahTimings? = runCatching {
    AyahTimings.parse(ctx.assets.open("quran/${reciter.timings!!}_timings.json").bufferedReader().use { it.readText() })
}.getOrNull()

/**
 * فهرس الآية المتلوّة الآن في [sura] حسب موضع المشغّل الحقيقي، أو -1.
 * يتوقف الاستعلام عندما لا يكون التطبيق ظاهراً.
 */
@Composable
internal fun recitedAyah(timings: AyahTimings?, sura: Int, ayahCount: Int, enabled: Boolean): Int {
    var ayah by remember(sura, ayahCount, timings) { mutableIntStateOf(-1) }
    val owner = LocalLifecycleOwner.current
    val active = enabled && timings != null && QuranPlayer.sura == sura
    LaunchedEffect(owner, timings, sura, ayahCount, active) {
        if (!active || timings == null) { ayah = -1; return@LaunchedEffect }
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                // أثناء التحميل أو الخطأ تبقى آخر آية مؤكدة
                if (!QuranPlayer.loading && !QuranPlayer.error) {
                    ayah = if (timings.matches(sura, ayahCount, QuranPlayer.duration))
                        timings.indexAt(sura, QuranPlayer.position) else -1
                }
                delay(if (QuranPlayer.playing) 150L else 500L)
            }
        }
    }
    // حارس: آية من مصحف أو توقيت سابق قد تتجاوز العدد الحالي فتُسقط التطبيق
    return if (active && ayah < ayahCount) ayah else -1
}

/** يُبقي الآية المتلوّة ظاهرة. لا يتحرك إن كانت ظاهرة كلها. العنصر 0 في القائمة هو الترويسة. */
@Composable
internal fun FollowAyah(list: LazyListState, timings: AyahTimings?, sura: Int, ayah: Int, following: Boolean, index: Int = ayah + 1) {
    LaunchedEffect(list, sura, ayah, following) {
        if (!following || ayah < 0 || timings == null) return@LaunchedEffect
        val height = snapshotFlow {
            list.layoutInfo.run { viewportEndOffset - viewportStartOffset - afterContentPadding }
        }.first { it > 0 }
        fun item() = list.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
        val before = item()
        if (before != null && before.offset >= 0 && before.offset + before.size <= height) return@LaunchedEffect
        if (before == null || before.size <= height * 0.8f) list.animateScrollToItem(index, -(height * 0.15f).toInt())
        // آية أطول من الشاشة (كآية الدَّين): نتبع كلمات القارئ داخلها
        while (true) {
            val now = item() ?: break
            if (now.size <= height * 0.8f) break
            val want = (timings.progressAt(sura, ayah, QuranPlayer.position) * now.size - height * 0.35f)
                .coerceIn(0f, (now.size - height).coerceAtLeast(0).toFloat())
            val delta = want + now.offset
            if (abs(delta) > height * 0.25f) list.animateScrollBy(delta, tween(700))
            delay(700)
        }
    }
}

/** إبراز هادئ خلف النص؛ لا يمسّ حروف الآية ولا خطها ولا لونها. */
@Composable
internal fun Modifier.ayahHighlight(on: Boolean): Modifier {
    val fill by animateColorAsState(
        if (on) Color(0xFF18A879).copy(alpha = 0.16f) else Color.Transparent, tween(450), label = "ayahFill")
    val edge by animateColorAsState(
        if (on) Color(0xFFE6C46A) else Color.Transparent, tween(450), label = "ayahEdge")
    val shape = RoundedCornerShape(16.dp)
    return fillMaxWidth().padding(vertical = 2.dp).clip(shape).background(fill).border(1.dp, edge, shape)
        .padding(horizontal = 8.dp, vertical = 4.dp).semantics { selected = on }
}
