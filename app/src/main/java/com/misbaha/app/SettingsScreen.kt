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
import java.time.LocalDate

private val Danger: Color get() = AppTheme.colors.danger

/** Une option d'un choix (langue, thème, format…). */
internal class Opt(val label: String, val selected: Boolean, val onSelect: () -> Unit)

@Composable
fun SettingsScreen(state: AppState, vm: MisbahaViewModel) {
    val s = state.settings
    val lang = s.lang
    var confirmWipe by remember { mutableStateOf(false) }
    var page by rememberSaveable { mutableStateOf(SettingsPage.HOME) }

    BackHandler(enabled = page != SettingsPage.HOME) { page = SettingsPage.HOME }
    SettingsNavHost(page = page, onPage = { page = it }, state = state, vm = vm) { p ->
        when (p) {
            SettingsPage.LOCATION -> LocationPage(vm)
            SettingsPage.METHOD -> MethodPage()
            SettingsPage.ADJUST -> PrayerAdjustSection()
            SettingsPage.DATE -> DatePage(s, lang, vm)
            SettingsPage.LANGUAGE -> LanguagePage(s, lang, vm)
            SettingsPage.APPEARANCE -> AppearancePage(s, lang, vm)
            SettingsPage.ADHAN -> AdhanPage()
            SettingsPage.QIBLA -> com.misbaha.app.qibla.ui.QiblaScreen()
            SettingsPage.COUNTER -> CounterPage(s, lang, vm)
            SettingsPage.DATA -> DataPage(s, lang, vm) { confirmWipe = true }
            SettingsPage.HOME -> Unit
        }
    }


    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            title = { Text(tr("مسح كل البيانات؟", "Effacer toutes les données ?")) },
            text = {
                Text(
                    tr(
                        "ستُحذف كل العدّادات والإحصاءات والأذكار المضافة. لا يمكن التراجع. تبقى إعداداتك كما هي.",
                        "Tous les compteurs, statistiques et adhkar ajoutés seront supprimés. Action irréversible. Vos paramètres sont conservés."
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.wipeAll()
                    confirmWipe = false
                }) { Text(tr("مسح", "Effacer"), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmWipe = false }) { Text(tr("إلغاء", "Annuler")) }
            }
        )
    }
}

@Composable
private fun LanguagePage(s: Settings, lang: AppLang, vm: MisbahaViewModel) {
SettingsSection(tr("اللغة والأرقام", "Langue et chiffres")) {
ChoiceRow(
                glyph = null,
                icon = SettingsIcons.Globe,
                title = tr("اللغة", "Langue"),
                description = tr(
                    "لغة الواجهة وأسماء الأشهر واتجاه الكتابة",
                    "Langue de l'interface, des mois et sens d'écriture"
                ),
                value = if (lang == AppLang.AR) "العربية" else "Français",
                options = listOf(
                    Opt("العربية", lang == AppLang.AR) { vm.updateSettings { it.copy(lang = AppLang.AR) } },
                    Opt("Français", lang == AppLang.FR) { vm.updateSettings { it.copy(lang = AppLang.FR) } }
                )
            )
 RowDivider()
ChoiceRow(
                glyph = null,
                icon = SettingsIcons.Calendar,
                title = tr("أسماء الأشهر الميلادية", "Mois grégoriens"),
                description = tr(
                    "تُعرض في المواقيت بلغة التطبيق المختارة أعلاه",
                    "Affichés dans les horaires, dans la langue choisie ci-dessus"
                ),
                value = (1..3).joinToString(" · ") { Fmt.gregMonth(it, lang) } + " …",
                options = emptyList()
            )
 RowDivider()
ChoiceRow(
                glyph = if (s.arabicDigits) "١٢٣" else "123",
                icon = null,
                title = tr("طريقة كتابة الأرقام", "Écriture des chiffres"),
                description = tr(
                    "تُطبَّق على التواريخ والمواقيت والعدّاد",
                    "Appliquée aux dates, aux horaires et au compteur"
                ),
                value = if (s.arabicDigits) "٠١٢٣٤٥٦٧٨٩" else "0123456789",
                options = listOf(
                    Opt("٠١٢٣ " + tr("عربية", "arabes"), s.arabicDigits) {
                        vm.updateSettings { it.copy(arabicDigits = true) }
                    },
                    Opt("0123 " + tr("غربية", "occidentaux"), !s.arabicDigits) {
                        vm.updateSettings { it.copy(arabicDigits = false) }
                    }
                )
            )
}
}

