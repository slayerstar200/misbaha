package com.misbaha.app

import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** [black] يبدّله زر الهلال: أخضر داكن أو أسود. */
internal object QuranStyle { var black by mutableStateOf(false) }

// ألوان الأقسام تتبع ثيم التطبيق (فاتح/داكن). زر الهلال (أسود) يعمل في الداكن فقط.
private val light: Boolean get() = !AppTheme.colors.dark
private fun pick(day: Long, night: Long) = Color(if (light) day else night)

internal val MushafNight: Color get() = pick(0xFFFAF6EA, if (QuranStyle.black) 0xFF050505 else 0xFF04150E)
internal val MushafPanel: Color get() = pick(0xFFFFFDF6, if (QuranStyle.black) 0xFF121212 else 0xFF082016)
internal val MushafText: Color get() = pick(0xFF14261D, 0xFFF8F6EE)
internal val MushafMuted: Color get() = pick(0xFF4F6157, 0xFFC4CBC6)
internal val Gold: Color get() = pick(0xFF815D0E, 0xFFE3B64F)
internal val GoldSoft: Color get() = pick(0xFFC69A3A, 0xFFF7D58B)
internal val Emerald: Color get() = pick(0xFF0B7A4C, 0xFF16A66C)
/** النص فوق خلفية ذهبية. */
internal val OnGold: Color get() = pick(0xFFFFFFFF, 0xFF14100A)
internal val NightBrush: Brush get() = Brush.verticalGradient(
    if (light) listOf(Color(0xFFFAF6EA), Color(0xFFF1E9D2), Color(0xFFFAF6EA))
    else listOf(Color(0xFF020B08), Color(0xFF06261A), Color(0xFF020705)))
internal val Orange = Color(0xFFF7901E)
internal val HomeNight: Color get() = pick(0xFFFAF6EA, 0xFF121212)
internal val HomeCard: Color get() = pick(0xFFFFFDF6, 0xFF161A18)
internal val HomeLine: Color get() = pick(0xFFD8C58E, 0xFF6E5B2C)

/** زهرة من بتلات على شكل مروحة، مرسومة بالكامل. */
internal fun DrawScope.flower(center: Offset, r: Float) {
    fun petal(angle: Float, length: Float, width: Float, color: Color) = rotate(angle, center) {
        drawOval(color, Offset(center.x - width / 2, center.y - length), Size(width, length * 0.9f))
    }
    for (a in listOf(0f, 72f, 144f, 216f, 288f)) petal(a, r, r * 0.62f, GoldSoft)
    for (a in listOf(36f, 108f, 180f, 252f, 324f)) petal(a, r * 0.85f, r * 0.3f, Gold)
    for (a in listOf(0f, 72f, 144f, 216f, 288f)) petal(a, r * 0.7f, r * 0.3f, Orange)
    drawCircle(Gold, r * 0.2f, center)
}

/** فاصل: خطان ذهبيان بين زهرتين. */
private fun DrawScope.rail(y: Float, r: Float) {
    for (d in listOf(-3.dp.toPx(), 3.dp.toPx()))
        drawLine(Gold.copy(alpha = 0.75f), Offset(r * 2, y + d), Offset(size.width - r * 2, y + d), 1.5.dp.toPx())
}

/** إطار صفحة المصحف: خطوط مزدوجة على الجوانب وفي الأعلى والأسفل، وزهرة في كل ركن. */
internal fun Modifier.mushafFrame(): Modifier = drawBehind {
    val r = 13.dp.toPx()
    for (x in listOf(6.dp.toPx(), 11.dp.toPx())) for (side in listOf(x, size.width - x))
        drawLine(Gold.copy(alpha = 0.75f), Offset(side, r * 2), Offset(side, size.height - r * 2), 1.5.dp.toPx())
    for (y in listOf(r, size.height - r)) {
        rail(y, r)
        flower(Offset(r, y), r)
        flower(Offset(size.width - r, y), r)
    }
}

