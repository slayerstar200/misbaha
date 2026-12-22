package com.misbaha.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.core.content.ContextCompat

private fun hasNotifPermission(ctx: android.content.Context) =
    Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

/** صفحة الأذان: واجهة فقط؛ الحفظ في AdhanStore والجدولة في AdhanScheduler. */
@Composable
internal fun AdhanPage() {
    val ctx = LocalContext.current
    val ar = LocalAppLang.current == AppLang.AR
    val store = remember { AdhanStore(ctx) }
    var cfg by remember { mutableStateOf(store.load()) }
    var tick by remember { mutableIntStateOf(0) }
    val notifOk = remember(tick) { hasNotifPermission(ctx) }
    fun update(n: AdhanConfig) { cfg = n; store.save(n); store.arabic = ar; AdhanScheduler.reschedule(ctx) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }

    SettingsSection(tr("الأذان التلقائي", "Adhan automatique")) {
        SwitchRow(
            null, "♪", tr("تشغيل الأذان عند دخول الوقت", "Jouer l'adhan à l'heure"),
            tr("بالأوقات النهائية بعد التصحيح، حتى والتطبيق مغلق", "Selon les horaires ajustés, même app fermée"),
            cfg.enabled
        ) { on ->
            update(cfg.copy(enabled = on))
            if (on && !hasNotifPermission(ctx) && Build.VERSION.SDK_INT >= 33) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    if (cfg.enabled && !notifOk) {
        Text(
            tr("إذن الإشعارات غير مفعّل: سيُشغَّل الصوت لكن لن يظهر إشعار ولا زر إيقاف.", "Notifications refusées : le son sera joué sans notification ni bouton d'arrêt."),
            style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.danger
        )
        Button(
            onClick = { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text(tr("السماح بالإشعارات", "Autoriser les notifications")) }
    }

    SettingsSection(tr("الصلوات", "Prières")) {
        for (i in 0..4) {
            SwitchRow(
                null, "${i + 1}", (if (ar) AdhanNames.ar else AdhanNames.fr)[i], "",
                cfg.prayers[i]
            ) { on -> update(cfg.copy(prayers = cfg.prayers.toMutableList().also { it[i] = on })) }
            if (i < 4) RowDivider()
        }
    }

    SettingsSection(tr("نوع الصوت", "Type de son")) {
        ChoiceRow(
            null, "♫", tr("الصوت", "Son"),
            tr("الأذان كامل (ملف مضمّن) أو تنبيه قصير", "Adhan complet (fichier intégré) ou bip court"),
            if (cfg.mode == AdhanMode.FULL) tr("أذان كامل", "Adhan complet") else tr("تنبيه قصير", "Alerte courte"),
            listOf(
                Opt(tr("أذان كامل", "Adhan complet"), cfg.mode == AdhanMode.FULL) { update(cfg.copy(mode = AdhanMode.FULL)) },
                Opt(tr("تنبيه قصير", "Alerte courte"), cfg.mode == AdhanMode.SHORT) { update(cfg.copy(mode = AdhanMode.SHORT)) }
            )
        )
    }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            onClick = { AdhanService.start(ctx, -1, cfg.mode, ar) },
            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
        ) { Text(tr("تجربة الصوت", "Tester le son")) }
        OutlinedButton(
            onClick = { AdhanService.stop(ctx) },
            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
        ) { Text(tr("إيقاف", "Arrêter")) }
    }

    Text(
        tr("للتأكد من عمل الأذان والشاشة مقفلة، اسمح للتطبيق بالعمل دون قيود البطارية. يظهر رمز منبّه صغير في شريط الحالة وهذا طبيعي.",
            "Pour une fiabilité maximale écran verrouillé, retirez les restrictions de batterie. Une petite icône d'alarme dans la barre d'état est normale."),
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    OutlinedButton(
        onClick = { ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(bottom = 8.dp)
    ) { Text(tr("إعدادات تحسين البطارية", "Optimisation de la batterie")) }
}
