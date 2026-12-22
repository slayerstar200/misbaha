package com.misbaha.app.qibla.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.misbaha.app.qibla.domain.QiblaState
import com.misbaha.app.AppTheme
import com.misbaha.app.tr

private val Green = Color(0xFF2ECC71)
private val Orange = Color(0xFFFF9800)

/** مؤشر القبلة: رمادي = بحث، أخضر متوهّج = داخل النطاق، برتقالي = خرج من النطاق. */
@Composable
fun QiblaIndicatorView(heading: Float, qibla: Float, state: QiblaState, frozen: Boolean, modifier: Modifier = Modifier) {
    val ring = if (frozen) AppTheme.colors.border else when (state) {
        QiblaState.SEARCHING -> AppTheme.colors.textMuted
        QiblaState.IN_RANGE -> Green
        QiblaState.OUT_OF_RANGE -> Orange
    }
    val muted = AppTheme.colors.textMuted
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.size(260.dp)) {
            val c = center; val rad = size.minDimension / 2f - 18f
            if (state == QiblaState.IN_RANGE && !frozen) {
                drawCircle(Green.copy(alpha = 0.14f), rad + 14f, c)
                drawCircle(Green.copy(alpha = 0.28f), rad + 6f, c, style = Stroke(10f))
            }
            drawCircle(ring, rad, c, style = Stroke(6f))
            // قرص الشمال: يدور عكس اتجاه الهاتف
            rotate(-heading, c) {
                drawLine(muted, Offset(c.x, c.y - rad), Offset(c.x, c.y - rad + 22f), strokeWidth = 5f)
            }
            // مؤشر القبلة + رمز الكعبة
            rotate(qibla - heading, c) {
                drawLine(ring, c, Offset(c.x, c.y - rad + 30f), strokeWidth = 8f)
                drawRect(Color(0xFF202020), Offset(c.x - 14f, c.y - rad - 10f), Size(28f, 28f))
                drawRect(Color(0xFFD4AF37), Offset(c.x - 14f, c.y - rad - 2f), Size(28f, 5f))
            }
            // اتجاه الهاتف (ثابت أعلى الشاشة)
            val tri = Path().apply {
                moveTo(c.x, c.y - rad - 22f); lineTo(c.x - 10f, c.y - rad - 4f); lineTo(c.x + 10f, c.y - rad - 4f); close()
            }
            drawPath(tri, ring)
            drawCircle(ring, 8f, c)
        }
        Text(
            when {
                frozen -> tr("جارٍ تثبيت القراءة…", "Stabilisation…")
                state == QiblaState.IN_RANGE -> tr("✓ أنت في اتجاه القبلة", "✓ Vous faites face à la Qibla")
                state == QiblaState.OUT_OF_RANGE -> tr("ابتعدت عن الاتجاه", "Hors direction")
                else -> tr("أدِر الهاتف نحو القبلة", "Tournez vers la Qibla")
            },
            fontWeight = FontWeight.Bold, color = if (frozen) muted else ring
        )
    }
}