/** إطار لوحة الأدوات: خط رفيع بلفائف في الركنين العلويين. */
internal fun Modifier.panelFrame(): Modifier = drawBehind {
    val line = Gold.copy(alpha = 0.6f)
    val thin = Stroke(1.2.dp.toPx(), cap = StrokeCap.Round)
    drawRoundRect(line, Offset(5.dp.toPx(), 2.dp.toPx()), Size(size.width - 10.dp.toPx(), size.height - 2.dp.toPx()),
        CornerRadius(8.dp.toPx()), style = thin)
    for ((x, dir) in listOf(5.dp.toPx() to 1f, size.width - 5.dp.toPx() to -1f)) {
        for ((radius, step) in listOf(9.dp.toPx() to 0f, 6.dp.toPx() to 13.dp.toPx())) {
            drawArc(Gold, 0f, 270f, false, Offset(x + dir * step - if (dir < 0) radius else 0f, 2.dp.toPx()),
                Size(radius, radius), style = thin)
            drawArc(Gold, 90f, 270f, false, Offset(x - if (dir < 0) radius else 0f, 2.dp.toPx() + step),
                Size(radius, radius), style = thin)
        }
    }
}

internal enum class Glyph { BACK, NEXT, DOWN, BOOK, LIST, LINES, BOOKMARK, MOON, DOWNLOAD, SPEAKER, SEARCH }

/** أيقونات مرسومة، فلا نعتمد على رموز تنعكس في RTL ولا على مكتبة إضافية. */
@Composable
internal fun GlyphIcon(glyph: Glyph, color: Color, side: Int = 22) {
    Canvas(Modifier.size(side.dp).emboss()) {
        val w = size.width
        val s = Stroke(w * 0.09f, cap = StrokeCap.Round)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(color, Offset(w * x1, w * y1), Offset(w * x2, w * y2), s.width, StrokeCap.Round)
        fun path(build: Path.() -> Unit) = drawPath(Path().apply(build), color, style = s)
        when (glyph) {
            Glyph.BACK -> { line(0.35f, 0.15f, 0.7f, 0.5f); line(0.7f, 0.5f, 0.35f, 0.85f) }
            Glyph.NEXT -> { line(0.65f, 0.15f, 0.3f, 0.5f); line(0.3f, 0.5f, 0.65f, 0.85f) }
            Glyph.DOWN -> { line(0.25f, 0.38f, 0.5f, 0.65f); line(0.5f, 0.65f, 0.75f, 0.38f) }
            Glyph.BOOK -> {
                path { moveTo(w * 0.5f, w * 0.27f); quadraticBezierTo(w * 0.3f, w * 0.12f, w * 0.08f, w * 0.2f)
                    lineTo(w * 0.08f, w * 0.78f); quadraticBezierTo(w * 0.3f, w * 0.72f, w * 0.5f, w * 0.87f)
                    quadraticBezierTo(w * 0.7f, w * 0.72f, w * 0.92f, w * 0.78f); lineTo(w * 0.92f, w * 0.2f)
                    quadraticBezierTo(w * 0.7f, w * 0.12f, w * 0.5f, w * 0.27f); lineTo(w * 0.5f, w * 0.87f) }
                for (y in listOf(0.37f, 0.52f)) { line(0.18f, y, 0.38f, y + 0.04f); line(0.62f, y + 0.04f, 0.82f, y) }
            }
            Glyph.LIST -> for (y in listOf(0.22f, 0.5f, 0.78f)) { line(0.12f, y, 0.14f, y); line(0.34f, y, 0.9f, y) }
            Glyph.LINES -> for (y in listOf(0.15f, 0.38f, 0.62f, 0.85f)) line(0.12f, y, 0.88f, y)
            Glyph.BOOKMARK -> path { moveTo(w * 0.24f, w * 0.1f); lineTo(w * 0.76f, w * 0.1f); lineTo(w * 0.76f, w * 0.9f)
                lineTo(w * 0.5f, w * 0.68f); lineTo(w * 0.24f, w * 0.9f); close() }
            Glyph.MOON -> drawPath(Path().apply { moveTo(w * 0.62f, w * 0.08f)
                cubicTo(w * 0.05f, w * 0.05f, w * -0.02f, w * 0.85f, w * 0.55f, w * 0.92f)
                cubicTo(w * 0.72f, w * 0.94f, w * 0.86f, w * 0.85f, w * 0.93f, w * 0.72f)
                cubicTo(w * 0.45f, w * 0.82f, w * 0.3f, w * 0.3f, w * 0.62f, w * 0.08f); close() }, color)
            Glyph.DOWNLOAD -> { line(0.5f, 0.1f, 0.5f, 0.62f); line(0.28f, 0.42f, 0.5f, 0.64f); line(0.72f, 0.42f, 0.5f, 0.64f)
                line(0.14f, 0.72f, 0.14f, 0.88f); line(0.14f, 0.88f, 0.86f, 0.88f); line(0.86f, 0.88f, 0.86f, 0.72f) }
            Glyph.SPEAKER -> {
                drawPath(Path().apply { moveTo(w * 0.08f, w * 0.35f); lineTo(w * 0.26f, w * 0.35f); lineTo(w * 0.5f, w * 0.14f)
                    lineTo(w * 0.5f, w * 0.86f); lineTo(w * 0.26f, w * 0.65f); lineTo(w * 0.08f, w * 0.65f); close() }, color)
                drawArc(color, -50f, 100f, false, Offset(w * 0.36f, w * 0.3f), Size(w * 0.4f, w * 0.4f), style = s)
                drawArc(color, -50f, 100f, false, Offset(w * 0.26f, w * 0.18f), Size(w * 0.66f, w * 0.66f), style = s)
            }
            Glyph.SEARCH -> { drawCircle(color, w * 0.3f, Offset(w * 0.43f, w * 0.43f), style = s); line(0.66f, 0.66f, 0.9f, 0.9f) }
        }
    }
}

