package com.misbaha.app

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
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private data class TabItem(val label: String, val icon: ImageVector)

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
    TabItem("الأذكار", Icons.Outlined.Home),
    TabItem("المسبحة", Icons.Outlined.AddCircle),
    TabItem("الإعدادات", Icons.Outlined.Settings),
    TabItem("المواقيت", ClockIcon),
    TabItem("القبلة", Icons.Outlined.Place)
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
        selectedIconColor = c.accentStrong, selectedTextColor = navOn, indicatorColor = c.soft,
        unselectedIconColor = navOff, unselectedTextColor = navOff
    )

    Scaffold(
        // لون الخلفية يمتد خلف شريط الحالة، والمحتوى يبقى تحته بفضل inner
        modifier = Modifier.background(c.backgroundBrush),
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        contentColor = c.text,
        bottomBar = {
            GlassSurface(glass, c, tab, tabs.size, backdrop, Modifier.navigationBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp)) {
            NavigationBar(
                modifier = Modifier.height(68.dp),
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                windowInsets = WindowInsets(0, 0, 0, 0)
            ) {
                tabs.forEachIndexed { index, item ->
                    NavigationBarItem(
                        selected = tab == index,
                        colors = itemColors,
                        onClick = { vm.setTab(index) },
                        icon = {
                            val filled = listOf(Icons.Filled.Home, Icons.Filled.AddCircle, Icons.Filled.Settings, null, Icons.Filled.Place)[index]
                            Icon(if (tab == index && filled != null) filled else item.icon, contentDescription = null)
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
        // المحتوى يمتد خلف الشريط ليظهر التمويه؛ المسبحة ثابتة (لا تُمرَّر) فتبقى فوقه
        val below = inner.calculateBottomPadding()
        val fixed = tab == 1
        CompositionLocalProvider(LocalBottomInset provides if (fixed) 0.dp else below) {
        Box(
            Modifier.fillMaxSize().blurSource(backdrop, glass).background(c.backgroundBrush)
                .padding(top = inner.calculateTopPadding(), bottom = if (fixed) below else 0.dp)
        ) {
            when (tab) {
                0 -> AdhkarScreen(state = state, vm = vm)
                1 -> CounterScreen(state = state, vm = vm, paceMs = pace, onTap = onTap)
                2 -> SettingsScreen(state = state, vm = vm)
                4 -> QiblaTabScreen()
                else -> PrayerTimesScreen(hijriAdjust = state.settings.hijriAdjust)
            }
        }
        }
    }
}
