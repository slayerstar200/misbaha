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
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
    val (navOn, navOff) = navTextColors(glass, c, glass.autoReduce && isWeakDevice(LocalContext.current), realBlurActive(glass))
    val backdrop = remember { Backdrop() }
    val itemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = c.accentStrong, selectedTextColor = navOn, indicatorColor = androidx.compose.ui.graphics.Color.Transparent,
        unselectedIconColor = navOff, unselectedTextColor = navOff
    )

    // الرجوع من أي قسم يعيد إلى المواقيت؛ الصفحات الداخلية تعالج الرجوع قبل ذلك
    BackHandler(enabled = tab != AppTab.TIMES) { vm.setTab(AppTab.TIMES) }
    // يحفظ حالة كل قسم (الصفحة المفتوحة وموضع التمرير) عند التنقل
    val sections = rememberSaveableStateHolder()

    Scaffold(
        // لون الخلفية يمتد خلف شريط الحالة، والمحتوى يبقى تحته بفضل inner
        modifier = Modifier.background(c.backgroundBrush),
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        contentColor = c.text,
        bottomBar = {
            GlassSurface(glass, c, tab.ordinal, tabs.size, backdrop, Modifier.navigationBarsPadding().padding(horizontal = 8.dp, vertical = 4.dp)) {
            NavigationBar(
                modifier = Modifier.height(84.dp),
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                windowInsets = WindowInsets(0, 0, 0, 0)
            ) {
                tabs.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item.tab,
                        colors = itemColors,
                        onClick = { vm.setTab(item.tab) },
                        icon = {
                            val on = tab == item.tab
                            val arch = RoundedCornerShape(topStartPercent = 50, topEndPercent = 50, bottomStartPercent = 18, bottomEndPercent = 18)
                            val gold = AppTheme.colors.accent
                            Box(
                                Modifier.size(width = 52.dp, height = 48.dp).then(
                                    if (on) Modifier.background(Brush.verticalGradient(listOf(gold.copy(alpha = 0.05f), gold.copy(alpha = 0.35f))), arch)
                                        .border(1.5.dp, gold, arch) else Modifier
                                ),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(painterResource(item.art), contentDescription = null, modifier = Modifier.size(if (on) 44.dp else 38.dp))
                            }
                        },
                        label = {
                            Text(
                                text = item.label,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                    )
                }
            }
            }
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
                when (tab) {
                    AppTab.TIMES -> PrayerTimesScreen(hijriAdjust = state.settings.hijriAdjust)
                    AppTab.ADHKAR -> AdhkarScreen(state = state, vm = vm)
                    AppTab.QURAN -> QuranScreen()
                    AppTab.COUNTER -> CounterScreen(state = state, vm = vm, paceMs = pace, onTap = onTap)
                    AppTab.QIBLA -> QiblaTabScreen()
                    AppTab.SETTINGS -> SettingsScreen(state = state, vm = vm)
                }
            }
            }
        }
        }
    }
}
