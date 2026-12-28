package com.misbaha.app

import android.graphics.Path
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.drawscope.draw
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** المساحة التي يغطيها الشريط السفلي؛ تضيفها القوائم في نهاية محتواها. */
val LocalBottomInset = compositionLocalOf { 0.dp }

/** موضع المحتوى (المصدر) وموضع السطح الزجاجي فوقه. */
class Backdrop {
    var source by mutableStateOf(Offset.Zero)
    var bar by mutableStateOf(Rect.Zero)
}

@Composable
fun realBlurActive(g: GlassConfig): Boolean =
    Build.VERSION.SDK_INT >= 31 && g.enabled && !(g.autoReduce && isWeakDevice(LocalContext.current))

/** يرسم المحتوى، ثم يعيد رسم الجزء الواقع خلف الشريط مموَّهاً (Android 12+). */
@Composable
fun Modifier.blurSource(backdrop: Backdrop, g: GlassConfig): Modifier =
    if (Build.VERSION.SDK_INT >= 31 && realBlurActive(g)) blurSource31(backdrop, g) else this

@RequiresApi(31)
@Composable
private fun Modifier.blurSource31(backdrop: Backdrop, g: GlassConfig): Modifier {
    val content = remember { RenderNode("content") }
    val blurred = remember { RenderNode("blurred") }
    return onGloballyPositioned { backdrop.source = it.positionInRoot() }.drawWithContent {
        val canvas = drawContext.canvas.nativeCanvas
        if (!canvas.isHardwareAccelerated) {
            drawContent()
            return@drawWithContent
        }
        content.setPosition(0, 0, size.width.toInt(), size.height.toInt())
        val recording = content.beginRecording()
        try {
            draw(this, layoutDirection, Canvas(recording), size) { this@drawWithContent.drawContent() }
        } finally {
            content.endRecording()
        }
        canvas.drawRenderNode(content)

        val bar = backdrop.bar.translate(-backdrop.source)
        if (bar.width < 1f || bar.height < 1f) return@drawWithContent
        val radius = (3 + 29 * g.frost).dp.toPx()
        blurred.setPosition(0, 0, bar.width.toInt(), bar.height.toInt())
        blurred.setRenderEffect(RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP))
        val c = blurred.beginRecording()
        c.translate(-bar.left, -bar.top)
        c.drawRenderNode(content)
        blurred.endRecording()

        val corner = (8 + 28 * g.corner).dp.toPx()
        val clip = Path().apply { addRoundRect(bar.left, bar.top, bar.right, bar.bottom, corner, corner, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(clip)
        canvas.translate(bar.left, bar.top)
        canvas.drawRenderNode(blurred)
        canvas.restore()
    }
}