@Composable
private fun AppearancePage(s: Settings, lang: AppLang, vm: MisbahaViewModel) {
SettingsSection(tr("المظهر", "Apparence")) {
ChoiceRow(
                glyph = null,
                icon = SettingsIcons.Contrast,
                title = tr("المظهر", "Thème"),
                description = tr("ألوان التطبيق: فاتح أو داكن", "Couleurs de l'application : clair ou sombre"),
                value = when (s.theme) {
                    ThemeMode.SYSTEM -> tr("حسب النظام", "Selon le système")
                    ThemeMode.LIGHT -> tr("فاتح", "Clair")
                    ThemeMode.DARK -> tr("داكن", "Sombre")
                },
                options = listOf(
                    Opt(tr("حسب النظام", "Système"), s.theme == ThemeMode.SYSTEM) {
                        vm.updateSettings { it.copy(theme = ThemeMode.SYSTEM) }
                    },
                    Opt(tr("فاتح", "Clair"), s.theme == ThemeMode.LIGHT) {
                        vm.updateSettings { it.copy(theme = ThemeMode.LIGHT) }
                    },
                    Opt(tr("داكن", "Sombre"), s.theme == ThemeMode.DARK) {
                        vm.updateSettings { it.copy(theme = ThemeMode.DARK) }
                    }
                )
            )
 RowDivider()
SwitchRow(
                icon = SettingsIcons.Phone,
                glyph = null,
                title = tr("إبقاء الشاشة مضاءة", "Écran toujours allumé"),
                description = tr("أثناء استخدام التطبيق", "Pendant l'utilisation de l'application"),
                checked = s.keepScreenOn
            ) { on -> vm.updateSettings { it.copy(keepScreenOn = on) } }
}
}

@Composable
private fun DatePage(s: Settings, lang: AppLang, vm: MisbahaViewModel) {
SettingsSection(tr("التاريخ والوقت", "Date et heure")) {
            HijriRow(adj = s.hijriAdjust, lang = lang, arabicDigits = s.arabicDigits) { v ->
                vm.updateSettings { it.copy(hijriAdjust = v.coerceIn(-2, 2)) }
            }
            RowDivider()
            ChoiceRow(
                glyph = null,
                icon = ClockIcon,
                title = tr("طريقة عرض الوقت", "Format de l'heure"),
                description = tr(
                    "تُطبَّق على مواقيت الصلاة",
                    "Appliqué aux horaires de prière"
                ),
                value = Fmt.digits(Fmt.time(17, 5, s.use24h, lang), s.arabicDigits),
                options = listOf(
                    Opt(tr("12 ساعة", "12 heures").let { Fmt.digits(it, s.arabicDigits) }, !s.use24h) {
                        vm.updateSettings { it.copy(use24h = false) }
                    },
                    Opt(tr("24 ساعة", "24 heures").let { Fmt.digits(it, s.arabicDigits) }, s.use24h) {
                        vm.updateSettings { it.copy(use24h = true) }
                    }
                )
            )
        }
}

