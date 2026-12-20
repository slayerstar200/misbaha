package com.misbaha.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private data class TabItem(val label: String, val icon: ImageVector)

private val tabs = listOf(
    TabItem("العدّاد", Icons.Default.Home),
    TabItem("الإحصاءات", Icons.Default.DateRange),
    TabItem("الإعدادات", Icons.Default.Settings)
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
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ) { inner ->
        Box(Modifier.padding(inner)) {
            when (tab) {
                0 -> CounterScreen(state = state, vm = vm, paceMs = pace, onTap = onTap)
                1 -> StatsScreen(state = state)
                else -> SettingsScreen(state = state, vm = vm)
            }
        }
    }
}
