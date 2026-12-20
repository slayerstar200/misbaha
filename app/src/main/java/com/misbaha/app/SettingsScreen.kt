package com.misbaha.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(state: AppState, vm: MisbahaViewModel) {
    val s = state.settings
    var confirmWipe by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text(
            text = "الإعدادات",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(8.dp))

        SwitchRow("اهتزاز عند كل ضغطة", null, s.haptics) { on ->
            vm.updateSettings { it.copy(haptics = on) }
        }
        SwitchRow("صوت النقر", "نقرة قصيرة عند كل ضغطة", s.clickSound) { on ->
            vm.updateSettings { it.copy(clickSound = on) }
        }
        SwitchRow("الانتقال التلقائي", "الانتقال إلى الذكر التالي عند إتمام العدد", s.autoAdvance) { on ->
            vm.updateSettings { it.copy(autoAdvance = on) }
        }
        SwitchRow("اهتزاز عند إتمام الجولة", "عند بلوغ الهدف المحدّد", s.completionVibration) { on ->
            vm.updateSettings { it.copy(completionVibration = on) }
        }
        SwitchRow("العدّ بأزرار الصوت", "يعمل داخل شاشة العدّاد فقط", s.volumeKeys) { on ->
            vm.updateSettings { it.copy(volumeKeys = on) }
        }
        SwitchRow("إبقاء الشاشة مضاءة", "أثناء استخدام التطبيق", s.keepScreenOn) { on ->
            vm.updateSettings { it.copy(keepScreenOn = on) }
        }
        SwitchRow("الأرقام العربية (٠١٢)", "بدلاً من 0123", s.arabicDigits) { on ->
            vm.updateSettings { it.copy(arabicDigits = on) }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = "تصحيح التاريخ الهجري",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        ThemeRow("يوم أقل (-1)", s.hijriAdjust == -1) {
            vm.updateSettings { it.copy(hijriAdjust = -1) }
        }
        ThemeRow("حسب أم القرى (الافتراضي)", s.hijriAdjust == 0) {
            vm.updateSettings { it.copy(hijriAdjust = 0) }
        }
        ThemeRow("يوم أكثر (+1)", s.hijriAdjust == 1) {
            vm.updateSettings { it.copy(hijriAdjust = 1) }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = "المظهر",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        ThemeRow("حسب النظام", s.theme == ThemeMode.SYSTEM) {
            vm.updateSettings { it.copy(theme = ThemeMode.SYSTEM) }
        }
        ThemeRow("فاتح", s.theme == ThemeMode.LIGHT) {
            vm.updateSettings { it.copy(theme = ThemeMode.LIGHT) }
        }
        ThemeRow("داكن", s.theme == ThemeMode.DARK) {
            vm.updateSettings { it.copy(theme = ThemeMode.DARK) }
        }

        Spacer(Modifier.height(20.dp))
        PremiumCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                Text(
                    text = "الخصوصية",
                    style = MaterialTheme.typography.titleMedium,
                    color = Premium.Ivory
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "التطبيق يعمل كاملاً دون إنترنت ودون حساب. لا يطلب إذن الإنترنت أصلاً، " +
                        "ولا يجمع أي بيانات؛ كل أعدادك محفوظة على هذا الجهاز فقط.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Premium.IvoryDim
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        PremiumCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                Text(
                    text = "عن التطبيق",
                    style = MaterialTheme.typography.titleMedium,
                    color = Premium.Ivory
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "تطوير CHRAYAT",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Premium.GoldLight
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        OutlinedButton(
            onClick = { confirmWipe = true },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
        ) { Text("مسح كل البيانات") }
    }

    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            title = { Text("مسح كل البيانات؟") },
            text = { Text("ستُحذف كل العدّادات والإحصاءات والأذكار المضافة. لا يمكن التراجع.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.wipeAll()
                    confirmWipe = false
                }) { Text("مسح", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmWipe = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun ThemeRow(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onSelect)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
