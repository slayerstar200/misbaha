package com.misbaha.app

import androidx.compose.ui.graphics.Brush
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
enum class SettingsPage { HOME, LOCATION, METHOD, ADJUST, DATE, APPEARANCE, COUNTER, ADHAN, DATA }

@Composable
private fun pageTitle(p: SettingsPage): String = when (p) {
    SettingsPage.HOME -> "الإعدادات"
    SettingsPage.LOCATION -> "الموقع والمدينة"
    SettingsPage.METHOD -> "طريقة الحساب"
    SettingsPage.ADJUST -> "تصحيح المواقيت"
    SettingsPage.DATE -> "التاريخ والوقت"
    SettingsPage.APPEARANCE -> "المظهر"
    SettingsPage.COUNTER -> "العدّاد"
    SettingsPage.ADHAN -> "الأذان"
    SettingsPage.DATA -> "البيانات والتطبيق"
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
        Column(Modifier.fillMaxSize().background(AppTheme.colors.backgroundBrush)) {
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
                            contentDescription = "رجوع",
                            tint = AppTheme.colors.accentStrong,
                            modifier = Modifier.graphicsLayer(scaleX = rtlSign())
                        )
                    }
                    Text(pageTitle(p), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = LocalBottomInset.current).padding(horizontal = 20.dp, vertical = 8.dp),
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
    val city = rememberCurrentCity()
    // تُقرأ القيم عند كل عودة إلى الرئيسية فتعرض آخر ما حُفظ
    val adjustOn = remember { PrayerAdjustStore(ctx).load().enabled }
    val hijri = if (s.hijriAdjust == 0) "وزارة الأوقاف"
    else (if (s.hijriAdjust > 0) "+" else "") + s.hijriAdjust + " يوم"
    val theme = when (s.theme) {
        ThemeMode.SYSTEM -> "حسب النظام"
        ThemeMode.LIGHT -> "فاتح"
        ThemeMode.DARK -> "داكن"
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = LocalBottomInset.current).padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text("الإعدادات", style = MaterialTheme.typography.headlineMedium)
        NavGroup {
            NavRow(Icons.Default.LocationOn, null, "الموقع والمدينة", ptName(city)) { onPage(SettingsPage.LOCATION) }
            NavRow(Icons.Default.Build, null, "طريقة الحساب", methodTitle(city.method)) { onPage(SettingsPage.METHOD) }
            NavRow(Icons.Default.Edit, null, "تصحيح المواقيت",
                if (adjustOn) "مفعّل" else "معطّل", last = true) { onPage(SettingsPage.ADJUST) }
        }
        NavGroup {
            NavRow(Icons.Default.DateRange, null, "التاريخ والوقت", hijri) { onPage(SettingsPage.DATE) }
            NavRow(null, "◐", "المظهر", theme, last = true) { onPage(SettingsPage.APPEARANCE) }
        }
        NavGroup {
            NavRow(Icons.Default.Notifications, null, "الأذان",
                if (remember { AdhanStore(ctx).load().enabled }) "مفعّل" else "معطّل", last = true) { onPage(SettingsPage.ADHAN) }
        }
        NavGroup {
            NavRow(Icons.Default.AddCircle, null, "العدّاد",
                "الاهتزاز والصوت والانتقال", last = true) { onPage(SettingsPage.COUNTER) }
        }
        NavGroup {
            NavRow(Icons.Default.Lock, null, "البيانات والتطبيق",
                "الخصوصية والمسح وحول", last = true) { onPage(SettingsPage.DATA) }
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
                Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(Brush.linearGradient(listOf(AppTheme.colors.accentStrong, AppTheme.colors.accent))),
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
