package com.misbaha.app.qibla.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.misbaha.app.R
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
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
        Box(Modifier.fillMaxWidth().aspectRatio(960f / 752f)) {
            Image(painterResource(R.drawable.qibla_compass), null, Modifier.fillMaxSize())
            // طبقة حيّة فوق الصورة: الكعبة تدور على القرص المائل، وعند وصولها أعلى (أمام السهم) تكون متجهاً للقبلة
            Canvas(Modifier.fillMaxSize()) {
                val cx = size.width * 0.505f; val cy = size.height * 0.40f
                val rx = size.width * 0.36f; val ry = size.height * 0.29f
                val a = Math.toRadians((qibla - heading).toDouble())
                val p = Offset(cx + rx * sin(a).toFloat(), cy - ry * cos(a).toFloat())
                val u = size.width / 100f
                if (state == QiblaState.IN_RANGE && !frozen) {
                    drawOval(Green.copy(alpha = 0.35f), Offset(cx - rx, cy - ry), Size(rx * 2, ry * 2), style = Stroke(u * 4f))
                    drawCircle(Green.copy(alpha = 0.45f), u * 10f, p)
                }
                drawCircle(Color.White, u * 6.8f, p)
                drawCircle(ring, u * 6.8f, p, style = Stroke(u * 1.4f))
                drawRect(Color(0xFF202020), Offset(p.x - u * 3.6f, p.y - u * 3.6f), Size(u * 7.2f, u * 7.2f))
                drawRect(Color(0xFFD4AF37), Offset(p.x - u * 3.6f, p.y - u * 1.9f), Size(u * 7.2f, u * 1.3f))
            }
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
