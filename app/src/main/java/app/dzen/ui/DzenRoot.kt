package app.dzen.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.CalendarViewWeek
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.TableRows
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.dzen.data.TimerState
import app.dzen.ui.screens.DayScreen
import app.dzen.ui.screens.FocusScreen
import app.dzen.ui.screens.HabitsScreen
import app.dzen.ui.screens.SettingsScreen
import app.dzen.ui.screens.SystemScreen
import app.dzen.ui.screens.WeekScreen
import app.dzen.ui.theme.sans
import kotlinx.coroutines.delay

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("day", "Сегодня", Icons.Outlined.LightMode),
    Tab("focus", "Фокус", Icons.Outlined.HourglassEmpty),
    Tab("system", "Система", Icons.Outlined.TableRows),
    Tab("week", "Неделя", Icons.Outlined.CalendarViewWeek),
    Tab("habits", "13", Icons.AutoMirrored.Outlined.MenuBook),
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
        containerColor = Palette.bg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (onTab) NavBar(route, timer) { nav.navigateTab(it) }
        },
    ) { padding ->
        NavHost(nav, startDestination = "day") {
            composable("day") { DayScreen(vm, nav, padding) }
            composable("focus") { FocusScreen(vm, padding) }
            composable("system") { SystemScreen(vm, padding) }
            composable("week") { WeekScreen(vm, nav, padding) }
            composable("habits") { HabitsScreen(vm, nav, padding) }
            composable("settings") { SettingsScreen(vm, nav) }
        }
    }
}

/** Нижняя панель макета: значок в пилюле, у активной вкладки пилюля цвета нити. */
@Composable
private fun NavBar(route: String?, timer: TimerState?, onSelect: (String) -> Unit) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(timer?.startedAt) {
        while (timer != null) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }
    val line = Palette.line
    Column(
        Modifier
            .fillMaxWidth()
            .background(Palette.surface)
            .drawBehind { drawLine(line, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx()) }
            .navigationBarsPadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().height(72.dp).padding(8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEach { tab ->
                val selected = route == tab.route
                // Пока идёт таймер, вкладка «Фокус» тлеет угольком и показывает остаток (привычка 11).
                val running = tab.route == "focus" && timer != null
                val left = timer?.let { (it.endsAt - now).coerceAtLeast(0) } ?: 0L
                val label = when {
                    !running -> tab.label
                    left == 0L -> "Готово"
                    else -> "${(left + 59_999) / 60_000} мин"
                }
                val accent = if (running) Palette.ember else Palette.thread
                val pill = when {
                    running -> Palette.emberSoft
                    selected -> Palette.threadSoft
                    else -> Color.Transparent
                }
                val highlighted = selected || running
                Column(
                    Modifier
                        .width(72.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(role = Role.Tab) { onSelect(tab.route) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                ) {
                    Box(
                        Modifier.size(56.dp, 32.dp).clip(RoundedCornerShape(16.dp)).background(pill),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (running) Icons.Outlined.HourglassBottom else tab.icon,
                            contentDescription = null,
                            tint = if (highlighted) accent else Palette.ink2,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Text(
                        label,
                        style = sans(12, if (highlighted) 600 else 400),
                        color = if (highlighted) accent else Palette.ink2,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
