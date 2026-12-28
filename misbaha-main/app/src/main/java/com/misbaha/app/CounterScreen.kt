package com.misbaha.app

import android.app.Activity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CounterScreen(state: AppState, vm: MisbahaViewModel, paceMs: Double?, onTap: () -> Unit) {
    var showSettings by remember { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }

    val d = state.selected
    val theme = beadTheme(state.settings.beadTheme)
    val group = state.dhikrs.filter { it.group == d.group }
    val index = group.indexOfFirst { it.id == d.id }
    fun step(delta: Int) = vm.select(group[(index + delta + group.size) % group.size].id)

    val context = LocalContext.current
    val countText = num(d.count)

    val float: () -> Unit = {
        if (FloatingMisbaha.show(context, countText, AppTheme.colors.accent.toArgb())) {
            (context as? Activity)?.moveTaskToBack(true)
        }
    }

    if (state.settings.beadType == 1) {
        Column(
            Modifier.fillMaxSize().background(theme.panel).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            RizwanCounter(
                count = countText,
                onPlus = onTap,
                onMinus = { vm.undo() },
                onReset = { confirmReset = true },
                onSettings = { showSettings = true }
            )
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                Chevron(pointRight = rtl, color = theme.gold) { step(-1) }
                Text(
                    d.text, color = theme.gold, fontFamily = AppFont, fontWeight = FontWeight.Bold,
                    fontSize = if (d.text.length > 80) 18.sp else 26.sp,
                    lineHeight = if (d.text.length > 80) 28.sp else 40.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).clickable { showPicker = true }
                )
                Chevron(pointRight = !rtl, color = theme.gold) { step(1) }
            }
            if (d.target > 0) Text("$countText / ${num(d.target)}", color = theme.gold, fontSize = 16.sp)
            TextButton(onClick = float, modifier = Modifier.padding(vertical = 8.dp)) {
                Text("المسبحة العائمة", color = theme.gold, fontWeight = FontWeight.Bold)
            }
        }
    } else Column(Modifier.fillMaxSize().background(theme.panel), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().background(theme.header).padding(vertical = 14.dp), Alignment.Center) {
            Text("المسبحة", color = AppTheme.colors.accent, fontFamily = ThuluthFont, fontWeight = FontWeight.Normal, fontSize = 30.sp)
        }

        Box(
            Modifier.fillMaxWidth().height(104.dp).clickable { showPicker = true }.padding(horizontal = 16.dp),
            Alignment.Center
        ) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    d.text, color = theme.gold, fontFamily = AppFont, fontWeight = FontWeight.Bold,
                    fontSize = if (d.text.length > 80) 19.sp else 32.sp,
                    lineHeight = if (d.text.length > 80) 30.sp else 48.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
            Chevron(pointRight = rtl, color = theme.gold) { step(-1) }
            RoundButton(Icons.Default.Settings, "الإعدادات", theme) { showSettings = true }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(countText, color = theme.gold, fontSize = 60.sp, fontFamily = AppFont, maxLines = 1)
                if (d.target > 0) Text("/ " + num(d.target), color = theme.gold.copy(alpha = 0.6f), fontSize = 14.sp)
            }
            RoundButton(Icons.Default.Refresh, "تصفير", theme) { confirmReset = true }
            Chevron(pointRight = !rtl, color = theme.gold) { step(1) }
        }

        Box(
            Modifier
                .padding(top = 6.dp, bottom = 10.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(theme.button)
                .clickable(onClick = float)
                .padding(horizontal = 24.dp, vertical = 10.dp)
        ) {
            Text("المسبحة العائمة", color = theme.gold, fontWeight = FontWeight.Bold)
        }

        val tap by rememberUpdatedState(onTap)
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(theme.area)
                .pointerInput(Unit) { detectTapGestures { tap() } }
                .pointerInput(Unit) {
                    var drag = 0f
                    var done = false
                    detectVerticalDragGestures(onDragStart = { drag = 0f; done = false }) { _, dy ->
                        drag += dy
                        if (!done && drag > 30.dp.toPx()) { done = true; tap() }
                    }
                },
            Alignment.Center
        ) {
            when (state.settings.beadType) {
                2 -> SimpleCounter(d, theme)
                3 -> DotsCounter(d, theme)
                else -> key(d.id) { BeadsView(d.count, theme, Modifier.fillMaxSize()) }
            }
        }
    }

    if (showSettings) {
        ModalBottomSheet(onDismissRequest = { showSettings = false }, containerColor = AppTheme.colors.card) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("الإعدادات", color = AppTheme.colors.text, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())

                Text("اختر نوع المسبحة", color = AppTheme.colors.text)
                val types = listOf(
                    "مسبحة", "عدادة رقمية",
                    "عدادة بسيطة", "نقاط"
                )
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    types.forEachIndexed { i, name ->
                        Chip(name, state.settings.beadType == i) { vm.updateSettings { it.copy(beadType = i) } }
                    }
                }

                Text("لون الحبّات", color = AppTheme.colors.text)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    BeadThemes.forEachIndexed { i, t ->
                        Column(
                            Modifier.clickable { vm.updateSettings { it.copy(beadTheme = i) } },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                Modifier.size(48.dp).clip(CircleShape).background(t.beadLight)
                                    .border(if (state.settings.beadTheme == i) 4.dp else 1.dp,
                                        if (state.settings.beadTheme == i) AppTheme.colors.text else t.beadDark, CircleShape)
                            )
                            Text(t.name, color = AppTheme.colors.text, fontSize = 12.sp)
                        }
                    }
                }

                SheetRow("تنبيه الاهتزاز كل 100 مرة") {
                    AppSwitch(state.settings.vibrate100, { on -> vm.updateSettings { it.copy(vibrate100 = on) } })
                }
                SheetRow("كلمة التسبيح", onClick = { showSettings = false; showPicker = true }) {
                    Text(d.text, color = AppTheme.colors.text, maxLines = 1, modifier = Modifier.widthIn(max = 160.dp))
                }
                SheetRow("تراجع عن آخر تسبيحة", onClick = { vm.undo() }) {
                    Text(countText, color = AppTheme.colors.text)
                }
                Text(
                    "الجولات: " + num(d.rounds) + "  •  " +
                        "اليوم: " + num(state.daily[LocalDate.now().toString()] ?: 0) + "  •  " +
                        "الإجمالي: " + num(state.total),
                    color = AppTheme.colors.text.copy(alpha = 0.7f), fontSize = 13.sp
                )
            }
        }
    }

    if (showPicker) {
        DhikrPickerDialog(state = state, vm = vm, onDismiss = { showPicker = false })
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("تصفير العدّاد؟") },
            text = { Text(d.text) },
            confirmButton = {
                TextButton(onClick = { vm.resetCurrent(); confirmReset = false }) { Text("تصفير") }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun RoundButton(icon: ImageVector, label: String, theme: BeadTheme, onClick: () -> Unit) {
    Box(
        Modifier.size(50.dp).clip(CircleShape).background(theme.button).clickable(onClick = onClick),
        Alignment.Center
    ) { Icon(icon, label, tint = theme.gold, modifier = Modifier.size(28.dp)) }
}

@Composable
private fun Chevron(pointRight: Boolean, color: Color, onClick: () -> Unit) {
    Canvas(Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onClick)) {
        val tip = if (pointRight) size.width * 0.66f else size.width * 0.34f
        val back = if (pointRight) size.width * 0.38f else size.width * 0.62f
        drawLine(color, Offset(back, size.height * 0.25f), Offset(tip, size.height * 0.5f), 4.dp.toPx(), StrokeCap.Round)
        drawLine(color, Offset(tip, size.height * 0.5f), Offset(back, size.height * 0.75f), 4.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(10.dp))
            .background(if (selected) AppTheme.colors.accent else AppTheme.colors.soft)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) { Text((if (selected) "✓ " else "") + text, color = if (selected) AppTheme.colors.onAccent else AppTheme.colors.text, fontWeight = FontWeight.Bold) }
}

