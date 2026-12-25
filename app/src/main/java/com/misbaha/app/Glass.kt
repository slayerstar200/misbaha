package com.misbaha.app

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.border

/** سطح زجاجي. [index] من [count]: موضع العدسة خلف العنصر المختار. */
@Composable
fun GlassSurface(
    g: GlassConfig, c: AppColors, index: Int, count: Int,
    modifier: Modifier = Modifier, content: @Composable () -> Unit
) {
    val ctx = LocalContext.current
    val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val power = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
    val weak = g.autoReduce && (am.isLowRamDevice || am.memoryClass < 192 || Build.VERSION.SDK_INT < 28 || power.isPowerSaveMode)
    val still = Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val slot = (index + 0.5f) / count
    val x by animateFloatAsState(
        if (rtl) 1f - slot else slot,
        if (still || weak || !g.lens) snap() else tween((600 - 450 * g.lensSpeed).toInt()), label = "lens"
    )
    val shape = RoundedCornerShape((8 + 28 * g.corner).dp)
    if (!g.enabled) {
        Box(modifier.clip(shape).drawBehind { drawRect(c.card) }) { content() }
        return
    }
    val tint = when (g.tint) { 1 -> Color.White; 2 -> Color(0xFFD4AF37); 3 -> Color(0xFF606066); else -> c.accent }
    // اللون يُمزج بخفة مع البطاقة، والشفافية لا تقل عن 65% حفاظاً على وضوح النص
    val fill = lerp(c.card, tint, 0.10f)
    val alpha = if (weak) 0.96f else 0.65f + 0.33f * g.opacity
    val shine = if (c.dark) 0.10f else 0.45f
    Box(
        modifier
            .shadow(if (weak) 0.dp else (14 * g.shadow).dp, shape,
                ambientColor = lerp(Color.Black, c.accent, g.glow), spotColor = lerp(Color.Black, c.accent, g.glow))
            .clip(shape)
            .drawBehind {
                drawRect(fill.copy(alpha = alpha))
                drawRect(Color.White.copy(alpha = g.frost * if (c.dark) 0.05f else 0.25f))
                if (weak) return@drawBehind
                drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = g.light * shine), Color.Transparent)))
                val a = size.width * g.angle
                drawRect(Brush.linearGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = g.reflection * shine), Color.Transparent),
                    start = Offset(a, 0f), end = Offset(a + size.width * 0.35f, size.height)))
                if (g.lens) {
                    val at = Offset(size.width * x, size.height * 0.4f)
                    val radius = size.width / count * 0.8f
                    drawCircle(Brush.radialGradient(
                        listOf(c.accent.copy(alpha = 0.35f * g.lensStrength), Color.Transparent), at, radius), radius, at)
                }
            }
            .border((0.5f + 1.5f * g.borderWidth).dp,
                lerp(c.border, Color.White, g.border * 0.6f).copy(alpha = 0.8f), shape)
    ) { content() }
}
