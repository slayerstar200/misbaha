package com.misbaha.app

import androidx.compose.ui.graphics.compositeOver
import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/** Design Tokens: ألوان الثيمين الوحيدين (فاتح/داكن) وإعدادات الزجاج. */

/** الفاتح: كريمي وزمردي بإطارات ذهبية. */
val LightColors = AppColors(
    dark = false,
    background = Color(0xFFFAF5E6),
    backgroundEnd = Color(0xFFF1E9D2),
    card = Color(0xFFFFFDF5),
    cardAlt = Color(0xFFF7F0DC),
    soft = Color(0xFFEEE8CB),
    border = Color(0xFFD5B86A),
    text = Color(0xFF10241B),
    textMuted = Color(0xFF48584E),
    accent = Color(0xFF0B5D3B),
    accentStrong = Color(0xFF084A2F),
    accentDeep = Color(0xFF063A25),
    onAccent = Color(0xFFFFE9A8),
    heroStart = Color(0xFFEEE8CB),
    heroEnd = Color(0xFFEEE8CB),
    onHero = Color(0xFF084A2F),
    heroBorder = Color(0xFFD5B86A),
    countdown = Color(0xFF0B6E46),
    time = Color(0xFF0B6E46),
    success = Color(0xFF047857),
    warning = Color(0xFF8F4500),
    danger = Color(0xFFB3261E),
    shadow = Color(0xFF5C4A14),
    stack = Color(0xFFD5B86A)
)

/** الداكن: زمردي وذهبي كما في الصورة المرجعية. */
val DarkColors = AppColors(
    dark = true,
    background = Color(0xFF083527),
    backgroundEnd = Color(0xFF041F17),
    card = Color(0xFF0E3F2F),
    cardAlt = Color(0xFF134936),
    soft = Color(0xFF1A4A32),
    border = Color(0xFF9C8039),
    text = Color(0xFFFFF8E7),
    textMuted = Color(0xFFC3D5C6),
    accent = Color(0xFFE2B955),
    accentStrong = Color(0xFFF2D17A),
    accentDeep = Color(0xFFC4962F),
    onAccent = Color(0xFF1A1304),
    heroStart = Color(0xFF0E3F2F),
    heroEnd = Color(0xFF0E3F2F),
    onHero = Color(0xFFF2D17A),
    heroBorder = Color(0xFF9C8039),
    countdown = Color(0xFF5BE3A4),
    time = Color(0xFF5BE3A4),
    success = Color(0xFF5BE3A4),
    warning = Color(0xFFFFC266),
    danger = Color(0xFFFFC2BA),
    shadow = Color(0xFF000000),
    stack = Color(0xFF0A2C20)
)

fun buildPalette(dark: Boolean): AppColors = if (dark) DarkColors else LightColors

/** 15 إعداداً للزجاج (القيم 0..1 ما لم يُذكر غير ذلك). لون الزجاج يتبع الثيم دائماً. */
data class GlassConfig(
    val enabled: Boolean = true, val opacity: Float = 0.8f, val frost: Float = 0.4f,
    val light: Float = 0.5f, val reflection: Float = 0.4f, val angle: Float = 0.3f,
    val border: Float = 0.15f, val borderWidth: Float = 0.1f, val shadow: Float = 0.2f, val glow: Float = 0f,
    val corner: Float = 0.6f, val lens: Boolean = true, val lensStrength: Float = 0.5f,
    val lensSpeed: Float = 0.5f, val autoReduce: Boolean = true
)

data class DesignConfig(val glass: GlassConfig = GlassConfig())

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

/** طبقات الزجاج: يستعملها الرسم وحساب وضوح النص معاً. */
class GlassLayers(val fill: Color, val frost: Color, val light: Color, val reflection: Color, val lens: Color)

fun glassLayers(g: GlassConfig, c: AppColors, weak: Boolean, blur: Boolean = false): GlassLayers {
    val soften = if (blur && c.dark) 0.5f else 1f   // التمويه يضيف سطوعاً من الخلف
    val shine = (if (c.dark) 0.06f else 0.45f) * soften
    return GlassLayers(
        lerp(c.card, c.accent, 0.08f).copy(alpha = if (weak) 0.96f else if (blur) 0.50f + 0.35f * g.opacity else 0.65f + 0.33f * g.opacity),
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
            GlassConfig(
                p.getBoolean("enabled", g.enabled), f("opacity", g.opacity), f("frost", g.frost),
                f("light", g.light), f("reflection", g.reflection), f("angle", g.angle), f("border", g.border),
                f("borderWidth", g.borderWidth), f("shadow", g.shadow), f("glow", g.glow), f("corner", g.corner),
                p.getBoolean("lens", g.lens), f("lensStrength", g.lensStrength), f("lensSpeed", g.lensSpeed),
                p.getBoolean("autoReduce", g.autoReduce)
            )
        )
    }

    fun save(d: DesignConfig) {
        val g = d.glass
        p.edit()
            // مفاتيح الثيمات القديمة لم تعد مستعملة
            .remove("accent").remove("gradient").remove("amoled").remove("tint")
            .putBoolean("enabled", g.enabled).putFloat("opacity", g.opacity)
            .putFloat("frost", g.frost).putFloat("light", g.light).putFloat("reflection", g.reflection)
            .putFloat("angle", g.angle).putFloat("border", g.border).putFloat("borderWidth", g.borderWidth)
            .putFloat("shadow", g.shadow).putFloat("glow", g.glow).putFloat("corner", g.corner)
            .putBoolean("lens", g.lens).putFloat("lensStrength", g.lensStrength).putFloat("lensSpeed", g.lensSpeed)
            .putBoolean("autoReduce", g.autoReduce).apply()
    }
}
