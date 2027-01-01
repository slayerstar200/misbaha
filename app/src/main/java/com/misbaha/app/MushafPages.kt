package com.misbaha.app

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.*

private class AyahRef(val sura: Sura, val index: Int)

private class PageText(val text: AnnotatedString, val ranges: List<Pair<IntRange, AyahRef>>)

private fun buildPage(refs: List<AyahRef>, highlight: Pair<Int, Int>?): PageText {
    val ranges = ArrayList<Pair<IntRange, AyahRef>>()
    val text = buildAnnotatedString {
        var i = 0
        while (i < refs.size) {
            val sura = refs[i].sura
            if (refs[i].index == 0) {
                withStyle(ParagraphStyle(textAlign = TextAlign.Center)) {
                    withStyle(SpanStyle(color = Gold)) {
                        append("۞ سورة ${sura.name} ۞")
                        if (sura.no != 1 && sura.no != 9) append("\nبِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ")
                    }
                }
            }
            withStyle(ParagraphStyle(textAlign = TextAlign.Justify)) {
                while (i < refs.size && refs[i].sura === sura) {
                    val r = refs[i]
                    val start = length
                    append(sura.ayat[r.index].trim())
                    ranges.add((start until length) to r)
                    if (highlight != null && highlight.first == sura.no && highlight.second == r.index)
                        addStyle(SpanStyle(background = Gold.copy(alpha = 0.28f)), start, length)
                    append(" ")
                    i++
                }
            }
        }
    }
    return PageText(text, ranges)
}

/** المصحف صفحة بصفحة: السحب يقلب الصفحة، والخط يتكيّف حتى تملأ الصفحة الشاشة. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MushafPages(
    all: List<Sura>,
    sura: Int,
    ayah: Int,
    font: FontFamily,
    recited: Int,
    follow: Boolean,
    onTap: () -> Unit,
    onPage: (Int, Int) -> Unit,
    onLong: (Int, Int) -> Unit,
    onDrag: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pages = remember(all) {
        val map = sortedMapOf<Int, MutableList<AyahRef>>()
        for (s in all) for (i in s.ayat.indices) map.getOrPut(s.pages.getOrElse(i) { 0 }) { mutableListOf() }.add(AyahRef(s, i))
        map.entries.map { it.key to it.value.toList() }
    }
    fun pageOf(s: Int, a: Int) =
        pages.indexOfFirst { (_, refs) -> refs.any { it.sura.no == s && it.index == a } }.coerceAtLeast(0)

    val state = rememberPagerState(initialPage = pageOf(sura, if (recited >= 0) recited else ayah)) { pages.size }
    val current by rememberUpdatedState(sura to ayah)
    val report by rememberUpdatedState(onPage)
    val dragged by rememberUpdatedState(onDrag)

    // انتقال من خارج الصفحات: اختيار سورة أو علامة، أو تقدّم التلاوة
    LaunchedEffect(sura, ayah) {
        val target = pageOf(sura, ayah)
        if (target != state.currentPage) state.scrollToPage(target)
    }
    LaunchedEffect(sura, recited, follow) {
        if (recited >= 0 && follow) {
            val target = pageOf(sura, recited)
            if (target != state.currentPage) state.animateScrollToPage(target)
        }
    }
    LaunchedEffect(state) {
        snapshotFlow { state.settledPage }.collect { p ->
            val refs = pages[p].second
            if (refs.none { it.sura.no == current.first && it.index == current.second })
                report(refs.first().sura.no, refs.first().index)
        }
    }
    LaunchedEffect(state) {
        state.interactionSource.interactions.collect { if (it is DragInteraction.Start) dragged() }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        HorizontalPager(state, modifier) { p ->
            val (number, refs) = pages[p]
            val highlight = if (recited >= 0) sura to recited else null
            val page = buildPage(refs, highlight)
            Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    val measurer = rememberTextMeasurer()
                    val density = LocalDensity.current
                    val width = constraints.maxWidth
                    val height = constraints.maxHeight
                    val color = MushafText
                    fun style(size: Int) = TextStyle(color = color, fontFamily = font, fontSize = size.sp,
                        lineHeight = (size * 1.85f).sp, textDirection = TextDirection.Rtl)
                    // أكبر خط تتّسع معه الصفحة كلها
                    val size = remember(p, width, height, density) {
                        var low = 12
                        var high = 36
                        while (low < high) {
                            val mid = (low + high + 1) / 2
                            val h = measurer.measure(page.text, style(mid),
                                constraints = Constraints(maxWidth = width)).size.height
                            if (h <= height) low = mid else high = mid - 1
                        }
                        low
                    }
                    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
                    BasicText(
                        page.text,
                        Modifier.fillMaxWidth().align(Alignment.Center).verticalScroll(rememberScrollState())
                            .pointerInput(page.ranges) {
                                detectTapGestures(
                                    onTap = { onTap() },
                                    onLongPress = { pos ->
                                        val offset = layout?.getOffsetForPosition(pos) ?: return@detectTapGestures
                                        page.ranges.firstOrNull { offset in it.first }
                                            ?.let { onLong(it.second.sura.no, it.second.index) }
                                    })
                            },
                        style = style(size),
                        onTextLayout = { layout = it })
                }
                Text("$number", color = Gold, fontSize = 13.sp)
            }
        }
    }
}
