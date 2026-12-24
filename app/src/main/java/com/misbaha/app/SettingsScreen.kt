package com.misbaha.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Danger: Color get() = AppTheme.colors.danger

/** Une option d'un choix (langue, thème, format…). */
internal class Opt(val label: String, val selected: Boolean, val onSelect: () -> Unit)

@Composable
fun SettingsScreen(state: AppState, vm: MisbahaViewModel) {
    val s = state.settings
    var confirmWipe by remember { mutableStateOf(false) }
    var page by rememberSaveable { mutableStateOf(SettingsPage.HOME) }

    BackHandler(enabled = page != SettingsPage.HOME) { page = SettingsPage.HOME }
    SettingsNavHost(page = page, onPage = { page = it }, state = state, vm = vm) { p ->
        when (p) {
            SettingsPage.LOCATION -> LocationPage(vm)
            SettingsPage.METHOD -> MethodPage()
            SettingsPage.ADJUST -> PrayerAdjustSection()
            SettingsPage.DATE -> DatePage(s, vm)
            SettingsPage.APPEARANCE -> AppearancePage(s, vm)
            SettingsPage.ADHAN -> AdhanPage()
            SettingsPage.COUNTER -> CounterPage(s, vm)
            SettingsPage.DATA -> DataPage(s, vm) { confirmWipe = true }
            SettingsPage.HOME -> Unit
        }
    }


    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            title = { Text("مسح كل البيانات؟") },
            text = {
                Text(
                    "ستُحذف كل العدّادات والإحصاءات والأذكار المضافة. لا يمكن التراجع. تبقى إعداداتك كما هي."
                )
            },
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
private fun AppearancePage(s: Settings, vm: MisbahaViewModel) {
SettingsSection("المظهر") {
ChoiceRow(
                glyph = null,
                icon = SettingsIcons.Contrast,
                title = "المظهر",
                description = "ألوان التطبيق: فاتح أو داكن",
                value = when (s.theme) {
                    ThemeMode.SYSTEM -> "حسب النظام"
                    ThemeMode.LIGHT -> "فاتح"
                    ThemeMode.DARK -> "داكن"
                },
                options = listOf(
                    Opt("حسب النظام", s.theme == ThemeMode.SYSTEM) {
                        vm.updateSettings { it.copy(theme = ThemeMode.SYSTEM) }
                    },
                    Opt("فاتح", s.theme == ThemeMode.LIGHT) {
                        vm.updateSettings { it.copy(theme = ThemeMode.LIGHT) }
                    },
                    Opt("داكن", s.theme == ThemeMode.DARK) {
                        vm.updateSettings { it.copy(theme = ThemeMode.DARK) }
                    }
                )
            )
 RowDivider()
SwitchRow(
                icon = SettingsIcons.Phone,
                glyph = null,
                title = "إبقاء الشاشة مضاءة",
                description = "أثناء استخدام التطبيق",
                checked = s.keepScreenOn
            ) { on -> vm.updateSettings { it.copy(keepScreenOn = on) } }
}
}

@Composable
private fun DatePage(s: Settings, vm: MisbahaViewModel) {
SettingsSection("التاريخ والوقت") {
            HijriRow(adj = s.hijriAdjust) { v ->
                vm.updateSettings { it.copy(hijriAdjust = v.coerceIn(-2, 2)) }
            }
            RowDivider()
            ChoiceRow(
                glyph = null,
                icon = ClockIcon,
                title = "طريقة عرض الوقت",
                description = "تُطبَّق على مواقيت الصلاة",
                value = Fmt.time(17, 5, s.use24h),
                options = listOf(
                    Opt("12 ساعة", !s.use24h) {
                        vm.updateSettings { it.copy(use24h = false) }
                    },
                    Opt("24 ساعة", s.use24h) {
                        vm.updateSettings { it.copy(use24h = true) }
                    }
                )
            )
        }
}

@Composable
private fun CounterPage(s: Settings, vm: MisbahaViewModel) {
        SettingsSection("العدّاد") {
            SwitchRow(
                icon = SettingsIcons.Vibrate,
                glyph = null,
                title = "اهتزاز عند كل ضغطة",
                description = "اهتزاز خفيف مع كل عدّة",
                checked = s.haptics
            ) { on -> vm.updateSettings { it.copy(haptics = on) } }
            RowDivider()
            SwitchRow(
                icon = Icons.Default.CheckCircle,
                glyph = null,
                title = "اهتزاز عند إتمام الجولة",
                description = "اهتزاز مميّز عند بلوغ الهدف المحدّد",
                checked = s.completionVibration
            ) { on -> vm.updateSettings { it.copy(completionVibration = on) } }
            RowDivider()
            SwitchRow(
                icon = null,
                glyph = "♪",
                title = "صوت النقر",
                description = "نقرة قصيرة عند كل ضغطة",
                checked = s.clickSound
            ) { on -> vm.updateSettings { it.copy(clickSound = on) } }
            RowDivider()
            SwitchRow(
                icon = Icons.Default.PlayArrow,
                glyph = null,
                title = "الانتقال التلقائي",
                description = "الانتقال إلى الذكر التالي عند إتمام العدد",
                checked = s.autoAdvance
            ) { on -> vm.updateSettings { it.copy(autoAdvance = on) } }
            RowDivider()
            SwitchRow(
                icon = Icons.Default.AddCircle,
                glyph = null,
                title = "العدّ بأزرار الصوت",
                description = "يعمل داخل شاشة العدّاد فقط",
                checked = s.volumeKeys
            ) { on -> vm.updateSettings { it.copy(volumeKeys = on) } }
        }
}

@Composable
private fun DataPage(s: Settings, vm: MisbahaViewModel, onWipe: () -> Unit) {
        SettingsSection("البيانات والخصوصية") {
            InfoRow(
                icon = Icons.Default.Lock,
                title = "الخصوصية",
                body = "التطبيق يعمل كاملاً دون إنترنت ودون حساب. لا يطلب إذن الإنترنت أصلاً، " +
                        "ولا يجمع أي بيانات؛ كل أعدادك وتفضيلاتك محفوظة على هذا الجهاز فقط."
            )
            RowDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { onWipe() }
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SettingBadge(icon = Icons.Default.Delete, glyph = null)
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "مسح كل البيانات",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Danger
                    )
                    Text(
                        text = "العدّادات والإحصاءات والأذكار المضافة (تبقى الإعدادات)",
                        style = MaterialTheme.typography.bodySmall,
                        color = Premium.IvoryDim
                    )
                }
            }
        }

        // ───────── حول التطبيق ─────────
        SettingsSection("حول التطبيق") {
            InfoRow(
                icon = Icons.Default.Info,
                title = "مسبحة",
                body = "تطوير CHRAYAT"
            )
        }
}

