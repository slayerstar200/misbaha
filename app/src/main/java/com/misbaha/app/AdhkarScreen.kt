package com.misbaha.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.LocalDate
import kotlin.math.cos
import kotlin.math.sin

private const val FAV = "__favorites"

private data class Cat(val id: String, val title: String, val subtitle: String)

/** التصنيفات الأربعة عشر بالترتيب المطلوب. */
private val CATS = listOf(
    Cat("morning", "أذكار الصباح", "أول النهار"),
    Cat("evening", "أذكار المساء", "آخر النهار"),
    Cat("wake", "أذكار الاستيقاظ من النوم", "عند الانتباه من النوم"),
    Cat("sleep", "أذكار النوم", "عند الذهاب إلى الفراش"),
    Cat("toilet", "دخول الخلاء والخروج منه", "دخول وخروج"),
    Cat("home", "دخول المنزل والخروج منه", "دخول وخروج"),
    Cat("mosque", "دخول المسجد والخروج منه", "دخول وخروج"),
    Cat("prayer", "أذكار الصلاة وبعد الصلاة", "في الصلاة وبعد السلام"),
    Cat("food", "أذكار الطعام والشراب", "قبل الأكل وبعده"),
    Cat("travel", "أذكار السفر", "الركوب والنزول والرجوع"),
    Cat("wudu", "أذكار الوضوء", "قبل الوضوء وبعده"),
    Cat("misc", "أذكار متنوعة", "أذكار لكل وقت"),
    Cat("quran", "أدعية القرآن الكريم", "أدعية وردت في الآيات"),
    Cat("sunnah", "أدعية السنة النبوية", "أدعية نبوية مأثورة")
)

@Composable
private fun times(n: Int): String = when (n) {
    1 -> "مرة واحدة"
    2 -> "مرتان"
    in 3..10 -> "${num(n)} مرات"
    else -> "${num(n)} مرة"
}

private fun countable(items: List<Dhikr>) = items.filter { it.target > 0 }
private fun doneOf(items: List<Dhikr>) = countable(items).count { it.count >= it.target }

@Composable
fun AdhkarScreen(state: AppState, vm: MisbahaViewModel) {
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler(enabled = open != null) { open = null }

    AnimatedContent(
        targetState = open,
        transitionSpec = {
            if (targetState != null) {
                (fadeIn(tween(260)) + slideInHorizontally(tween(260)) { -it / 6 }) togetherWith fadeOut(tween(140))
            } else {
                fadeIn(tween(260)) togetherWith (fadeOut(tween(140)) + slideOutHorizontally(tween(260)) { -it / 6 })
            }
        },
        label = "adhkarNav"
    ) { group ->
        if (group == null) {
            AdhkarHome(state) { open = it }
        } else {
            AdhkarCategory(state, vm, group) { open = null }
        }
    }
}

