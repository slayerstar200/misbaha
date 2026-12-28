package com.misbaha.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import android.graphics.PathMeasure
import kotlin.math.atan2

/** المسبحة: كل عدّة تنقل حبّة من الجهة اليسرى فوق الرأس إلى الخيط الأيمن. */
@Composable
fun BeadsView(count: Int, theme: BeadTheme, modifier: Modifier = Modifier) {
    val move = remember { Animatable(1f) }
    var last by remember { mutableIntStateOf(count) }
    LaunchedEffect(count) {
        val forward = count == last + 1
        last = count
        if (forward) {
            move.snapTo(0f)
            move.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
        } else move.snapTo(1f)
    }
    Canvas(modifier) {
        clipRect {
            drawPattern()
            val w = size.width
            val h = size.height
            val bl = minOf(w * 0.145f, h * 0.14f)
            val bw = bl * 0.76f
            val sp = bl * 1.03f

            val left = Path().apply {
                moveTo(w * 0.30f, h + sp * 2)
                lineTo(w * 0.29f, h * 0.55f)
                cubicTo(w * 0.29f, h * 0.30f, w * 0.40f, h * 0.20f, w * 0.56f, h * 0.17f)
            }
            val cord = Path().apply {
                addPath(left)
                cubicTo(w * 0.60f, h * 0.40f, w * 0.54f, h * 0.65f, w * 0.57f, h + sp * 2)
            }
            val leftLength = PathMeasure(left.asAndroidPath(), false).length
            val measure = PathMeasure(cord.asAndroidPath(), false)
            val pos = FloatArray(2)
            val tan = FloatArray(2)
            drawPath(cord, theme.cord, style = Stroke(bl * 0.07f, cap = StrokeCap.Round))

            val from = leftLength - sp * 0.7f
            val to = leftLength + sp * 0.9f
            val t = move.value

            fun bead(s: Float) {
                if (s < 0f || s > measure.length) return
                measure.getPosTan(s, pos, tan)
                val angle = Math.toDegrees(atan2(tan[1], tan[0]).toDouble()).toFloat() - 90f
                drawBead(Offset(pos[0], pos[1]), bw, bl, angle, theme)
            }

            var k = 0
            while (from - (k + 1 - t) * sp > 0f && k < 40) {
                bead(from - (k + 1 - t) * sp); k++
            }
            if (count > 0) bead(from + (to - from) * t)
            for (i in 0 until minOf(count - 1, 20)) bead(to + (i + t) * sp)

            drawHead(Offset(w * 0.56f, h * 0.17f), bl, theme)
        }
    }
}

private fun DrawScope.drawBead(c: Offset, bw: Float, bl: Float, angle: Float, theme: BeadTheme) {
    rotate(angle, c) {
        val tl = Offset(c.x - bw / 2, c.y - bl / 2)
        val sz = Size(bw, bl)
        drawOval(Color.Black.copy(alpha = 0.35f), tl + Offset(bw * 0.14f, bl * 0.06f), sz)
        drawOval(
            Brush.radialGradient(listOf(theme.beadLight, theme.beadDark), Offset(c.x + bw * 0.15f, c.y + bl * 0.1f), bl * 0.65f),
            tl, sz
        )
        drawOval(Color.Black.copy(alpha = 0.5f), tl, sz, style = Stroke(bw * 0.025f))
        drawOval(Color.White.copy(alpha = 0.75f), Offset(c.x - bw * 0.27f, c.y + bl * 0.04f), Size(bw * 0.11f, bl * 0.25f))
        drawCircle(Color.White.copy(alpha = 0.7f), bw * 0.055f, Offset(c.x - bw * 0.17f, c.y - bl * 0.27f))
    }
}

/** رأس المسبحة (الشاهد) مع الشرّابة. */
private fun DrawScope.drawHead(at: Offset, bl: Float, theme: BeadTheme) {
    var p = at
    listOf(0.78f, 0.66f, 0.54f).forEach { scale ->
        val len = bl * scale
        p += Offset(len * 0.40f, -len * 0.17f)
        drawBead(p, len * 0.66f, len, 66f, theme)
        p += Offset(len * 0.40f, -len * 0.17f)
    }
    for (i in 0 until 9) {
        val x = (i - 4) * bl * 0.07f
        val thread = Path().apply {
            moveTo(p.x, p.y)
            cubicTo(p.x + bl * 0.45f + x, p.y + bl * 0.2f, p.x - bl * 0.2f + x, p.y + bl * 0.8f, p.x + x, p.y + bl * (1.3f + (i % 3) * 0.15f))
        }
        drawPath(thread, theme.beadLight, style = Stroke(bl * 0.04f, cap = StrokeCap.Round))
    }
}

/** زخرفة نجوم خفيفة في الخلفية. */
private fun DrawScope.drawPattern() {
    val cell = size.width / 6f
    val color = AppTheme.colors.text.copy(alpha = 0.045f)
    var y = cell / 2
    while (y < size.height + cell) {
        var x = cell / 2
        while (x < size.width + cell) {
            val c = Offset(x, y)
            for (a in 0 until 8) rotate(a * 45f, c) {
                drawOval(color, Offset(c.x - cell * 0.07f, c.y - cell * 0.42f), Size(cell * 0.14f, cell * 0.34f))
            }
            drawCircle(color, cell * 0.08f, Offset(x + cell / 2, y + cell / 2))
            x += cell
        }
        y += cell
    }
}
