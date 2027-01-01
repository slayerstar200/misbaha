package com.misbaha.app

import androidx.compose.foundation.Image
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.background
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Place
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private data class TabItem(val tab: AppTab, val label: String, val art: Int)

/** أيقونة ساعة (Material "schedule") لتبويب مواقيت الصلاة */
internal val ClockIcon: ImageVector = ImageVector.Builder(
    name = "Schedule",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).addPath(
    pathData = PathParser().parsePathString(
        "M11.99,2C6.47,2 2,6.48 2,12s4.47,10 9.99,10C17.52,22 22,17.52 22,12S17.52,2 11.99,2zM12,20c-4.42,0 -8,-3.58 -8,-8s3.58,-8 8,-8 8,3.58 8,8 -3.58,8 -8,8zM12.5,7H11v6l5.25,3.15 0.75,-1.23 -4.5,-2.67z"
    ).toNodes(),
    fill = SolidColor(Color.Black)
).build()

private val tabs = listOf(
    TabItem(AppTab.TIMES, "المواقيت", R.drawable.nav_times),
    TabItem(AppTab.ADHKAR, "الأذكار", R.drawable.nav_adhkar),
    TabItem(AppTab.QURAN, "القرآن", R.drawable.nav_quran),
    TabItem(AppTab.COUNTER, "المسبحة", R.drawable.nav_counter),
    TabItem(AppTab.QIBLA, "القبلة", R.drawable.nav_qibla),
    TabItem(AppTab.SETTINGS, "الإعدادات", R.drawable.nav_settings)
)

@Composable
fun MisbahaApp(vm: MisbahaViewModel, onTap: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val tab by vm.tab.collectAsStateWithLifecycle()
    val pace by vm.pace.collectAsStateWithLifecycle()

    val c = AppTheme.colors
    val glass = AppTheme.design.glass
    val backdrop = remember { Backdrop() }
    // الرجوع من أي قسم يعيد إلى المواقيت؛ الصفحات الداخلية تعالج الرجوع قبل ذلك
    BackHandler(enabled = tab != AppTab.TIMES) { vm.setTab(AppTab.TIMES) }
    // حالة التنقل لكل قسم مؤقتة: عند مغادرته تُحذف فيعود إلى صفحته الرئيسية (لا يمس البيانات المحفوظة)
    val sections = rememberSaveableStateHolder()
    LaunchedEffect(tab) { AppTab.values().filter { it != tab }.forEach { sections.removeState(it.name) } }
    // الضغط على أيقونة القسم الحالي يعيده أيضاً إلى صفحته الرئيسية
    var reset by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        // لون الخلفية يمتد خلف شريط الحالة، والمحتوى يبقى تحته بفضل inner
        modifier = Modifier.background(c.backgroundBrush),
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        contentColor = c.text,
        bottomBar = {
            if (!ReaderMode.fullScreen) RizwanNavBar(
                items = tabs.map { NavItem(it.label, it.art) },
                selected = tabs.indexOfFirst { it.tab == tab },
                onSelect = {
                    val next = tabs[it].tab
                    if (next == tab) reset++
                    vm.setTab(next)
                },
                modifier = Modifier.navigationBarsPadding().padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
    ) { inner ->
        // المحتوى ينتهي فوق الشريط، فلا يظهر أي نص تحته
        val below = inner.calculateBottomPadding()
                CompositionLocalProvider(LocalBottomInset provides 0.dp) {
        // تلاشٍ موحد عند تبديل الأقسام
        val fade = remember(tab) { Animatable(0f) }
        LaunchedEffect(tab) { fade.animateTo(1f, tween(Ds.MotionMs)) }
        Box(
            Modifier.fillMaxSize().blurSource(backdrop, glass).background(c.backgroundBrush)
                .padding(top = inner.calculateTopPadding(), bottom = below)
        ) {
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = if (tab == AppTab.QURAN) 1f else fade.value }) {
            sections.SaveableStateProvider(tab.name) {
                key(reset) { when (tab) {
                    AppTab.TIMES -> PrayerTimesScreen(hijriAdjust = state.settings.hijriAdjust)
                    AppTab.ADHKAR -> AdhkarScreen(state = state, vm = vm)
                    AppTab.QURAN -> QuranScreen()
                    AppTab.COUNTER -> CounterScreen(state = state, vm = vm, paceMs = pace, onTap = onTap)
                    AppTab.QIBLA -> QiblaTabScreen()
                    AppTab.SETTINGS -> SettingsScreen(state = state, vm = vm)
                } }
            }
            }
        }
        }
    }
}
