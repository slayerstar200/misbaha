package com.misbaha.app

import android.content.Context
import android.media.AudioManager
import android.os.Vibrator
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private enum class Art { TAP, ROUND, SOUND, NEXT, KEYS, SCREEN }

@Composable
internal fun CounterSettingsPage(s: Settings, vm: MisbahaViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val view = LocalView.current
    @Suppress("DEPRECATION")
    val canVibrate = remember { (ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)?.hasVibrator() == true }
    val resume = rememberResumeTick()
    val muted = remember(resume, s.clickSound) {
        (ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager).getStreamVolume(AudioManager.STREAM_MUSIC) == 0
    }
    val off = s.copy(haptics = false, completionVibration = false, clickSound = false)

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).shadow(6.dp, CircleShape).background(MushafPanel, CircleShape)
                .border(1.dp, Gold.copy(alpha = 0.4f), CircleShape).clip(CircleShape).clickable(onClick = onBack)
                .semantics { contentDescription = "رجوع" }, contentAlignment = Alignment.Center) {
                GlyphIcon(Glyph.BACK, Gold, 22)
            }
            Text("العدّاد", Modifier.weight(1f), color = MushafText, fontSize = 32.sp,
                fontFamily = ThuluthFont, textAlign = TextAlign.Center)
            Spacer(Modifier.size(48.dp))
        }
        Ornament()

        // عند التفعيل تُنفَّذ التجربة فوراً ليتأكد المستخدم أن الخيار يعمل
        Option(Art.TAP, "اهتزاز عند كل ضغطة", "اهتزاز خفيف مع كل عدّة", s.haptics,
            warning = if (canVibrate) null else "هذا الجهاز لا يدعم الاهتزاز.", enabled = canVibrate) { on ->
            vm.updateSettings { it.copy(haptics = on) }
            if (on) Feedback.play(view, off.copy(haptics = true), false)
        }
        Option(Art.ROUND, "اهتزاز عند إتمام الجولة", "اهتزاز مميّز عند بلوغ العدد المستهدف", s.completionVibration,
            warning = if (canVibrate) null else "هذا الجهاز لا يدعم الاهتزاز.", enabled = canVibrate) { on ->
            vm.updateSettings { it.copy(completionVibration = on) }
            if (on) Feedback.play(view, off.copy(completionVibration = true), true)
        }
        Option(Art.SOUND, "صوت النقر", "نقرة قصيرة عند كل ضغطة", s.clickSound,
            warning = if (s.clickSound && muted) "صوت الوسائط مكتوم: ارفعه لتسمع النقرة." else null) { on ->
            vm.updateSettings { it.copy(clickSound = on) }
            if (on) Feedback.play(view, off.copy(clickSound = true), false)
        }
        Option(Art.NEXT, "الانتقال التلقائي", "الانتقال إلى الذكر التالي عند إتمام العدد", s.autoAdvance) { on ->
            vm.updateSettings { it.copy(autoAdvance = on) }
        }
        Option(Art.KEYS, "العدّ بالأزرار الصوتية", "يعمل داخل شاشة العدّاد فقط", s.volumeKeys,
            warning = if (s.volumeKeys) "داخل العدّاد لا تغيّر أزرار الصوت مستوى الصوت." else null) { on ->
            vm.updateSettings { it.copy(volumeKeys = on) }
        }

        Text("الشاشة", color = Gold, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Option(Art.SCREEN, "إبقاء الشاشة مضاءة", "أثناء استخدام التطبيق", s.keepScreenOn) { on ->
            vm.updateSettings { it.copy(keepScreenOn = on) }
        }
    }
}

@Composable
private fun Option(
    art: Art, title: String, description: String, checked: Boolean,
    warning: String? = null, enabled: Boolean = true, onChange: (Boolean) -> Unit
) {
    val on = checked && enabled
    AdjustCard(on) {
        Row(
            Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.55f)
                .toggleable(value = on, enabled = enabled, role = Role.Switch, onValueChange = onChange),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArtIcon(art)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(title, color = MushafText, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(description, color = MushafMuted, fontSize = 12.sp)
            }
            CounterSwitch(on)
        }
        if (warning != null) Text(warning, color = Gold, fontSize = 12.sp)
    }
}

