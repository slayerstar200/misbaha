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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
            Text("الإشعارات غير مفعّلة: لن يظهر إشعار الأذان ولا زر الإيقاف.", color = AppTheme.colors.danger, fontSize = 13.sp)
            if (Build.VERSION.SDK_INT >= 33 && needsNotifRequest(ctx))
                GoldButton("السماح بالإشعارات") { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }
            GoldButton("فتح إعدادات الإشعارات") { openNotificationSettings(ctx) }
        }

        if (cfg.enabled) Glass {
            Text("إن لم يصل الأذان، أزل تقييد البطارية عن التطبيق، وفعّل «التشغيل التلقائي» إن وُجد في هاتفك.",
                color = AppTheme.colors.textMuted, fontSize = 12.sp)
            GoldButton("إعدادات التطبيق") {
                runCatching {
                    ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                        .setData(android.net.Uri.parse("package:" + ctx.packageName))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }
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

        Title("خيارات متقدمة")
        Glass {
            OptionRow("اهتزاز مصاحب للأذان", "يهتز الهاتف ما دام الأذان يعمل.", cfg.vibrateWithAdhan) {
                update(cfg.copy(vibrateWithAdhan = it))
            }
            OptionRow("إيقاف الأذان عند قلب الهاتف", "اقلب الهاتف على وجهه لإيقاف الصوت. قد لا يعمل في بعض الأجهزة والشاشة مطفأة.", cfg.stopOnFlip) {
                update(cfg.copy(stopOnFlip = it))
            }
            OptionRow("تشغيل الشاشة أثناء الأذان", "تضيء الشاشة دون فتح القفل. قد تمنعه بعض الأجهزة.", cfg.screenOn) {
                update(cfg.copy(screenOn = it))
            }
            OptionRow("الإشعار المستمر", "يعرض الصلاة القادمة والوقت المتبقي في مركز الإشعارات.", cfg.persistent) { on ->
                update(cfg.copy(persistent = on))
                if (on && needsNotifRequest(ctx) && Build.VERSION.SDK_INT >= 33) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            Text("التحويل إلى الصامت بعد الأذان", color = AppTheme.colors.text, fontWeight = FontWeight.Bold)
            Text("يبدأ بعد 5 دقائق من وقت الصلاة ثم يعود الصوت تلقائياً.", color = AppTheme.colors.textMuted, fontSize = 11.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (m in listOf(0, 10, 20, 30)) AppChip(if (m == 0) "متوقف" else "$m د", Modifier.weight(1f), on = cfg.silentMinutes == m) {
                    update(cfg.copy(silentMinutes = m))
                }
            }
            val policyOk = remember(resume) {
                (ctx.getSystemService(android.content.Context.NOTIFICATION_SERVICE) as android.app.NotificationManager)
                    .isNotificationPolicyAccessGranted
            }
            if (cfg.silentMinutes > 0 && !policyOk) {
                Text("بدون إذن «عدم الإزعاج» يتحول الهاتف إلى الاهتزاز بدل الصامت.", color = AppTheme.colors.accent, fontSize = 12.sp)
                GoldButton("السماح بالوضع الصامت") {
                    runCatching {
                        ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
            }
            var level by remember { mutableFloatStateOf(cfg.volume.toFloat()) }
            Text("مستوى صوت الأذان: ${level.roundToInt()}%", color = AppTheme.colors.text, fontWeight = FontWeight.Bold)
            Text("نسبة من صوت المنبّه في الهاتف.", color = AppTheme.colors.textMuted, fontSize = 11.sp)
            Slider(level, { level = it }, valueRange = 10f..100f,
                onValueChangeFinished = { update(cfg.copy(volume = level.roundToInt())) },
                colors = SliderDefaults.colors(thumbColor = AppTheme.colors.accent, activeTrackColor = AppTheme.colors.accent))
        }

        Title("إعدادات الأذان")
        Glass {
            Text("♫ نوع الأذان", color = AppTheme.colors.accent, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppChip("أذان كامل", Modifier.weight(1f), on = cfg.mode == AdhanMode.FULL) { update(cfg.copy(mode = AdhanMode.FULL)) }
                AppChip("تنبيه قصير", Modifier.weight(1f), on = cfg.mode == AdhanMode.SHORT) { update(cfg.copy(mode = AdhanMode.SHORT)) }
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
private fun OptionRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) =
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = AppTheme.colors.text, fontWeight = FontWeight.Bold)
            Text(subtitle, color = AppTheme.colors.textMuted, fontSize = 11.sp)
        }
        GoldSwitch(checked, onChange)
    }

@Composable
private fun Title(text: String) = Text("◆  $text  ◆", Modifier.fillMaxWidth(), color = AppTheme.colors.accent,
    fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)

@Composable
private fun GoldButton(text: String, onClick: () -> Unit) = AppButton(text, onClick = onClick)

@Composable
private fun GoldSwitch(checked: Boolean, onChange: (Boolean) -> Unit) = Switch(
    checked, onChange,
    colors = SwitchDefaults.colors(checkedThumbColor = AppTheme.colors.onAccent, checkedTrackColor = AppTheme.colors.accent)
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