@Composable
private fun CounterPage(s: Settings, lang: AppLang, vm: MisbahaViewModel) {
        SettingsSection(tr("العدّاد", "Compteur")) {
            SwitchRow(
                icon = SettingsIcons.Vibrate,
                glyph = null,
                title = tr("اهتزاز عند كل ضغطة", "Vibration à chaque pression"),
                description = tr("اهتزاز خفيف مع كل عدّة", "Courte vibration à chaque comptage"),
                checked = s.haptics
            ) { on -> vm.updateSettings { it.copy(haptics = on) } }
            RowDivider()
            SwitchRow(
                icon = Icons.Default.CheckCircle,
                glyph = null,
                title = tr("اهتزاز عند إتمام الجولة", "Vibration en fin de série"),
                description = tr("اهتزاز مميّز عند بلوغ الهدف المحدّد", "Vibration distincte quand l'objectif est atteint"),
                checked = s.completionVibration
            ) { on -> vm.updateSettings { it.copy(completionVibration = on) } }
            RowDivider()
            SwitchRow(
                icon = null,
                glyph = "♪",
                title = tr("صوت النقر", "Son de clic"),
                description = tr("نقرة قصيرة عند كل ضغطة", "Petit clic à chaque pression"),
                checked = s.clickSound
            ) { on -> vm.updateSettings { it.copy(clickSound = on) } }
            RowDivider()
            SwitchRow(
                icon = Icons.Default.PlayArrow,
                glyph = null,
                title = tr("الانتقال التلقائي", "Passage automatique"),
                description = tr(
                    "الانتقال إلى الذكر التالي عند إتمام العدد",
                    "Passer au dhikr suivant quand le nombre est atteint"
                ),
                checked = s.autoAdvance
            ) { on -> vm.updateSettings { it.copy(autoAdvance = on) } }
            RowDivider()
            SwitchRow(
                icon = Icons.Default.AddCircle,
                glyph = null,
                title = tr("العدّ بأزرار الصوت", "Comptage par touches de volume"),
                description = tr("يعمل داخل شاشة العدّاد فقط", "Fonctionne uniquement dans l'écran du compteur"),
                checked = s.volumeKeys
            ) { on -> vm.updateSettings { it.copy(volumeKeys = on) } }
        }
}

@Composable
private fun DataPage(s: Settings, lang: AppLang, vm: MisbahaViewModel, onWipe: () -> Unit) {
        SettingsSection(tr("البيانات والخصوصية", "Données et confidentialité")) {
            InfoRow(
                icon = Icons.Default.Lock,
                title = tr("الخصوصية", "Confidentialité"),
                body = tr(
                    "التطبيق يعمل كاملاً دون إنترنت ودون حساب. لا يطلب إذن الإنترنت أصلاً، " +
                        "ولا يجمع أي بيانات؛ كل أعدادك وتفضيلاتك محفوظة على هذا الجهاز فقط.",
                    "L'application fonctionne entièrement hors ligne et sans compte. Elle ne demande " +
                        "aucune permission Internet et ne collecte aucune donnée ; vos compteurs et " +
                        "préférences restent uniquement sur cet appareil."
                )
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
                        text = tr("مسح كل البيانات", "Effacer toutes les données"),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Danger
                    )
                    Text(
                        text = tr(
                            "العدّادات والإحصاءات والأذكار المضافة (تبقى الإعدادات)",
                            "Compteurs, statistiques et adhkar ajoutés (les paramètres sont conservés)"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = Premium.IvoryDim
                    )
                }
            }
        }

        // ───────── حول التطبيق ─────────
        SettingsSection(tr("حول التطبيق", "À propos")) {
            InfoRow(
                icon = Icons.Default.Info,
                title = tr("مسبحة", "Misbaha"),
                body = tr("تطوير CHRAYAT", "Développé par CHRAYAT")
            )
        }
}

// ───────── صفحات الإعدادات الداخلية (واجهة فقط؛ المنطق في الـ ViewModel والتخزين الحالي) ─────────

