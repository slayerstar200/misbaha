package com.misbaha.app

import android.Manifest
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
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
    fun update(n: AdhanConfig) { cfg = n; store.save(n); AdhanScheduler.reschedule(ctx) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }

    SettingsSection("الأذان التلقائي") {
        SwitchRow(
            null, "♪", "تشغيل الأذان عند دخول الوقت",
            "بالأوقات النهائية بعد التصحيح، حتى والتطبيق مغلق",
            cfg.enabled
        ) { on ->
            update(cfg.copy(enabled = on))
            if (on && needsNotifRequest(ctx) && Build.VERSION.SDK_INT >= 33) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    if (!notifOk) {
        Text(
            "الإشعارات غير مفعّلة: لن يظهر إشعار الأذان ولا زر الإيقاف.",
            style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.danger
        )
        if (Build.VERSION.SDK_INT >= 33 && needsNotifRequest(ctx)) Button(
            onClick = { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text("السماح بالإشعارات") }
        OutlinedButton(
            onClick = { openNotificationSettings(ctx) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text("فتح إعدادات الإشعارات") }
    }

    SettingsSection("الصلوات") {
        for (i in 0..4) {
            SwitchRow(
                null, null, AdhanNames.ar[i], "",
                cfg.prayers[i]
            ) { on -> update(cfg.copy(prayers = cfg.prayers.toMutableList().also { it[i] = on })) }
            if (i < 4) RowDivider()
        }
    }

    SettingsSection("نوع الصوت") {
        ChoiceRow(
            null, "♫", "الصوت",
            "الأذان كامل (ملف مضمّن) أو تنبيه قصير",
            if (cfg.mode == AdhanMode.FULL) "أذان كامل" else "تنبيه قصير",
            listOf(
                Opt("أذان كامل", cfg.mode == AdhanMode.FULL) { update(cfg.copy(mode = AdhanMode.FULL)) },
                Opt("تنبيه قصير", cfg.mode == AdhanMode.SHORT) { update(cfg.copy(mode = AdhanMode.SHORT)) }
            )
        )
        RowDivider()
        ChoiceRow(
            null, "♪", "المؤذن", "صوت الأذان الكامل",
            cfg.voice.title,
            AdhanVoice.values().map { v -> Opt(v.title, cfg.voice == v) { update(cfg.copy(voice = v)) } }
        )
    }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            onClick = { AdhanService.start(ctx, -1, cfg.mode) },
            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
        ) { Text("تجربة الصوت") }
        OutlinedButton(
            onClick = { AdhanService.stop(ctx) },
            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
        ) { Text("إيقاف") }
    }

    Text(
        "للتأكد من عمل الأذان والشاشة مقفلة، اسمح للتطبيق بالعمل دون قيود البطارية. يظهر رمز منبّه صغير في شريط الحالة وهذا طبيعي.",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    OutlinedButton(
        onClick = { ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(bottom = 8.dp)
    ) { Text("إعدادات تحسين البطارية") }
}
