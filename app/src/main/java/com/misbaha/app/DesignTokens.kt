package com.misbaha.app

import androidx.compose.ui.graphics.compositeOver
import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/** Design Tokens: مصدر الألوان والزجاج الوحيد. */
class Swatch(val name: String, val color: Color)

val Accents = listOf(
    Swatch("ذهبي ملكي", Color(0xFFD4AF37)), Swatch("ذهبي دافئ", Color(0xFFE0A526)),
    Swatch("ذهب وردي", Color(0xFFB76E79)), Swatch("شامبانيا", Color(0xFFC9AE7C)),
    Swatch("برونزي", Color(0xFFA97142)), Swatch("نحاسي", Color(0xFFB87333)),
    Swatch("زمردي", Color(0xFF1F8A68)), Swatch("فيروزي", Color(0xFF148F9E)),
    Swatch("ياقوتي", Color(0xFF2F5FD0)), Swatch("عقيقي", Color(0xFF9B2D4F)),
    Swatch("البنفسجي الأصلي", Color(0xFF5155DB))
)
val Gradients = listOf(
    Swatch("رمال", Color(0xFFD4AF37)), Swatch("فجر", Color(0xFFE8836B)), Swatch("واحة", Color(0xFF1F8A68)),
    Swatch("سماء", Color(0xFF3F7BD8)), Swatch("غسق", Color(0xFF7A55C7)), Swatch("حجر", Color(0xFF808890))
)
val GlassTints = listOf("الثيم", "أبيض", "ذهبي", "دخاني")

/** 16 إعداداً للزجاج (القيم 0..1 ما لم يُذكر غير ذلك). */
data class GlassConfig(
    val enabled: Boolean = true, val tint: Int = 0, val opacity: Float = 0.8f, val frost: Float = 0.4f,
    val light: Float = 0.5f, val reflection: Float = 0.4f, val angle: Float = 0.3f,
    val border: Float = 0.5f, val borderWidth: Float = 0.4f, val shadow: Float = 0.4f, val glow: Float = 0.4f,
    val corner: Float = 0.6f, val lens: Boolean = true, val lensStrength: Float = 0.5f,
    val lensSpeed: Float = 0.5f, val autoReduce: Boolean = true
)

data class DesignConfig(
    val accent: Int = 0, val gradient: Int = 0, val amoled: Boolean = false, val glass: GlassConfig = GlassConfig()
)

fun contrast(a: Color, b: Color): Float {
    val x = a.luminance(); val y = b.luminance()
    return (maxOf(x, y) + 0.05f) / (minOf(x, y) + 0.05f)
}

/** يقرّب اللون من [to] حتى يصبح مقروءاً فوق [on]. */
private fun readable(c: Color, on: Color, to: Color, min: Float = 4.5f): Color {
    var k = 0f
    var out = c
    while (contrast(out, on) < min && k < 1f) { k += 0.05f; out = lerp(c, to, k.coerceAtMost(1f)) }
    return out
}

fun buildPalette(d: DesignConfig, dark: Boolean): AppColors {
    val base = Accents.getOrElse(d.accent) { Accents[0] }.color
    val tint = Gradients.getOrElse(d.gradient) { Gradients[0] }.color
    val black = dark && d.amoled
    val bg = if (black) Color.Black else if (dark) lerp(Color(0xFF101012), tint, 0.16f) else lerp(Color(0xFFFCFBF8), tint, 0.20f)
    val bgEnd = if (black) Color.Black else if (dark) lerp(Color(0xFF101012), tint, 0.02f) else lerp(Color(0xFFFCFBF8), tint, 0.03f)
    val card = if (black) Color(0xFF0B0B0C) else if (dark) lerp(Color(0xFF1B1B1F), base, 0.05f) else Color.White
    val soft = lerp(card, base, if (dark) 0.18f else 0.12f)
    val ink = if (dark) Color.White else Color.Black
    val accent = readable(readable(base, soft, ink), bg, ink)
    val strong = readable(readable(base, soft, ink, 6f), bg, ink)
    val hero = readable(base, Color.White, Color.Black)
    return AppColors(
        dark, bg, card, lerp(card, base, 0.04f), soft, lerp(card, base, 0.35f),
        if (dark) Color(0xFFF3F1EA) else Color(0xFF201E19), readable(if (dark) Color(0xFFBDB9AE) else Color(0xFF59554A), bg, ink),
        accent, strong, lerp(accent, ink, 0.25f),
        if (contrast(accent, Color.White) >= contrast(accent, Color.Black)) Color.White else Color.Black,
        hero, lerp(hero, Color.Black, 0.25f), if (dark) Color(0xFFFFB4AB) else Color(0xFFB3261E), bgEnd
    )
}

