package app.dzen.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.WaterDrop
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
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.dzen.ui.screens.EarthScreen
import app.dzen.ui.screens.FireEditScreen
import app.dzen.ui.screens.FireScreen
import app.dzen.ui.screens.PathScreen
import app.dzen.ui.screens.PrinciplesScreen
import app.dzen.ui.screens.ReviewScreen
import app.dzen.ui.screens.SettingsScreen
import app.dzen.ui.screens.TodayScreen
import app.dzen.ui.screens.WaterScreen
import app.dzen.ui.screens.WindEditScreen
import java.time.LocalDate

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("today", "Сегодня", Icons.Outlined.WbSunny),
    Tab("earth", "Земля", Icons.Outlined.Landscape),
    Tab("water", "Вода", Icons.Outlined.WaterDrop),
    Tab("fire", "Огонь", Icons.Outlined.LocalFireDepartment),
    Tab("path", "Путь", Icons.Outlined.SelfImprovement),
)

@Composable
fun DzenRoot() {
    val vm: DzenViewModel = viewModel()
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val onTab = tabs.any { it.route == route }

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
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = "today", modifier = Modifier.padding(padding)) {
            composable("today") { TodayScreen(vm, nav) }
            composable("earth") { EarthScreen(vm, nav) }
            composable("water") { WaterScreen(vm) }
            composable("fire") { FireScreen(vm, nav) }
            composable("path") { PathScreen(vm, nav) }
            composable("review/{date}") { e ->
                val date = e.arguments?.getString("date")?.let(LocalDate::parse) ?: LocalDate.now()
                ReviewScreen(vm, date, onBack = { nav.popBackStack() })
            }
            composable(
                "fire/new?cause={cause}",
                arguments = listOf(
                    navArgument("cause") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                ),
            ) { e ->
                FireEditScreen(vm, initialCause = e.arguments?.getString("cause").orEmpty(), onBack = { nav.popBackStack() })
            }
            composable("wind/new") { WindEditScreen(vm, onBack = { nav.popBackStack() }) }
            composable("settings") { SettingsScreen(vm, nav) }
            composable("principles") { PrinciplesScreen(onBack = { nav.popBackStack() }) }
        }
    }
}