@Composable
private fun SheetRow(title: String, onClick: (() -> Unit)? = null, end: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(AppTheme.colors.cardAlt)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = AppTheme.colors.text, modifier = Modifier.weight(1f))
        end()
    }
}

@Composable
private fun SimpleCounter(d: Dhikr, theme: BeadTheme) {
    Box(Modifier.size(230.dp), Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(theme.button)
            val w = 12.dp.toPx()
            val progress = if (d.target > 0) (d.count.toFloat() / d.target).coerceIn(0f, 1f) else 0f
            drawArc(theme.gold, -90f, 360f * progress, false, Offset(w, w), Size(size.width - 2 * w, size.height - 2 * w),
                style = Stroke(w, cap = StrokeCap.Round))
        }
        Text(num(d.count), color = AppTheme.colors.accent, fontSize = 64.sp, fontWeight = FontWeight.Bold)
    }
}

/** نقاط بعدد الهدف (أو 33)، تمتلئ مع كل تسبيحة. */
@Composable
private fun DotsCounter(d: Dhikr, theme: BeadTheme) {
    val total = if (d.target in 1..100) d.target else 33
    val filled = if (d.count == 0) 0 else (d.count - 1) % total + 1
    Canvas(Modifier.fillMaxSize().padding(24.dp)) {
        val columns = if (total > 50) 10 else 7
        val rows = (total + columns - 1) / columns
        val cell = minOf(size.width / columns, size.height / rows)
        val x0 = (size.width - cell * columns) / 2
        val y0 = (size.height - cell * rows) / 2
        for (i in 0 until total) {
            val c = Offset(x0 + cell * (i % columns + 0.5f), y0 + cell * (i / columns + 0.5f))
            if (i < filled) drawCircle(theme.gold, cell * 0.34f, c)
            else drawCircle(theme.cord.copy(alpha = 0.35f), cell * 0.34f, c, style = Stroke(cell * 0.07f))
        }
    }
}