/** نجمة ذهبية بثمانية رؤوس تحمل رقم السورة. */
@Composable
internal fun SuraStar(no: Int) {
    Box(Modifier.size(50.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            for ((scale, color) in listOf(0.72f to Gold, 0.58f to HomeCard, 0.51f to Gold)) {
                val side = size.width * scale
                for (a in listOf(0f, 45f)) rotate(a) {
                    drawRect(color, Offset((size.width - side) / 2, (size.height - side) / 2), Size(side, side))
                }
            }
        }
        Text(no.toString().padStart(2, '0'), color = HomeNight, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
    }
}

/** مصحف مفتوح يعلو بطاقة البداية. */
@Composable
internal fun OpenBook(modifier: Modifier) {
    Canvas(modifier.size(width = 132.dp, height = 84.dp)) {
        val w = size.width
        val h = size.height
        fun shape(color: Color, vararg p: Pair<Float, Float>) = drawPath(Path().apply {
            moveTo(w * p[0].first, h * p[0].second)
            for (i in 1 until p.size) lineTo(w * p[i].first, h * p[i].second)
            close()
        }, color)
        shape(Color(0xFF0F3D2C), 0f to 0.12f, 0.5f to 0.3f, 1f to 0.12f, 1f to 0.76f, 0.5f to 1f, 0f to 0.76f)
        shape(Gold, 0.06f to 0.1f, 0.5f to 0.3f, 0.94f to 0.1f, 0.94f to 0.73f, 0.5f to 0.92f, 0.06f to 0.73f)
        shape(Color(0xFFD9D9D9), 0.09f to 0.08f, 0.5f to 0.3f, 0.91f to 0.08f, 0.91f to 0.68f, 0.5f to 0.86f, 0.09f to 0.68f)
        shape(Color.White, 0.13f to 0.04f, 0.32f to 0.08f, 0.49f to 0.26f, 0.49f to 0.8f, 0.3f to 0.66f, 0.13f to 0.62f)
        shape(Color.White, 0.87f to 0f, 0.68f to 0.06f, 0.51f to 0.26f, 0.51f to 0.8f, 0.7f to 0.66f, 0.87f to 0.62f)
        for (i in 0..3) {
            val y = 0.17f + i * 0.11f
            drawLine(HomeLine, Offset(w * 0.18f, h * y), Offset(w * 0.44f, h * (y + 0.12f)), 2.dp.toPx(), StrokeCap.Round)
            drawLine(HomeLine, Offset(w * 0.56f, h * (y + 0.12f)), Offset(w * 0.82f, h * (y - 0.02f)), 2.dp.toPx(), StrokeCap.Round)
        }
    }
}

@Composable
internal fun FlowerMark(side: Int = 30) {
    Canvas(Modifier.size(side.dp)) { flower(center, size.width / 2) }
}