// ───────── صفحات الإعدادات الداخلية (واجهة فقط؛ المنطق في الـ ViewModel والتخزين الحالي) ─────────

@Composable
private fun LocationPage(vm: MisbahaViewModel) {
    val city = rememberCurrentCity()
    SettingsSection("الموقع الحالي") {
        InfoRow(Icons.Default.LocationOn, ptName(city), Fmt.coords(city.lat, city.lng))
        RowDivider()
        InfoRow(
            Icons.Default.Info, "المنطقة الزمنية", city.zoneId
        )
    }
    Button(onClick = { vm.setTab(3) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
        Text("تغيير المدينة أو التحديد الآلي (GPS)")
    }
    Text(
        "يفتح صفحة المواقيت حيث تختار المدينة أو تضغط التحديد الآلي.",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

internal fun methodTitle(m: PrayerMethod): String = when (m) {
    PrayerMethod.MOROCCO -> "وزارة الأوقاف المغربية"
    PrayerMethod.MWL -> "رابطة العالم الإسلامي"
    PrayerMethod.EGYPT -> "الهيئة المصرية العامة للمساحة"
    PrayerMethod.UMM_AL_QURA -> "أم القرى"
    PrayerMethod.TUNISIA -> "وزارة الشؤون الدينية التونسية"
    PrayerMethod.UOIF -> "اتحاد المنظمات الإسلامية بفرنسا"
}

@Composable
private fun MethodPage() {
    val m = rememberCurrentCity().method
    val isha = if (m.ishaMinutes > 0) "العشاء: ${m.ishaMinutes} دقيقة بعد المغرب"
    else "العشاء: ${m.ishaAngle}°"
    SettingsSection("طريقة الحساب المعتمدة") {
        InfoRow(Icons.Default.Build, methodTitle(m), "الفجر: ${m.fajrAngle}°" + "  |  " + isha)
    }
    Text(
        "الطريقة مرتبطة بالمدينة المختارة، وتتغيّر تلقائياً عند تغيير المدينة. للتعديل الدقيق استخدم «تصحيح المواقيت».",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
internal fun rememberCurrentCity(): PrayerCity {
    val prefs = PrayerPrefs(LocalContext.current)
    val id = prefs.cityId
    return remember(id) {
        (if (id == "custom") prefs.customCity() else PrayerCities.byId(id))
            ?: PrayerCities.guessFromTimeZone(java.util.TimeZone.getDefault().id)
    }
}

// ─────────────────────────── composants ───────────────────────────

@Composable
internal fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
        )
        PremiumCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            pattern = false,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
        ) {
            content()
        }
    }
}

@Composable
internal fun RowDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Premium.Gold.copy(alpha = 0.18f))
    )
}

