package com.misbaha.app

import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Color

/** ثيمات قسم المسبحة (كلها داكنة حتى تبرز الحبّات). */
data class BeadTheme(
    val name: String,
    val header: Color, val panel: Color, val area: Color,
    val beadDark: Color, val beadLight: Color, val cord: Color,
    val button: Color, val gold: Color
)

val BeadThemes: List<BeadTheme> = listOf(
    BeadTheme("عقيق", Color(0xFF202020), Color(0xFF111111), Color(0xFF222222),
        Color(0xFF200405), Color(0xFF6E0F2A), Color(0xFFCF9F9F), Color(0xFF8D3B72), Color(0xFFEFBA55)),
    BeadTheme("زمرّد", Color(0xFF10231C), Color(0xFF07140F), Color(0xFF0E2119),
        Color(0xFF02251A), Color(0xFF12945F), Color(0xFFD9C58B), Color(0xFF17684A), Color(0xFFF0CE72)),
    BeadTheme("فيروز", Color(0xFF12262B), Color(0xFF08161A), Color(0xFF10242A),
        Color(0xFF04343C), Color(0xFF22B6C4), Color(0xFFBFD9DC), Color(0xFF14707C), Color(0xFFF2D58A)),
    BeadTheme("كهرمان", Color(0xFF271C10), Color(0xFF160F07), Color(0xFF241A0E),
        Color(0xFF4A2202), Color(0xFFEE9B16), Color(0xFFE7CFA8), Color(0xFF8A5314), Color(0xFFFFCF66)),
    BeadTheme("ليل أزرق", Color(0xFF151A30), Color(0xFF0A0D1C), Color(0xFF131830),
        Color(0xFF080F38), Color(0xFF3F5BD8), Color(0xFFC3C9E8), Color(0xFF37479E), Color(0xFFE8C877)),
    BeadTheme("لؤلؤ", Color(0xFF26262B), Color(0xFF151519), Color(0xFF25252B),
        Color(0xFF8E877C), Color(0xFFF6F0E4), Color(0xFFD4AF37), Color(0xFF6B6256), Color(0xFFF1D58E))
)

/** أسطح قسم المسبحة من ثيم التطبيق، وألوان الحبّات من اختيار المستخدم. */
fun beadTheme(i: Int): BeadTheme {
    val c = AppTheme.colors
    val bead = BeadThemes.getOrElse(i) { BeadThemes[0] }
    return bead.copy(
        header = c.background, panel = c.background, area = c.card, button = c.soft, gold = c.accent,
        cord = if (c.dark) bead.cord else lerp(bead.cord, c.text, 0.4f)
    )
}
