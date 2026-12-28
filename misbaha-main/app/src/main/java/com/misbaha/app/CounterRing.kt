package com.misbaha.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/**
 * العدّاد الدائري الفاخر : إطار مزدوج (ذهبي + زمردي)، قوس تقدّم ذهبي متوهّج،
 * زخرفة نجمة ثمانية خفيفة داخل القرص، ورقم مركزي مع نبضة ضوئية ناعمة عند كل عدّة.
 * الدائرة كلها قابلة للنقر.
 */
@Composable
fun CounterRing(
    count: Int,
    target: Int,
    countText: String,
    subText: String,
    ringSize: Dp,
    onTap: () -> Unit
) {
    val progress = if (target > 0) (count.toFloat() / target).coerceIn(0f, 1f) else 0f
    val animated by animateFloatAsState(targetValue = progress, animationSpec = tween(300), label = "ring")

    // تأثير ناعم عند تغيّر العدّاد : نبضة ضوئية + ارتداد خفيف للرقم
    val pulse = remember { Animatable(1f) }
    val bounce = remember { Animatable(1f) }
    LaunchedEffect(count) {
        launch {
            pulse.snapTo(0f)
            pulse.animateTo(1f, tween(500))
        }
        bounce.snapTo(0.94f)
        bounce.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium))
    }

    Box(
        modifier = Modifier
            .size(ringSize)
            .shadow(
                elevation = 14.dp,
                shape = CircleShape,
                ambientColor = Premium.Accent.copy(alpha = 0.35f),
                spotColor = Premium.Accent.copy(alpha = 0.5f)
            )
            .clip(CircleShape)
            .clickable(onClickLabel = "زيادة العدّ", role = Role.Button) { onTap() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(ringSize)) {
            drawRing(animated = animated, hasTarget = target > 0, pulse = pulse.value)
        }

        Column(
            modifier = Modifier.graphicsLayer {
                scaleX = bounce.value
                scaleY = bounce.value
            },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val factor = when {
                count >= 100_000 -> 0.16f
                count >= 10_000 -> 0.20f
                count >= 1_000 -> 0.24f
                else -> 0.29f
            }
            Text(
                text = countText,
                fontSize = (ringSize.value * factor).sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                color = Premium.Text
            )
            Text(
                text = subText,
                fontSize = (ringSize.value * 0.055f).coerceAtLeast(13f).sp,
                color = Premium.AccentStrong
            )
        }
    }
}

private fun DrawScope.drawRing(animated: Float, hasTarget: Boolean, pulse: Float) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val outerR = size.minDimension / 2f

    // 1) الإطار الذهبي الخارجي الرفيع
    val goldSweep = Brush.sweepGradient(
        colors = listOf(Premium.AccentDeep, Premium.AccentStrong, Premium.Accent, Premium.AccentStrong, Premium.AccentDeep),
        center = center
    )
    drawCircle(
        brush = goldSweep,
        radius = outerR - 1.5.dp.toPx(),
        center = center,
        style = Stroke(width = 2.5.dp.toPx())
    )

    // 2) خلفية القرص الزمردية
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Premium.Soft, Premium.CardAlt, Premium.OnAccent),
            center = center,
            radius = outerR
        ),
        radius = outerR - 4.dp.toPx(),
        center = center
    )

    // 3) الإطار الثاني (زمردي فاتح) لإطار مزدوج
    drawCircle(
        color = Premium.Soft.copy(alpha = 0.9f),
        radius = outerR - 9.dp.toPx(),
        center = center,
        style = Stroke(width = 2.dp.toPx())
    )
    drawCircle(
        color = Premium.Accent.copy(alpha = 0.35f),
        radius = outerR - 13.dp.toPx(),
        center = center,
        style = Stroke(width = 1.dp.toPx())
    )

    // 4) الزخرفة الهندسية (نجمة ثمانية) داخل القرص
    val innerR = outerR - 36.dp.toPx()
    val star = Premium.Accent.copy(alpha = 0.10f)
    val line = Stroke(width = 1.2.dp.toPx())
    for (k in 0..1) {
        val half = innerR * (if (k == 0) 0.70f else 0.46f)
        val box = Size(half * 2f, half * 2f)
        val tl = Offset(center.x - half, center.y - half)
        drawRect(color = star, topLeft = tl, size = box, style = line)
        rotate(degrees = 45f, pivot = center) {
            drawRect(color = star, topLeft = tl, size = box, style = line)
        }
    }
    drawCircle(color = star, radius = innerR * 0.22f, center = center, style = line)

    // 5) مسار التقدّم + القوس الذهبي المتوهّج
    val ringStroke = 12.dp.toPx()
    val arcR = outerR - 24.dp.toPx()
    val arcTopLeft = Offset(center.x - arcR, center.y - arcR)
    val arcSize = Size(arcR * 2f, arcR * 2f)
    drawCircle(
        color = Premium.Text.copy(alpha = 0.10f),
        radius = arcR,
        center = center,
        style = Stroke(width = ringStroke)
    )
    if (hasTarget && animated > 0f) {
        val sweep = 360f * animated.coerceAtMost(1f)
        rotate(degrees = -90f, pivot = center) {
            drawArc(
                color = Premium.Accent.copy(alpha = 0.25f),
                startAngle = 0f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = ringStroke + 8.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(Premium.AccentDeep, Premium.Accent, Premium.AccentStrong, Premium.AccentDeep),
                    center = center
                ),
                startAngle = 0f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = ringStroke, cap = StrokeCap.Round)
            )
        }
    }

    // 6) نبضة ضوئية تتّسع وتتلاشى عند كل عدّة
    if (pulse < 1f) {
        drawCircle(
            color = Premium.AccentStrong.copy(alpha = (1f - pulse) * 0.45f),
            radius = arcR * (0.55f + 0.5f * pulse),
            center = center,
            style = Stroke(width = 3.dp.toPx())
        )
    }
}