@Composable
private fun LocationPage(vm: MisbahaViewModel) {
    val city = rememberCurrentCity()
    val ar = LocalAppLang.current == AppLang.AR
    SettingsSection(tr("الموقع الحالي", "Position actuelle")) {
        InfoRow(Icons.Default.LocationOn, ptName(city, ar), Fmt.digits(Fmt.coords(city.lat, city.lng), LocalArabicDigits.current))
        RowDivider()
        InfoRow(
            Icons.Default.Info, tr("المنطقة الزمنية", "Fuseau horaire"), city.zoneId
        )
    }
    Button(onClick = { vm.setTab(3) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
        Text(tr("تغيير المدينة أو التحديد الآلي (GPS)", "Changer de ville ou détection (GPS)"))
    }
    Text(
        tr("يفتح صفحة المواقيت حيث تختار المدينة أو تضغط التحديد الآلي.", "Ouvre l'onglet Horaires pour choisir la ville ou lancer la détection."),
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

internal fun methodTitle(m: PrayerMethod, ar: Boolean): String = when (m) {
    PrayerMethod.MOROCCO -> if (ar) "وزارة الأوقاف المغربية" else "Ministère des Habous (Maroc)"
    PrayerMethod.MWL -> if (ar) "رابطة العالم الإسلامي" else "Ligue islamique mondiale"
    PrayerMethod.EGYPT -> if (ar) "الهيئة المصرية العامة للمساحة" else "Autorité égyptienne"
    PrayerMethod.UMM_AL_QURA -> if (ar) "أم القرى" else "Umm al-Qura"
    PrayerMethod.TUNISIA -> if (ar) "وزارة الشؤون الدينية التونسية" else "Ministère tunisien"
    PrayerMethod.UOIF -> if (ar) "اتحاد المنظمات الإسلامية بفرنسا" else "UOIF"
}

@Composable
private fun MethodPage() {
    val m = rememberCurrentCity().method
    val ar = LocalAppLang.current == AppLang.AR
    val dg = LocalArabicDigits.current
    val isha = if (m.ishaMinutes > 0) tr("العشاء: ${m.ishaMinutes} دقيقة بعد المغرب", "Icha : ${m.ishaMinutes} min après Maghrib")
    else tr("العشاء: ${m.ishaAngle}°", "Icha : ${m.ishaAngle}°")
    SettingsSection(tr("طريقة الحساب المعتمدة", "Méthode de calcul")) {
        InfoRow(Icons.Default.Build, methodTitle(m, ar), Fmt.digits(tr("الفجر: ${m.fajrAngle}°", "Fajr : ${m.fajrAngle}°") + "  |  " + isha, dg))
    }
    Text(
        tr("الطريقة مرتبطة بالمدينة المختارة، وتتغيّر تلقائياً عند تغيير المدينة. للتعديل الدقيق استخدم «تصحيح المواقيت».",
            "La méthode dépend de la ville choisie. Pour un réglage fin, utilisez « Ajustement des horaires »."),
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
                text = if (checked) tr("مفعّل", "Activé") else tr("معطّل", "Désactivé"),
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
private fun HijriRow(adj: Int, lang: AppLang, arabicDigits: Boolean, onChange: (Int) -> Unit) {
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
                    text = tr("تصحيح التاريخ الهجري", "Correction de la date hégirienne"),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Premium.Ivory
                )
                Text(
                    text = tr(
                        "إضافة أو حذف أيام في التاريخ الهجري (مواقيت الصلاة) لمطابقة رؤية الهلال في بلدك",
                        "Ajouter ou retirer des jours à la date hégirienne (horaires de prière) selon l'observation du croissant dans votre pays"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = Premium.IvoryDim
                )
                Text(
                    text = if (adj == 0) {
                        tr("حسب أم القرى (بدون تعديل)", "Umm al-Qura (sans correction)")
                    } else {
                        Fmt.signedDays(adj, lang, arabicDigits)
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
                    text = tr("اليوم", "Aujourd'hui"),
                    style = MaterialTheme.typography.labelSmall,
                    color = Premium.IvoryDim
                )
                Text(
                    text = Fmt.hijriDate(LocalDate.now(), adj, lang, arabicDigits),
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
                Text(tr("إعادة الضبط الافتراضي", "Rétablir la valeur par défaut"), color = Premium.GoldLight)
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