/** طبقات الزجاج: يستعملها الرسم وحساب وضوح النص معاً. */
class GlassLayers(val fill: Color, val frost: Color, val light: Color, val reflection: Color, val lens: Color)

fun glassLayers(g: GlassConfig, c: AppColors, weak: Boolean, blur: Boolean = false): GlassLayers {
    val tint = when (g.tint) { 1 -> Color.White; 2 -> Color(0xFFD4AF37); 3 -> Color(0xFF606066); else -> c.accent }
    val soften = if (blur && c.dark) 0.5f else 1f   // التمويه يضيف سطوعاً من الخلف
    val shine = (if (c.dark) 0.06f else 0.45f) * soften
    return GlassLayers(
        lerp(c.card, tint, 0.12f).copy(alpha = if (weak) 0.96f else if (blur) 0.50f + 0.35f * g.opacity else 0.65f + 0.33f * g.opacity),
        Color.White.copy(alpha = g.frost * soften * if (c.dark) 0.06f else 0.35f),
        Color.White.copy(alpha = if (weak) 0f else g.light * shine),
        Color.White.copy(alpha = if (weak) 0f else g.reflection * shine),
        c.accent.copy(alpha = if (weak || !g.lens) 0f else 0.22f * g.lensStrength)
    )
}

/** ألوان نص شريط التنقل (المختار، غير المختار) مقروءة فوق أسوأ نقطة من الزجاج. */
fun navTextColors(g: GlassConfig, c: AppColors, weak: Boolean, blur: Boolean = false): Pair<Color, Color> {
    val worst = glassWorst(g, c, weak, blur)
    val ink = if (c.dark) Color.White else Color.Black
    return readable(c.accentStrong, worst, ink) to readable(c.textMuted, worst, ink)
}

fun glassWorst(g: GlassConfig, c: AppColors, weak: Boolean, blur: Boolean = false): Color {
    if (!g.enabled) return c.card
    val l = glassLayers(g, c, weak, blur)
    // التمويه يمزج العناصر الملونة بما حولها، فنفترض مزيجاً نصفه بلون الثيم
    var out = l.fill.compositeOver(if (blur) lerp(c.background, c.accent, 0.5f) else c.background)
    // الداكن: أفتح تراكب ممكن. الفاتح: الطبقات البيضاء تزيد الوضوح فنحسب العدسة وحدها.
    if (c.dark) for (layer in listOf(l.frost, l.light, l.reflection)) out = layer.compositeOver(out)
    return l.lens.compositeOver(out)
}

/** تخزين محلي مستقل؛ لا يمس بيانات التطبيق الحالية. لا يُكتب إلا عند الحفظ. */
class DesignStore(context: Context) {
    private val p = context.applicationContext.getSharedPreferences("design_prefs", Context.MODE_PRIVATE)

    fun load(): DesignConfig {
        val g = GlassConfig()
        fun f(k: String, def: Float) = p.getFloat(k, def).coerceIn(0f, 1f)
        return DesignConfig(
            p.getInt("accent", 0), p.getInt("gradient", 0), p.getBoolean("amoled", false),
            GlassConfig(
                p.getBoolean("enabled", g.enabled), p.getInt("tint", g.tint), f("opacity", g.opacity), f("frost", g.frost),
                f("light", g.light), f("reflection", g.reflection), f("angle", g.angle), f("border", g.border),
                f("borderWidth", g.borderWidth), f("shadow", g.shadow), f("glow", g.glow), f("corner", g.corner),
                p.getBoolean("lens", g.lens), f("lensStrength", g.lensStrength), f("lensSpeed", g.lensSpeed),
                p.getBoolean("autoReduce", g.autoReduce)
            )
        )
    }

    fun save(d: DesignConfig) {
        val g = d.glass
        p.edit().putInt("accent", d.accent).putInt("gradient", d.gradient).putBoolean("amoled", d.amoled)
            .putBoolean("enabled", g.enabled).putInt("tint", g.tint).putFloat("opacity", g.opacity)
            .putFloat("frost", g.frost).putFloat("light", g.light).putFloat("reflection", g.reflection)
            .putFloat("angle", g.angle).putFloat("border", g.border).putFloat("borderWidth", g.borderWidth)
            .putFloat("shadow", g.shadow).putFloat("glow", g.glow).putFloat("corner", g.corner)
            .putBoolean("lens", g.lens).putFloat("lensStrength", g.lensStrength).putFloat("lensSpeed", g.lensSpeed)
            .putBoolean("autoReduce", g.autoReduce).apply()
    }
}