@Composable
private fun AdhkarHome(state: AppState, onOpen: (String) -> Unit) {
    val today = state.daily[LocalDate.now().toString()] ?: 0
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 16.dp + LocalBottomInset.current),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(Modifier.padding(bottom = 4.dp)) {
                Text("الأذكار", color = MaterialTheme.colorScheme.primary, fontFamily = ThuluthFont, fontWeight = FontWeight.Normal, fontSize = 36.sp)
                Text(
                    "تسبيحاتك اليوم: ${num(today)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item {
            PremiumCard(Modifier.fillMaxWidth(), onClick = { onOpen(FAV) }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    StarBadge { Icon(Icons.Default.Favorite, null, tint = Premium.OnAccent, modifier = Modifier.size(22.dp)) }
                    Column(Modifier.weight(1f)) {
                        Text("المفضلة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Premium.Text)
                        Text(
                            if (state.favorites.isEmpty()) "أضف أذكارك المحببة من أي تصنيف" else "${num(state.favorites.size)} ذكراً محفوظاً",
                            fontSize = 12.sp, color = Premium.TextMuted
                        )
                    }
                    Text("‹", color = Premium.AccentStrong, fontSize = 26.sp)
                }
            }
        }
        items(CATS, key = { it.id }) { cat ->
            val list = state.dhikrs.filter { it.group == cat.id }
            val total = countable(list).size
            val done = doneOf(list)
            PremiumCard(Modifier.fillMaxWidth(), onClick = { onOpen(cat.id) }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    StarBadge { Text(num(CATS.indexOf(cat) + 1), color = Premium.OnAccent, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp) }
                    Column(Modifier.weight(1f)) {
                        Text(cat.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Premium.Text)
                        Text(cat.subtitle, fontSize = 12.sp, color = Premium.TextMuted)
                        Spacer(Modifier.height(8.dp))
                        GoldProgressBar(
                            progress = if (total == 0) 0f else done.toFloat() / total,
                            modifier = Modifier.fillMaxWidth(),
                            barHeight = 6.dp
                        )
                        Text(
                            "${num(list.size)} ذكراً، المكتمل منها ${num(done)}",
                            fontSize = 11.sp, color = Premium.TextMuted, modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    Text("‹", color = Premium.AccentStrong, fontSize = 26.sp)
                }
            }
        }
        item {
            Text(
                "النصوص والمصادر من حصن المسلم وكتب الأذكار المعتمدة.",
                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun AdhkarCategory(state: AppState, vm: MisbahaViewModel, groupId: String, onBack: () -> Unit) {
    val isFav = groupId == FAV
    val title = if (isFav) "المفضلة" else CATS.firstOrNull { it.id == groupId }?.title ?: ""
    val items = if (isFav) state.dhikrs.filter { it.id in state.favorites } else state.dhikrs.filter { it.group == groupId }
    var playing by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmReset by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlyphButton("›", onClick = onBack)
            Column(Modifier.weight(1f)) {
                Text(title, color = MaterialTheme.colorScheme.primary, fontFamily = ThuluthFont, fontWeight = FontWeight.Normal, fontSize = 26.sp)
                Text(
                    "${num(items.size)} ذكراً، المكتمل منها ${num(doneOf(items))}",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (items.isEmpty()) {
            Text(
                "لم تضف أي ذكر إلى المفضلة بعد.\nاضغط على القلب في أي ذكر لإضافته هنا.",
                modifier = Modifier.fillMaxWidth().padding(32.dp),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp + LocalBottomInset.current),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(items, key = { it.id }) { d ->
                    DhikrItemCard(
                        d = d,
                        favorite = d.id in state.favorites,
                        onStart = { playing = d.id },
                        onFavorite = { vm.toggleFavorite(d.id) },
                        onReset = { vm.resetItem(d.id) }
                    )
                }
                if (!isFav) {
                    item {
                        PremiumButton(
                            text = "إعادة عدّادات هذا التصنيف",
                            onClick = { confirmReset = true },
                            icon = Icons.Default.Refresh,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    val id = playing
    if (id != null) {
        TasbihDialog(state, vm, items, id, onChange = { playing = it }, onClose = { playing = null })
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("إعادة العدّادات") },
            text = { Text("ستُصفَّر عدّادات جميع أذكار «$title». لن يتأثر المجموع الكلي.") },
            confirmButton = { TextButton(onClick = { vm.resetGroup(groupId); confirmReset = false }) { Text("إعادة") } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun DhikrItemCard(d: Dhikr, favorite: Boolean, onStart: () -> Unit, onFavorite: () -> Unit, onReset: () -> Unit) {
    val finished = d.target > 0 && d.count >= d.target
    PremiumCard(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Pill(if (d.target > 0) times(d.target) else "بلا عدد محدّد")
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onFavorite) {
                Icon(
                    if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = if (favorite) "إزالة من المفضلة" else "إضافة إلى المفضلة",
                    tint = if (favorite) Premium.Accent else Premium.TextMuted
                )
            }
        }
        if (d.note.isNotBlank()) {
            Text(d.note, fontSize = 12.sp, color = Premium.AccentStrong, textAlign = TextAlign.Center, modifier = Modifier.padding(bottom = 6.dp))
        }
        Text(
            text = d.text,
            color = Premium.Text,
            fontFamily = AppFont,
            fontSize = 22.sp,
            lineHeight = 41.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
        )
        if (d.source.isNotBlank()) {
            Text(
                text = "المصدر: ${d.source}",
                fontSize = 12.sp, lineHeight = 18.sp, color = Premium.AccentStrong,
                textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp)
            )
        }
        OrnamentDivider(Modifier.padding(vertical = 10.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.width(78.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (finished) {
                    Icon(Icons.Default.Check, null, tint = Premium.Accent, modifier = Modifier.size(26.dp))
                    Text("تمّ", fontSize = 12.sp, color = Premium.Accent, fontWeight = FontWeight.Bold)
                } else {
                    Text(
                        if (d.target > 0) "${num(d.count)}/${num(d.target)}" else num(d.count),
                        color = Premium.AccentStrong, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold
                    )
                    if (d.rounds > 0) Text("جولات ${num(d.rounds)}", fontSize = 10.sp, color = Premium.TextMuted)
                }
            }
            PremiumButton(
                text = "ابدأ التسبيح",
                onClick = onStart,
                icon = Icons.Default.PlayArrow,
                filled = true,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onReset) {
                Icon(Icons.Default.Refresh, contentDescription = "إعادة العدّاد", tint = Premium.TextMuted)
            }
        }
    }
}

@Composable
private fun TasbihDialog(
    state: AppState,
    vm: MisbahaViewModel,
    items: List<Dhikr>,
    id: String,
    onChange: (String) -> Unit,
    onClose: () -> Unit
) {
    val index = items.indexOfFirst { it.id == id }
    if (index < 0) {
        LaunchedEffect(Unit) { onClose() }
        return
    }
    val d = items[index]
    val view = LocalView.current
    val progress = if (d.target > 0) (d.count.toFloat() / d.target).coerceIn(0f, 1f) else 0f
    val finished = d.target > 0 && d.count >= d.target

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(AppTheme.colors.background.copy(alpha = 0.97f)).padding(16.dp), contentAlignment = Alignment.Center) {
            PremiumCard(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Pill("${num(index + 1)} من ${num(items.size)}")
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onClose) { Icon(Icons.Default.Close, "إغلاق", tint = Premium.TextMuted) }
                }
                Box(Modifier.heightIn(max = 170.dp).verticalScroll(rememberScrollState())) {
                    Text(
                        d.text, color = Premium.Text, fontFamily = AppFont,
                        fontSize = 20.sp, lineHeight = 36.sp, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (d.source.isNotBlank()) {
                    Text("المصدر: ${d.source}", fontSize = 11.sp, color = Premium.AccentStrong, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
                }
                Spacer(Modifier.height(14.dp))
                Box(
                    Modifier
                        .size(210.dp)
                        .clip(CircleShape)
                        .clickable {
                            val completed = vm.tapItem(d.id)
                            Feedback.play(view, state.settings, completed)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val sw = 14.dp.toPx()
                        val topLeft = Offset(sw / 2, sw / 2)
                        val arc = Size(size.width - sw, size.height - sw)
                        drawArc(Premium.Accent.copy(alpha = 0.2f), 0f, 360f, false, topLeft, arc, style = Stroke(sw, cap = StrokeCap.Round))
                        if (progress > 0f) {
                            drawArc(Premium.goldBrush, -90f, 360f * progress, false, topLeft, arc, style = Stroke(sw, cap = StrokeCap.Round))
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(num(d.count), color = Premium.AccentStrong, fontSize = 58.sp, fontWeight = FontWeight.ExtraBold)
                        Text(
                            when {
                                finished -> "تمّ، المس لجولة جديدة"
                                d.target > 0 -> "من ${num(d.target)}"
                                else -> "المس للتسبيح"
                            },
                            fontSize = 12.sp, color = Premium.TextMuted
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    GlyphButton("›", enabled = index > 0) { onChange(items[index - 1].id) }
                    IconButton(onClick = { vm.resetItem(d.id) }) { Icon(Icons.Default.Refresh, "إعادة العدّاد", tint = Premium.TextMuted) }
                    GlyphButton("‹", enabled = index < items.size - 1) { onChange(items[index + 1].id) }
                }
            }
        }
    }
}

/** شارة نجمة ثمانية ذهبية (مربّعان متداخلان) يوضع داخلها رقم أو أيقونة. */
@Composable
private fun StarBadge(content: @Composable () -> Unit) {
    Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val c = center
            val outer = size.minDimension / 2f
            val inner = outer * 0.7654f
            val path = Path()
            for (k in 0 until 16) {
                val r = if (k % 2 == 0) outer else inner
                val a = Math.toRadians(k * 22.5 - 90.0).toFloat()
                val x = c.x + r * cos(a)
                val y = c.y + r * sin(a)
                if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, Premium.goldBrush)
        }
        content()
    }
}

@Composable
private fun Pill(text: String) {
    Text(
        text, color = Premium.AccentStrong, fontSize = 12.sp, fontWeight = FontWeight.Medium,
        modifier = Modifier
            .clip(CircleShape)
            .background(Premium.Accent.copy(alpha = 0.16f))
            .border(1.dp, Premium.Accent.copy(alpha = 0.4f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 4.dp)
    )
}

@Composable
private fun GlyphButton(glyph: String, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Premium.Accent.copy(alpha = if (enabled) 0.2f else 0.06f))
            .border(1.dp, Premium.Accent.copy(alpha = if (enabled) 0.55f else 0.2f), CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(glyph, color = if (enabled) Premium.AccentStrong else Premium.TextMuted.copy(alpha = 0.4f), fontSize = 24.sp)
    }
}
