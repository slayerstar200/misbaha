package com.misbaha.app

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** ألوان الحبّات والخيط (جزء من رسم المسبحة، لا من ثيم الواجهة). */
class BeadColors(val name: String, val beadDark: Color, val beadLight: Color, val cord: Color)

val BeadThemes: List<BeadColors> = listOf(
    BeadColors("عقيق", Color(0xFF200405), Color(0xFF6E0F2A), Color(0xFFCF9F9F)),
    BeadColors("زمرّد", Color(0xFF02251A), Color(0xFF12945F), Color(0xFFD9C58B)),
    BeadColors("فيروز", Color(0xFF04343C), Color(0xFF22B6C4), Color(0xFFBFD9DC)),
    BeadColors("كهرمان", Color(0xFF4A2202), Color(0xFFEE9B16), Color(0xFFE7CFA8)),
    BeadColors("ليل أزرق", Color(0xFF080F38), Color(0xFF3F5BD8), Color(0xFFC3C9E8)),
    BeadColors("لؤلؤ", Color(0xFF8E877C), Color(0xFFF6F0E4), Color(0xFFD4AF37))
)

/** ما يحتاجه رسم قسم المسبحة: الأسطح من الثيم النشط والحبّات من اختيار المستخدم. */
data class BeadTheme(
    val header: Color, val panel: Color, val area: Color,
    val beadDark: Color, val beadLight: Color, val cord: Color,
    val button: Color, val gold: Color
)

fun beadTheme(i: Int): BeadTheme {
    val c = AppTheme.colors
    val bead = BeadThemes.getOrElse(i) { BeadThemes[0] }
    return BeadTheme(
        header = c.background, panel = c.background, area = c.card,
        beadDark = bead.beadDark, beadLight = bead.beadLight,
        cord = if (c.dark) bead.cord else lerp(bead.cord, c.text, 0.4f),
        button = c.soft, gold = c.accent
    )
}
