package com.misbaha.app

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.OutlinedButton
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
    DesignEditor(s.theme) { mode -> vm.updateSettings { it.copy(theme = mode) } }
    SettingsSection("الشاشة") {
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
    val ctx = LocalContext.current
    // الإصدار يُقرأ من التطبيق المثبّت، أي من versionName في build.gradle.kts
    val version = remember {
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName.orEmpty()
    }
    DataArt(R.drawable.data_header, 941f / 262f, "البيانات والتطبيق")
    DataTitle("إدارة البيانات")
    DataCard(Modifier.clickable(role = Role.Button, onClick = onWipe)) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(Icons.Default.Delete, null, tint = Gold, modifier = Modifier.size(36.dp))
            Column(Modifier.weight(1f)) {
                Text("مسح بيانات التطبيق", color = Color.White, fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium)
                Text("حذف العدادات والإحصائيات والأذكار المضافة مع الاحتفاظ بالإعدادات",
                    color = Color(0xFFD8D8D0), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    DataTitle("حول التطبيق")
    DataCard(Modifier) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            androidx.compose.foundation.Image(
                androidx.compose.ui.res.painterResource(R.drawable.data_logo), null,
                modifier = Modifier.size(width = 84.dp, height = 102.dp)
            )
            Text("الرضوان", color = Color.White, fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.headlineSmall)
            Text("رقم الإصدار: \u2066$version\u2069", color = Gold)
            Text("رفيقك اليومي للذكر والعبادة", color = Color(0xFFD8D8D0))
            Text("المطور: CHRAYAT", color = Color.White)
        }
    }
    UpdateSection(manual = true)
    DataArt(R.drawable.data_footer, 941f / 260f, null)
}

@Composable
private fun DataArt(res: Int, ratio: Float, description: String?) {
    androidx.compose.foundation.Image(
        androidx.compose.ui.res.painterResource(res), description,
        modifier = Modifier.fillMaxWidth().aspectRatio(ratio).clip(RoundedCornerShape(20.dp))
    )
}

@Composable
private fun DataTitle(text: String) {
    Text(text, color = Gold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun DataCard(modifier: Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        Modifier.fillMaxWidth().clip(shape).background(Color(0xFF0C1A10))
            .border(1.5.dp, Gold, shape).then(modifier)
    ) { content() }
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
    Button(onClick = { vm.setTab(AppTab.TIMES) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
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
            shape = RoundedCornerShape(20.dp),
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
            .background(AppTheme.colors.border.copy(alpha = 0.6f))
    )
}

@Composable
internal fun SettingBadge(icon: ImageVector?, glyph: String?) {
    if (icon == null && glyph == null) return
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Premium.Accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Premium.AccentStrong,
                modifier = Modifier.size(20.dp)
            )
        } else if (glyph != null) {
            Text(
                text = glyph,
                color = Premium.AccentStrong,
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
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SettingBadge(icon, glyph)
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = Premium.Text
            )
            if (description.isNotBlank()) Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = Premium.TextMuted
            )
        }
        AppSwitch(checked, onChange)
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
                    color = Premium.Text
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = Premium.TextMuted
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Premium.Accent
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
            .background(Premium.Accent.copy(alpha = 0.10f))
            .border(1.dp, Premium.Accent.copy(alpha = 0.45f), shape)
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
            color = if (selected) Premium.OnAccent else Premium.Text,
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
                color = Premium.Text
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = Premium.TextMuted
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
                    color = Premium.Text
                )
                Text(
                    text = "إضافة أو حذف أيام في التاريخ الهجري (مواقيت الصلاة) لمطابقة رؤية الهلال في بلدك",
                    style = MaterialTheme.typography.bodySmall,
                    color = Premium.TextMuted
                )
                Text(
                    text = if (adj == 0) {
                        "حسب وزارة الأوقاف المغربية (بدون تعديل)"
                    } else {
                        Fmt.signedDays(adj)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Premium.Accent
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
                    color = Premium.TextMuted
                )
                Text(
                    text = Fmt.hijriDate(MoroccoTime.today("Africa/Casablanca"), adj),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Premium.AccentStrong,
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
                Text("إعادة الضبط الافتراضي", color = Premium.AccentStrong)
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
            .background(Premium.Accent.copy(alpha = if (enabled) 0.18f else 0.06f))
            .border(1.dp, Premium.Accent.copy(alpha = if (enabled) 0.6f else 0.2f), CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = glyph,
            color = if (enabled) Premium.AccentStrong else Premium.TextMuted.copy(alpha = 0.4f),
            fontSize = 24.sp
        )
    }
}
