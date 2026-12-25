package com.misbaha.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** محرر المظهر: مسودة تُعاين فوراً ولا تُطبّق إلا بالحفظ. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DesignEditor(mode: ThemeMode, systemDark: Boolean, onSaveMode: (ThemeMode) -> Unit) {
    val ctx = LocalContext.current
    var d by remember { mutableStateOf(AppTheme.design) }
    var m by remember { mutableStateOf(mode) }
    val dark = m == ThemeMode.DARK || (m == ThemeMode.SYSTEM && systemDark)
    val c = buildPalette(d, dark)
    val g = d.glass
    fun glass(x: GlassConfig) { d = d.copy(glass = x) }

    // المعاينة
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.backgroundBrush).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.card).padding(12.dp)) {
            Text("معاينة", color = c.text)
            Text("سبحان الله وبحمده", color = c.textMuted)
            Box(Modifier.padding(top = 8.dp).clip(CircleShape).background(c.accent).padding(horizontal = 18.dp, vertical = 8.dp)) {
                Text("زر", color = c.onAccent)
            }
        }
        GlassSurface(g, c, 1, 3, Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(14.dp), Arrangement.SpaceAround) {
                listOf("الأذكار", "المسبحة", "القبلة").forEachIndexed { i, t -> Text(t, color = if (i == 1) c.accentStrong else c.textMuted) }
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button({ DesignStore(ctx).save(d); AppTheme.design = d; onSaveMode(m) }, Modifier.weight(1f)) { Text("حفظ") }
        OutlinedButton({ d = DesignConfig(); m = ThemeMode.SYSTEM }) { Text("الافتراضي") }
    }

    @Composable
    fun chips(labels: List<String>, selected: Int, on: (Int) -> Unit) = FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.forEachIndexed { i, t -> FilterChip(selected == i, { on(i) }, { Text(t) }) }
    }
    @Composable
    fun swatches(list: List<Swatch>, selected: Int, on: (Int) -> Unit) {
        Text(list.getOrElse(selected) { list[0] }.name)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            list.forEachIndexed { i, s ->
                Box(Modifier.size(44.dp).clip(CircleShape).background(s.color)
                    .border(if (selected == i) 4.dp else 0.dp, if (selected == i) MaterialTheme.colorScheme.onSurface else s.color, CircleShape)
                    .semantics { contentDescription = s.name }.clickable { on(i) })
            }
        }
    }
    @Composable
    fun toggle(title: String, value: Boolean, on: (Boolean) -> Unit) = Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f)); Switch(value, on)
    }
    @Composable
    fun slide(title: String, value: Float, on: (Float) -> Unit) = Column { Text(title); Slider(value, on) }

    SettingsSection("الوضع") {
        val modes = listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK)
        chips(listOf("حسب النظام", "فاتح", "داكن", "AMOLED"), if (m == ThemeMode.DARK && d.amoled) 3 else modes.indexOf(m)) {
            m = modes.getOrElse(it) { ThemeMode.DARK }
            d = d.copy(amoled = it == 3)
        }
    }
    SettingsSection("اللون الرئيسي") { swatches(Accents, d.accent) { d = d.copy(accent = it) } }
    SettingsSection("الخلفية المتدرجة") { swatches(Gradients, d.gradient) { d = d.copy(gradient = it) } }
    SettingsSection("الزجاج السائل") {
        toggle("تفعيل الزجاج", g.enabled) { glass(g.copy(enabled = it)) }
        Text("لون الزجاج"); chips(GlassTints, g.tint) { glass(g.copy(tint = it)) }
        slide("العتامة", g.opacity) { glass(g.copy(opacity = it)) }
        slide("التغبيش", g.frost) { glass(g.copy(frost = it)) }
        slide("الإضاءة", g.light) { glass(g.copy(light = it)) }
        slide("الانعكاس", g.reflection) { glass(g.copy(reflection = it)) }
        slide("موضع الانعكاس", g.angle) { glass(g.copy(angle = it)) }
        slide("سطوع الحافة", g.border) { glass(g.copy(border = it)) }
        slide("سُمك الحافة", g.borderWidth) { glass(g.copy(borderWidth = it)) }
        slide("عمق الظل", g.shadow) { glass(g.copy(shadow = it)) }
        slide("توهج الظل", g.glow) { glass(g.copy(glow = it)) }
        slide("استدارة الزوايا", g.corner) { glass(g.copy(corner = it)) }
        toggle("حركة العدسة", g.lens) { glass(g.copy(lens = it)) }
        slide("قوة العدسة", g.lensStrength) { glass(g.copy(lensStrength = it)) }
        slide("سرعة العدسة", g.lensSpeed) { glass(g.copy(lensSpeed = it)) }
        toggle("تخفيف تلقائي للأجهزة الضعيفة", g.autoReduce) { glass(g.copy(autoReduce = it)) }
    }
}
