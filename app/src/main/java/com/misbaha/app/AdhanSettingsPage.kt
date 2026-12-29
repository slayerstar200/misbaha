package com.misbaha.app

import android.Manifest
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.util.Locale
import kotlin.math.*
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** صفحة الأذان: واجهة فقط؛ الحفظ في AdhanStore والجدولة في AdhanScheduler. */
@Composable
internal fun AdhanPage() {
    val ctx = LocalContext.current
    val store = remember { AdhanStore(ctx) }
    var cfg by remember { mutableStateOf(store.load()) }
    var tick by remember { mutableIntStateOf(0) }
    val resume = rememberResumeTick()
    val notifOk = remember(tick, resume) { notificationsOn(ctx) }
    val exactAlarmOk = remember(tick, resume) {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            (ctx.getSystemService(android.content.Context.ALARM_SERVICE) as android.app.AlarmManager).canScheduleExactAlarms()
    }
    fun update(n: AdhanConfig) { cfg = n; store.save(n); AdhanScheduler.reschedule(ctx) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }

    val times = remember(resume) {
        runCatching {
            PrayerAdjustStore(ctx).load()
                .apply(PrayerCalc.compute(LocalDate.now(), AdhanScheduler.currentCity(ctx))).times
        }.getOrNull()
    }
    var saved by remember { mutableStateOf(false) }
    val playing = AdhanService.playing
    LaunchedEffect(resume) {
        AdhanScheduler.reschedule(ctx)
    }

    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(AppTheme.colors.backgroundBrush)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(510f / 274f).clip(RoundedCornerShape(18.dp))) {
            Image(painterResource(R.drawable.adhan_header), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, AppTheme.colors.background.copy(alpha = 0.9f)))).padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("الأذان", color = AppTheme.colors.accent, fontSize = 32.sp, fontFamily = ThuluthFont)
                Text("وقت الصلاة .. حياة أجمل", color = AppTheme.colors.text, fontSize = 12.sp)
            }
        }

        Glass(glow = cfg.enabled) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("حالة الأذان: " + if (cfg.enabled) "مفعل ✓" else "متوقف",
                        color = if (cfg.enabled) AppTheme.colors.success else AppTheme.colors.textMuted, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("تشغيل تلقائي عند دخول الوقت، حتى والتطبيق مغلق", color = AppTheme.colors.textMuted, fontSize = 12.sp)
                }
                GoldSwitch(cfg.enabled) { on ->
                    update(cfg.copy(enabled = on))
                    if (on && needsNotifRequest(ctx) && Build.VERSION.SDK_INT >= 33) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }

        if (!exactAlarmOk) Glass {
            Text("صلاحية المنبّهات الدقيقة غير مفعّلة. قد يتأخر الأذان عن وقت الصلاة؛ فعّلها ليعمل في الوقت المحدد.",
                color = AppTheme.colors.accent, fontSize = 13.sp)
            GoldButton("السماح بالمنبّهات الدقيقة") {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    try {
                        ctx.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                            .setData(android.net.Uri.parse("package:" + ctx.packageName))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } catch (_: Exception) {
                        ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                            .setData(android.net.Uri.parse("package:" + ctx.packageName))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
            }
        }

        if (!notifOk) Glass {
            Text("الإشعارات غير مفعّلة: لن يظهر إشعار الأذان ولا زر الإيقاف.", color = Color(0xFFFF8A80), fontSize = 13.sp)
            if (Build.VERSION.SDK_INT >= 33 && needsNotifRequest(ctx))
                GoldButton("السماح بالإشعارات") { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }
            GoldButton("فتح إعدادات الإشعارات") { openNotificationSettings(ctx) }
        }

        Title("مواقيت الصلاة")
        Text("اضغط على الصلاة لتفعيل أذانها أو إيقافه", Modifier.fillMaxWidth(), color = AppTheme.colors.textMuted,
            fontSize = 11.sp, textAlign = TextAlign.Center)
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            val icons = listOf("🌅", "☀️", "⛅", "🌇", "🌙")
            for (i in 0..4) {
                val on = cfg.prayers[i]
                val arch = RoundedCornerShape(topStartPercent = 50, topEndPercent = 50, bottomStartPercent = 12, bottomEndPercent = 12)
                Column(
                    Modifier.weight(1f).clip(arch).background(if (on) AppTheme.colors.success.copy(alpha = 0.25f) else AppTheme.colors.text.copy(alpha = 0.08f))
                        .border(if (on) 2.dp else 1.dp, if (on) AppTheme.colors.success else AppTheme.colors.border, arch)
                        .toggleable(on, role = Role.Switch) { v ->
                            update(cfg.copy(prayers = cfg.prayers.toMutableList().also { it[i] = v }))
                        }.padding(vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(icons[i], fontSize = 20.sp)
                    Text(AdhanNames.ar[i], color = AppTheme.colors.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(times?.getOrNull(AdhanNames.timeIndex[i])
                        ?.let { "%02d:%02d".format(Locale.US, it.hour, it.minute) } ?: "--:--",
                        color = if (on) AppTheme.colors.accent else AppTheme.colors.textMuted, fontSize = 12.sp)
                }
            }
        }

        Title("طريقة التنبيه لكل صلاة")
        Text("اختر طريقة التنبيه بصورة مستقلة لكل صلاة. تبقى الإشعارات ظاهرة حتى عند اختيار الصامت.",
            Modifier.fillMaxWidth(), color = AppTheme.colors.textMuted, fontSize = 12.sp, textAlign = TextAlign.Center)
        for (i in 0..4) {
            val selected = cfg.prayerModes.getOrElse(i) { PrayerAlertMode.SOUND }
            Glass {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(AdhanNames.ar[i], Modifier.weight(1f), color = AppTheme.colors.text,
                        fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(if (cfg.prayers[i]) "مفعّل" else "متوقف", color = if (cfg.prayers[i]) AppTheme.colors.success else AppTheme.colors.textMuted,
                        fontSize = 11.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppChip("🔊 صوت", Modifier.weight(1f), on = selected == PrayerAlertMode.SOUND) {
                        update(cfg.copy(prayerModes = cfg.prayerModes.toMutableList().also { it[i] = PrayerAlertMode.SOUND }))
                    }
                    AppChip("📳 اهتزاز", Modifier.weight(1f), on = selected == PrayerAlertMode.VIBRATE) {
                        update(cfg.copy(prayerModes = cfg.prayerModes.toMutableList().also { it[i] = PrayerAlertMode.VIBRATE }))
                    }
                    AppChip("🔕 صامت", Modifier.weight(1f), on = selected == PrayerAlertMode.SILENT) {
                        update(cfg.copy(prayerModes = cfg.prayerModes.toMutableList().also { it[i] = PrayerAlertMode.SILENT }))
                    }
                }
            }
        }

        Glass {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("السماح بالأذان أثناء الوضع الصامت", color = AppTheme.colors.text, fontWeight = FontWeight.Bold)
                    Text("يشغّل الأذان باستخدام مستوى صوت المنبّه حتى عندما يكون الهاتف على الصامت. قد يظل وضع عدم الإزعاج خاضعاً لإعدادات النظام.",
                        color = AppTheme.colors.textMuted, fontSize = 11.sp)
                }
                GoldSwitch(cfg.playInSilentMode) { update(cfg.copy(playInSilentMode = it)) }
            }
        }

        Title("إعدادات الأذان")
        Glass {
            Text("♫ نوع الأذان", color = AppTheme.colors.accent, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppChip("أذان كامل", Modifier.weight(1f), on = cfg.mode == AdhanMode.FULL) { update(cfg.copy(mode = AdhanMode.FULL)) }
                AppChip("تنبيه قصير", Modifier.weight(1f), on = cfg.mode == AdhanMode.SHORT) { update(cfg.copy(mode = AdhanMode.SHORT)) }
            }
            Text("المؤذن", color = AppTheme.colors.accent, fontWeight = FontWeight.Bold)
            AdhanVoice.values().forEach { v ->
                AppChip(v.title, Modifier.fillMaxWidth(), on = cfg.voice == v) {
                    update(cfg.copy(voice = v))
                    if (playing) AdhanService.start(ctx, -1, cfg.mode)
                }
            }
        }

        Glass(glow = playing) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier.size(56.dp).clip(CircleShape).border(2.dp, AppTheme.colors.accent, CircleShape)
                        .clickable(onClickLabel = if (playing) "إيقاف" else "تشغيل") {
                            if (playing) AdhanService.stop(ctx) else AdhanService.start(ctx, -1, cfg.mode)
                        },
                    contentAlignment = Alignment.Center
                ) { Text(if (playing) "■" else "▶", color = AppTheme.colors.accent, fontSize = 22.sp) }
                Column(Modifier.weight(1f)) {
                    Text("معاينة الأذان", color = AppTheme.colors.text, fontWeight = FontWeight.Bold)
                    Waveform(playing)
                }
            }
        }

        GoldButton(if (saved) "تم الحفظ ✓" else "حفظ الإعدادات") { update(cfg); saved = true }
        Text("للتأكد من عمل الأذان والشاشة مقفلة، اسمح للتطبيق بالعمل دون قيود البطارية. رمز المنبّه الصغير في شريط الحالة طبيعي.",
            color = AppTheme.colors.textMuted, fontSize = 12.sp)
        GoldButton("إعدادات تحسين البطارية") {
            ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

@Composable
private fun Glass(glow: Boolean = false, content: @Composable ColumnScope.() -> Unit) = AdjustCard(glow, content)

@Composable
private fun Title(text: String) = Text("◆  $text  ◆", Modifier.fillMaxWidth(), color = AppTheme.colors.accent,
    fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)

@Composable
private fun GoldButton(text: String, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(CircleShape)
            .background(Brush.horizontalGradient(listOf(Color(0xFFB8860B), Color(0xFFF6D57A), Color(0xFFB8860B))))
            .clickable(onClick = onClick).padding(12.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, color = Color(0xFF14100A), fontWeight = FontWeight.Bold) }
}

@Composable
private fun GoldSwitch(checked: Boolean, onChange: (Boolean) -> Unit) = Switch(
    checked, onChange,
    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AppTheme.colors.success)
)

@Composable
private fun Waveform(active: Boolean) {
    // تتحرك أثناء التشغيل فقط، فلا رسم متكرر وهي ساكنة
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(active) { while (active) { delay(90); phase += 0.6f } }
    Canvas(Modifier.fillMaxWidth().height(34.dp)) {
        val step = size.width / 40
        for (i in 0 until 40) {
            val h = size.height * (0.2f + 0.8f * abs(sin(i * 0.55f + phase) * cos(i * 0.17f)))
            val x = step * (i + 0.5f)
            drawLine(AppTheme.colors.accent, Offset(x, (size.height - h) / 2), Offset(x, (size.height + h) / 2), step * 0.45f)
        }
    }
}