@Composable
private fun SettingBadge(icon: ImageVector?, glyph: String?) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Premium.Gold.copy(alpha = 0.16f))
            .border(1.dp, Premium.Gold.copy(alpha = 0.7f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Premium.GoldLight,
                modifier = Modifier.size(20.dp)
            )
        } else if (glyph != null) {
            Text(
                text = glyph,
                color = Premium.GoldLight,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun SwitchRow(
    icon: ImageVector?,
    glyph: String?,
    title: String,
    description: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) { onChange(!checked) }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SettingBadge(icon, glyph)
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = Premium.Ivory
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = Premium.IvoryDim
            )
            Text(
                text = if (checked) "مفعّل" else "معطّل",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (checked) Premium.Gold else Premium.IvoryDim
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Premium.Emerald950,
                checkedTrackColor = Premium.Gold,
                checkedBorderColor = Premium.Gold,
                uncheckedThumbColor = Premium.IvoryDim,
                uncheckedTrackColor = Premium.Emerald800,
                uncheckedBorderColor = Premium.Gold.copy(alpha = 0.5f)
            )
        )
    }
}

@Composable
internal fun ChoiceRow(
    icon: ImageVector?,
    glyph: String?,
    title: String,
    description: String,
    value: String,
    options: List<Opt>
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SettingBadge(icon, glyph)
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Premium.Ivory
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = Premium.IvoryDim
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Premium.Gold
                )
            }
        }
        if (options.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (o in options) {
                    OptionChip(
                        label = o.label,
                        selected = o.selected,
                        onClick = o.onSelect,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun OptionChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(14.dp)
    val base = modifier.clip(shape)
    val styled = if (selected) {
        base.background(Premium.goldBrush)
    } else {
        base
            .background(Premium.Gold.copy(alpha = 0.10f))
            .border(1.dp, Premium.Gold.copy(alpha = 0.45f), shape)
    }
    Box(
        modifier = styled
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Premium.Emerald950 else Premium.Ivory,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun InfoRow(icon: ImageVector, title: String, body: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SettingBadge(icon, null)
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = Premium.Ivory
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = Premium.IvoryDim
            )
        }
    }
}

/** Correction de la date hégirienne : − / + avec aperçu de la date d'aujourd'hui. */
@Composable
private fun HijriRow(adj: Int, onChange: (Int) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SettingBadge(icon = SettingsIcons.Calendar, glyph = null)
            Column(Modifier.weight(1f)) {
                Text(
                    text = "تصحيح التاريخ الهجري",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Premium.Ivory
                )
                Text(
                    text = "إضافة أو حذف أيام في التاريخ الهجري (مواقيت الصلاة) لمطابقة رؤية الهلال في بلدك",
                    style = MaterialTheme.typography.bodySmall,
                    color = Premium.IvoryDim
                )
                Text(
                    text = if (adj == 0) {
                        "حسب وزارة الأوقاف المغربية (بدون تعديل)"
                    } else {
                        Fmt.signedDays(adj)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Premium.Gold
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StepButton(glyph = "\u2212", enabled = adj > -2) { onChange(adj - 1) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "اليوم",
                    style = MaterialTheme.typography.labelSmall,
                    color = Premium.IvoryDim
                )
                Text(
                    text = Fmt.hijriDate(MoroccoTime.today("Africa/Casablanca"), adj),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Premium.GoldLight,
                    textAlign = TextAlign.Center
                )
            }
            StepButton(glyph = "+", enabled = adj < 2) { onChange(adj + 1) }
        }
        if (adj != 0) {
            TextButton(
                onClick = { onChange(0) },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("إعادة الضبط الافتراضي", color = Premium.GoldLight)
            }
        }
    }
}

@Composable
private fun StepButton(glyph: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Premium.Gold.copy(alpha = if (enabled) 0.18f else 0.06f))
            .border(1.dp, Premium.Gold.copy(alpha = if (enabled) 0.6f else 0.2f), CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = glyph,
            color = if (enabled) Premium.GoldLight else Premium.IvoryDim.copy(alpha = 0.4f),
            fontSize = 24.sp
        )
    }
}
