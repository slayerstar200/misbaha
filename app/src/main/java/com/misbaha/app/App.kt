package com.misbaha.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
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

private data class TabItem(val ar: String, val fr: String, val icon: ImageVector)

/** أيقونة تقويم (Material "event") مرسومة يدوياً لأنها غير موجودة في material-icons-core */
internal val CalendarIcon: ImageVector = ImageVector.Builder(
    name = "CalendarEvent",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).addPath(
    pathData = PathParser().parsePathString(
        "M17,12h-5v5h5v-5zM16,1v2H8V1H6v2H5c-1.11,0 -1.99,0.9 -1.99,2L3,19c0,1.1 0.89,2 2,2h14c1.1,0 2,-0.9 2,-2V5c0,-1.1 -0.9,-2 -2,-2h-1V1h-2zm3,18H5V8h14v11z"
    ).toNodes(),
    fill = SolidColor(Color.Black)
).build()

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
    TabItem("الأذكار", "Adhkar", Icons.Default.Home),
    TabItem("العدّاد", "Compteur", Icons.Default.AddCircle),
    TabItem("الإحصاءات", "Stats", Icons.Default.DateRange),
    TabItem("التقويم", "Calendrier", CalendarIcon),
    TabItem("الإعدادات", "Paramètres", Icons.Default.Settings),
    TabItem("المواقيت", "Horaires", ClockIcon)
)

@Composable
fun MisbahaApp(vm: MisbahaViewModel, onTap: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val tab by vm.tab.collectAsStateWithLifecycle()
    val pace by vm.pace.collectAsStateWithLifecycle()

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, item ->
                    NavigationBarItem(
                        selected = tab == index,
                        onClick = { vm.setTab(index) },
                        icon = { Icon(item.icon, contentDescription = null) },
                        label = {
                            Text(
                                text = tr(item.ar, item.fr),
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                    )
                }
            }
        }
    ) { inner ->
        Box(Modifier.padding(inner)) {
            when (tab) {
                0 -> AdhkarScreen(state = state, vm = vm)
                1 -> CounterScreen(state = state, vm = vm, paceMs = pace, onTap = onTap)
                2 -> StatsScreen(state = state)
                3 -> CalendarScreen(hijriAdjust = state.settings.hijriAdjust)
                4 -> SettingsScreen(state = state, vm = vm)
                else -> PrayerTimesScreen(hijriAdjust = state.settings.hijriAdjust)
            }
        }
    }
}
