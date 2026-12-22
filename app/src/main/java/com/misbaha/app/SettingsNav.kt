package com.misbaha.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** صفحات الإعدادات: الرئيسية ثم صفحة مستقلة لكل قسم. */
enum class SettingsPage { HOME, LOCATION, METHOD, ADJUST, DATE, LANGUAGE, APPEARANCE, COUNTER, ADHAN, QIBLA, DATA }

@Composable
private fun pageTitle(p: SettingsPage): String = when (p) {
    SettingsPage.HOME -> tr("الإعدادات", "Paramètres")
    SettingsPage.LOCATION -> tr("الموقع والمدينة", "Lieu et ville")
    SettingsPage.METHOD -> tr("طريقة الحساب", "Méthode de calcul")
    SettingsPage.ADJUST -> tr("تصحيح المواقيت", "Ajustement des horaires")
    SettingsPage.DATE -> tr("التاريخ والوقت", "Date et heure")
    SettingsPage.LANGUAGE -> tr("اللغة والأرقام", "Langue et chiffres")
    SettingsPage.APPEARANCE -> tr("المظهر", "Apparence")
    SettingsPage.COUNTER -> tr("العدّاد", "Compteur")
    SettingsPage.ADHAN -> tr("الأذان", "Adhan")
    SettingsPage.QIBLA -> tr("القبلة", "Qibla")
    SettingsPage.DATA -> tr("البيانات والتطبيق", "Données et application")
}

/** الانتقال بين الصفحات: انزلاق أفقي يحترم اتجاه RTL/LTR تلقائياً. */
@Composable
fun SettingsNavHost(
    page: SettingsPage,
    onPage: (SettingsPage) -> Unit,
    state: AppState,
    vm: MisbahaViewModel,
    content: @Composable ColumnScope.(SettingsPage) -> Unit
) {
    AnimatedContent(
        targetState = page,
        transitionSpec = {
            val dir = if (targetState != SettingsPage.HOME) SlideDirection.Start else SlideDirection.End
            (slideIntoContainer(dir, tween(280)) + fadeIn(tween(280))) togetherWith
                (slideOutOfContainer(dir, tween(280)) + fadeOut(tween(200)))
        },
        label = "settingsPage"
    ) { p ->
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            if (p == SettingsPage.HOME) {
                SettingsHome(state, onPage)
            } else {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onPage(SettingsPage.HOME) }, Modifier.size(48.dp)) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = tr("رجوع", "Retour"),
                            tint = AppTheme.colors.accentStrong,
                            modifier = Modifier.graphicsLayer(scaleX = rtlSign())
                        )
                    }
                    Text(pageTitle(p), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) { content(p) }
            }
        }
    }
}

@Composable
private fun SettingsHome(state: AppState, onPage: (SettingsPage) -> Unit) {
    val s = state.settings
    val ctx = LocalContext.current
    val ar = s.lang == AppLang.AR
    val city = rememberCurrentCity()
    // تُقرأ القيم عند كل عودة إلى الرئيسية فتعرض آخر ما حُفظ
    val adjustOn = remember { PrayerAdjustStore(ctx).load().enabled }
    val hijri = if (s.hijriAdjust == 0) tr("أم القرى", "Umm al-Qura")
    else Fmt.digits((if (s.hijriAdjust > 0) "+" else "") + s.hijriAdjust + tr(" يوم", " j"), s.arabicDigits)
    val theme = when (s.theme) {
        ThemeMode.SYSTEM -> tr("حسب النظام", "Système")
        ThemeMode.LIGHT -> tr("فاتح", "Clair")
        ThemeMode.DARK -> tr("داكن", "Sombre")
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(tr("الإعدادات", "Paramètres"), style = MaterialTheme.typography.headlineMedium)
        NavGroup {
            NavRow(Icons.Default.LocationOn, null, tr("الموقع والمدينة", "Lieu et ville"), ptName(city, ar)) { onPage(SettingsPage.LOCATION) }
            NavRow(Icons.Default.Build, null, tr("طريقة الحساب", "Méthode de calcul"), methodTitle(city.method, ar)) { onPage(SettingsPage.METHOD) }
            NavRow(Icons.Default.Edit, null, tr("تصحيح المواقيت", "Ajustement des horaires"),
                if (adjustOn) tr("مفعّل", "Activé") else tr("معطّل", "Désactivé"), last = true) { onPage(SettingsPage.ADJUST) }
        }
        NavGroup {
            NavRow(Icons.Default.DateRange, null, tr("التاريخ والوقت", "Date et heure"), hijri) { onPage(SettingsPage.DATE) }
            NavRow(null, "A", tr("اللغة والأرقام", "Langue et chiffres"), if (ar) "العربية" else "Français") { onPage(SettingsPage.LANGUAGE) }
            NavRow(null, "◐", tr("المظهر", "Apparence"), theme, last = true) { onPage(SettingsPage.APPEARANCE) }
        }
        NavGroup {
            NavRow(Icons.Default.Notifications, null, tr("الأذان", "Adhan"),
                if (remember { AdhanStore(ctx).load().enabled }) tr("مفعّل", "Activé") else tr("معطّل", "Désactivé"), last = true) { onPage(SettingsPage.ADHAN) }
        }
        NavGroup {
            NavRow(Icons.Default.Place, null, tr("القبلة", "Qibla"),
                tr("بوصلة واهتزاز ذكي عند الاتجاه الصحيح", "Boussole et vibration intelligente"), last = true) { onPage(SettingsPage.QIBLA) }
        }
        NavGroup {
            NavRow(Icons.Default.AddCircle, null, tr("العدّاد", "Compteur"),
                tr("الاهتزاز والصوت والانتقال", "Vibration, son, passage"), last = true) { onPage(SettingsPage.COUNTER) }
        }
        NavGroup {
            NavRow(Icons.Default.Lock, null, tr("البيانات والتطبيق", "Données et application"),
                tr("الخصوصية والمسح وحول", "Confidentialité, effacement, à propos"), last = true) { onPage(SettingsPage.DATA) }
        }
    }
}

@Composable
private fun NavGroup(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = AppTheme.colors.card,
        border = BorderStroke(1.dp, AppTheme.colors.border),
        modifier = Modifier.fillMaxWidth()
    ) { Column(content = content) }
}

@Composable
private fun NavRow(icon: ImageVector?, glyph: String?, title: String, value: String, last: Boolean = false, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(AppTheme.colors.accent),
                contentAlignment = Alignment.Center
            ) {
                if (icon != null) Icon(icon, null, tint = AppTheme.colors.onAccent, modifier = Modifier.size(20.dp))
                else Text(glyph ?: "", color = AppTheme.colors.onAccent, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = AppTheme.colors.text)
                Text(value, fontSize = 13.sp, color = AppTheme.colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Default.KeyboardArrowRight, null, tint = AppTheme.colors.textMuted, modifier = Modifier.graphicsLayer(scaleX = rtlSign()))
        }
        if (!last) Box(Modifier.padding(start = 60.dp).fillMaxWidth().height(1.dp).background(AppTheme.colors.border))
    }
}

/** يقلب الأسهم في الواجهة العربية (RTL) لتشير إلى اتجاه التقدّم/الرجوع الصحيح. */
@Composable
private fun rtlSign(): Float = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
