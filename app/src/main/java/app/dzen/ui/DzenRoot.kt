package app.dzen.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WbSunny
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
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.dzen.ui.screens.DayScreen
import app.dzen.ui.screens.FocusScreen
import app.dzen.ui.screens.HabitsScreen
import app.dzen.ui.screens.SettingsScreen
import app.dzen.ui.screens.SystemScreen
import app.dzen.ui.screens.WeekScreen

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("day", "Сегодня", Icons.Outlined.WbSunny),
    Tab("focus", "Фокус", Icons.Outlined.Timer),
    Tab("system", "Система", Icons.Outlined.Tune),
    Tab("week", "Неделя", Icons.Outlined.CalendarMonth),
    Tab("habits", "13", Icons.Outlined.FormatListNumbered),
)

@Composable
fun DzenRoot() {
    val vm: DzenViewModel = viewModel()
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val onTab = tabs.any { it.route == route }
    val timer by vm.timer.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (onTab) {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = { nav.navigateTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(if (tab.route == "focus" && timer != null) "Идёт…" else tab.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = "day", modifier = Modifier.padding(padding)) {
            composable("day") { DayScreen(vm, nav) }
            composable("focus") { FocusScreen(vm) }
            composable("system") { SystemScreen(vm) }
            composable("week") { WeekScreen(vm, nav) }
            composable("habits") { HabitsScreen(vm, nav) }
            composable("settings") { SettingsScreen(vm, nav) }
        }
    }
}
