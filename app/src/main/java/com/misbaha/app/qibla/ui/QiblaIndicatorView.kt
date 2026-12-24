package com.misbaha.app.qibla.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.misbaha.app.qibla.domain.QiblaState
import kotlin.math.cos
import kotlin.math.sin

private val Green = Color(0xFF22C55E)
private val Pink = Color(0xFFEC2A6D)
private val Beam = Color(0xFF5B63A8)
private val Ink = Color(0xFF7A7A7A)

/** بوصلة القبلة: القرص يدور مع الهاتف، والمؤشر يصير أخضر عند مواجهة القبلة. */
@Composable
fun QiblaIndicatorView(heading: Float, qibla: Float, state: QiblaState, frozen: Boolean, modifier: Modifier = Modifier) {
    val aligned = state == QiblaState.IN_RANGE && !frozen
    Canvas(modifier.fillMaxWidth().aspectRatio(1f)) {
        val c = center
        val r = size.minDimension / 2f / 1.16f
        fun at(deg: Float, radius: Float): Offset {
            val a = Math.toRadians(deg.toDouble())
            return Offset(c.x + radius * sin(a).toFloat(), c.y - radius * cos(a).toFloat())
        }
        fun label(text: String, deg: Float, radius: Float, textSize: Float) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Ink.toArgb()
                this.textSize = textSize
                textAlign = Paint.Align.CENTER
                typeface = Typeface.DEFAULT_BOLD
            }
            rotate(deg, c) {
                drawContext.canvas.nativeCanvas.drawText(text, c.x, c.y - radius + textSize * 0.35f, paint)
            }
        }

        // الإطار (ثابت)
        for (i in 6 downTo 1) drawCircle(Color.White.copy(alpha = 0.012f), r * (1f + i * 0.022f), c)
        drawCircle(Color(0xFFDADEE1), r, c)
        drawCircle(Color(0xFFF6F6F7), r * 0.95f, c)
        drawCircle(Color(0xFFE1E1E3), r * 0.86f, c)
        drawCircle(Color(0xFFFDF2F5), r * 0.83f, c)

        // القرص الدوّار
        rotate(-heading, c) {
            drawCircle(Color(0xFFB9A0A8), r * 0.805f, c, style = Stroke(r * 0.004f))
            drawCircle(Color(0xFFEBDDE1), r * 0.61f, c, style = Stroke(r * 0.004f))
            for (i in 0 until 16) drawLine(Color(0xFFF0E2E6), c, at(i * 22.5f, r * 0.805f), r * 0.004f)
            star(c, r, 45f, 0.44f, ::at)
            star(c, r, 0f, 0.58f, ::at)
            for (i in 0 until 8) label((i * 45).toString(), i * 45f, r * 0.905f, r * 0.072f)
            listOf("N", "E", "S", "W").forEachIndexed { i, s -> label(s, i * 90f, r * 0.69f, r * 0.15f) }
        }

        // اتجاه القبلة
        val direction = qibla - heading
        val color = if (aligned) Green else Beam
        val beam = Path().apply {
            moveTo(c.x, c.y)
            val a = at(direction - 4f, r * 0.8f)
            val b = at(direction + 4f, r * 0.8f)
            lineTo(a.x, a.y)
            lineTo(b.x, b.y)
            close()
        }
        drawPath(beam, Brush.radialGradient(listOf(color, color.copy(alpha = 0.2f)), c, r * 0.8f))

        val marker = Path().apply {
            val tip = at(direction, r * 1.02f)
            val a = at(direction - 4.5f, r * 1.14f)
            val b = at(direction + 4.5f, r * 1.14f)
            moveTo(tip.x, tip.y)
            lineTo(a.x, a.y)
            lineTo(b.x, b.y)
            close()
        }
        drawPath(marker, if (aligned) Green else Pink)
        if (aligned) drawCircle(Green, r * 0.98f, c, style = Stroke(r * 0.035f))

        kaaba(c, r)
    }
}

private fun DrawScope.star(c: Offset, r: Float, start: Float, length: Float, at: (Float, Float) -> Offset) {
    for (i in 0 until 4) {
        val deg = start + i * 90f
        val tip = at(deg, r * length)
        val left = at(deg - 45f, r * 0.14f)
        val right = at(deg + 45f, r * 0.14f)
        val path = Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(left.x, left.y)
            lineTo(c.x, c.y)
            lineTo(right.x, right.y)
            close()
        }
        drawPath(path, Color(0xFFEAE4E1))
    }
}

/** الكعبة في المركز. */
private fun DrawScope.kaaba(c: Offset, r: Float) {
    drawCircle(Color(0xFFF7F7F8), r * 0.23f, c)
    drawCircle(Color(0xFFDDDDE0), r * 0.23f, c, style = Stroke(r * 0.008f))
    fun p(x: Float, y: Float) = Offset(c.x + r * x, c.y + r * y)
    fun face(color: Color, points: List<Offset>) {
        val path = Path().apply {
            moveTo(points[0].x, points[0].y)
            points.drop(1).forEach { lineTo(it.x, it.y) }
            close()
        }
        drawPath(path, color)
    }
    face(Color(0xFF2E1A78), listOf(p(0f, -0.19f), p(0.17f, -0.11f), p(0f, -0.03f), p(-0.17f, -0.11f)))
    face(Color(0xFF4A2FA0), listOf(p(-0.17f, -0.11f), p(0f, -0.03f), p(0f, 0.18f), p(-0.165f, 0.11f)))
    face(Color(0xFF5B40B0), listOf(p(0.17f, -0.11f), p(0f, -0.03f), p(0f, 0.18f), p(0.165f, 0.11f)))
    face(Color(0xFFFFD27F), listOf(p(-0.169f, -0.06f), p(0f, 0.02f), p(0f, 0.06f), p(-0.168f, -0.02f)))
    face(Color(0xFFFFDC96), listOf(p(0.169f, -0.06f), p(0f, 0.02f), p(0f, 0.06f), p(0.168f, -0.02f)))
}
