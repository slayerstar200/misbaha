package com.misbaha.app

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val GoldLight = Color(0xFFFFEDAE)
private val GoldMid = Color(0xFFDDAF3F)
private val GoldDeep = Color(0xFF8C6210)

/** المظهر: خياران فقط (فاتح/داكن)، يُطبَّق الاختيار فوراً ويُحفظ تلقائياً. */
@Composable
fun DesignEditor(mode: ThemeMode, onModeChange: (ThemeMode) -> Unit) {
    val dark = mode == ThemeMode.DARK
    val track by animateColorAsState(if (dark) Color(0xFF15130E) else Color(0xFFF4EBD3), tween(450), label = "track")
    val thumbTop by animateColorAsState(if (dark) Color(0xFF3A3120) else Color(0xFFFFFFFF), tween(450), label = "thumbTop")
    val thumbBottom by animateColorAsState(if (dark) Color(0xFF221D13) else Color(0xFFFFF4D6), tween(450), label = "thumbBottom")

    Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
        val outer = RoundedCornerShape(36.dp)
        BoxWithConstraints(
            Modifier.widthIn(max = 420.dp).fillMaxWidth().shadow(10.dp, outer).background(track, outer)
                .border(1.dp, GoldMid.copy(alpha = 0.55f), outer).padding(8.dp)
        ) {
            val half = maxWidth / 2
            // الإزاحة تنعكس تلقائياً مع اتجاه RTL
            val x by animateDpAsState(if (dark) half else 0.dp,
                spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow), label = "thumb")
            val inner = RoundedCornerShape(29.dp)
            Box(
                Modifier.offset(x = x).width(half).height(156.dp).shadow(8.dp, inner)
                    .background(Brush.verticalGradient(listOf(thumbTop, thumbBottom)), inner)
                    .border(1.5.dp, Brush.verticalGradient(listOf(GoldLight, GoldDeep)), inner)
            )
            Row(Modifier.fillMaxWidth().selectableGroup()) {
                for (m in listOf(ThemeMode.LIGHT, ThemeMode.DARK)) {
                    val on = m == mode
                    val zoom by animateFloatAsState(if (on) 1f else 0.82f, tween(350), label = "zoom")
                    val ink by animateColorAsState(
                        if (dark) (if (on) GoldLight else Color(0xFFA89F8A))
                        else (if (on) Color(0xFF6E4C08) else Color(0xFF8A7F65)), tween(450), label = "ink")
                    Column(
                        Modifier.weight(1f).height(156.dp).selectable(
                            selected = on, role = Role.RadioButton,
                            interactionSource = remember { MutableInteractionSource() }, indication = null
                        ) { if (!on) onModeChange(m) }.semantics(mergeDescendants = true) {},
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (m == ThemeMode.LIGHT) Sun3d(Modifier.size(82.dp).scale(zoom))
                        else Moon3d(Modifier.size(82.dp).scale(zoom))
                        Spacer(Modifier.height(10.dp))
                        Text(if (m == ThemeMode.LIGHT) "فاتح" else "داكن", color = ink, fontSize = 18.sp,
                            fontWeight = if (on) FontWeight.Bold else FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun Sun3d(modifier: Modifier) = Canvas(modifier) {
    val w = size.width
    val c = center
    val down = Offset(0f, w * 0.035f)
    for (i in 0 until 8) {
        val a = i * Math.PI / 4
        val dir = Offset(kotlin.math.cos(a).toFloat(), kotlin.math.sin(a).toFloat())
        val from = c + dir * (w * 0.34f)
        val to = c + dir * (w * 0.45f)
        drawLine(GoldDeep, from + down, to + down, w * 0.085f, StrokeCap.Round)
        drawLine(GoldMid, from, to, w * 0.075f, StrokeCap.Round)
        drawLine(GoldLight, from - down * 0.4f, to - down * 0.4f, w * 0.025f, StrokeCap.Round)
    }
    drawCircle(Color.Black.copy(alpha = 0.22f), w * 0.25f, c + down * 1.8f)
    drawCircle(
        Brush.radialGradient(listOf(GoldLight, GoldMid, GoldDeep), c - Offset(w * 0.09f, w * 0.1f), w * 0.4f),
        w * 0.25f, c)
    drawCircle(Color.White.copy(alpha = 0.55f), w * 0.05f, c - Offset(w * 0.09f, w * 0.11f))
}

@Composable
private fun Moon3d(modifier: Modifier) = Canvas(modifier) {
    val w = size.width
    fun crescent(dy: Float): Path {
        val full = Path().apply { addOval(Rect(Offset(w * 0.48f, w * 0.52f + dy), w * 0.38f)) }
        val bite = Path().apply { addOval(Rect(Offset(w * 0.66f, w * 0.38f + dy), w * 0.31f)) }
        return Path().apply { op(full, bite, PathOperation.Difference) }
    }
    drawPath(crescent(w * 0.06f), Color.Black.copy(alpha = 0.22f))
    drawPath(crescent(w * 0.03f), GoldDeep)
    drawPath(crescent(0f), Brush.linearGradient(listOf(GoldLight, GoldMid, GoldDeep),
        Offset(w * 0.1f, w * 0.15f), Offset(w * 0.75f, w * 0.95f)))
    drawCircle(GoldLight, w * 0.035f, Offset(w * 0.76f, w * 0.27f))
    drawCircle(GoldMid, w * 0.022f, Offset(w * 0.86f, w * 0.48f))
}