@Composable
private fun CounterSwitch(on: Boolean) {
    val track by animateColorAsState(if (on) Gold else MushafText.copy(alpha = 0.14f), tween(250), label = "track")
    val x by animateDpAsState(if (on) 24.dp else 0.dp, tween(250), label = "thumb")
    Box(Modifier.size(width = 56.dp, height = 32.dp).background(track, CircleShape)
        .border(1.dp, Gold.copy(alpha = 0.6f), CircleShape).padding(3.dp)) {
        Box(Modifier.offset(x = x).size(26.dp).shadow(4.dp, CircleShape)
            .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFE9E2D0))), CircleShape))
    }
}

/** أيقونة موحّدة: مربع ذهبي مجسّم عليه رمز داكن. */
@Composable
private fun ArtIcon(art: Art) {
    Canvas(Modifier.size(48.dp)) {
        val w = size.width
        val r = CornerRadius(w * 0.3f)
        val ink = Color(0xFF2A1E05)
        fun p(x: Float, y: Float) = Offset(w * x, w * y)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(ink, p(x1, y1), p(x2, y2), w * 0.065f, StrokeCap.Round)
        fun ring(x: Float, y: Float, radius: Float) = drawCircle(ink, w * radius, p(x, y), style = Stroke(w * 0.065f))
        drawRoundRect(Color(0xFF7A540C), Offset(0f, w * 0.05f), Size(w, w * 0.95f), r)
        drawRoundRect(Brush.linearGradient(listOf(Color(0xFFFFEDAE), Color(0xFFDDAF3F), Color(0xFFB4841C))),
            size = Size(w, w * 0.94f), cornerRadius = r)
        when (art) {
            Art.TAP -> {
                drawRoundRect(ink, p(0.36f, 0.24f), Size(w * 0.28f, w * 0.48f), CornerRadius(w * 0.07f), style = Stroke(w * 0.065f))
                line(0.23f, 0.38f, 0.23f, 0.58f); line(0.77f, 0.38f, 0.77f, 0.58f)
            }
            Art.ROUND -> { ring(0.5f, 0.48f, 0.24f); line(0.39f, 0.49f, 0.47f, 0.57f); line(0.47f, 0.57f, 0.62f, 0.40f) }
            Art.SOUND -> {
                drawPath(Path().apply {
                    moveTo(w * 0.24f, w * 0.39f); lineTo(w * 0.36f, w * 0.39f); lineTo(w * 0.51f, w * 0.26f)
                    lineTo(w * 0.51f, w * 0.70f); lineTo(w * 0.36f, w * 0.57f); lineTo(w * 0.24f, w * 0.57f); close()
                }, ink)
                line(0.63f, 0.39f, 0.63f, 0.57f); line(0.75f, 0.31f, 0.75f, 0.65f)
            }
            // الأسهم إلى اليسار: اتجاه التقدّم في العربية
            Art.NEXT -> for (x in listOf(0.30f, 0.52f)) { line(x + 0.16f, 0.30f, x, 0.48f); line(x, 0.48f, x + 0.16f, 0.66f) }
            Art.KEYS -> {
                drawRoundRect(ink, p(0.30f, 0.22f), Size(w * 0.32f, w * 0.52f), CornerRadius(w * 0.07f), style = Stroke(w * 0.065f))
                line(0.74f, 0.30f, 0.74f, 0.42f); line(0.74f, 0.52f, 0.74f, 0.64f)
            }
            Art.SCREEN -> {
                ring(0.5f, 0.48f, 0.13f)
                line(0.5f, 0.21f, 0.5f, 0.25f); line(0.5f, 0.71f, 0.5f, 0.75f)
                line(0.23f, 0.48f, 0.27f, 0.48f); line(0.73f, 0.48f, 0.77f, 0.48f)
                line(0.31f, 0.29f, 0.33f, 0.31f); line(0.67f, 0.65f, 0.69f, 0.67f)
                line(0.69f, 0.29f, 0.67f, 0.31f); line(0.33f, 0.65f, 0.31f, 0.67f)
            }
        }
    }
}
