package app.dzen.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.dzen.data.TimerState
import app.dzen.domain.Cycle
import app.dzen.ui.screens.DayScreen
import app.dzen.ui.screens.FocusAppsScreen
import app.dzen.ui.screens.FocusExitScreen
import app.dzen.ui.screens.FocusScreen
import app.dzen.ui.screens.HabitsScreen
import app.dzen.ui.screens.SettingsScreen
import app.dzen.ui.screens.SystemScreen
import app.dzen.ui.screens.WeekScreen
import app.dzen.ui.theme.Palette
import app.dzen.ui.theme.sans
import kotlinx.coroutines.delay

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private const val FOCUS = "focus"
private const val FOCUS_EXIT = "focus-exit/{quote}/{save}"

private val tabs = listOf(
    Tab("day", "Сегодня", Lucide.Sun),
    Tab("system", "Система", Lucide.Layers),
    Tab("week", "Неделя", Lucide.CalendarDays),
    Tab("habits", "13", Lucide.BookOpen),
)

@Composable
fun DzenRoot(focusRequests: Int) {
    val vm: DzenViewModel = viewModel()
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val onTab = route == FOCUS || tabs.any { it.route == route }
    val timer by vm.timer.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()

    KeepScreenOn(timer, settings.keepScreenOn)
    LaunchedEffect(focusRequests) {
        if (focusRequests > 0) nav.navigateTab(FOCUS)
    }

    Scaffold(
        containerColor = Palette.bg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (onTab) TabBar(route, timer) { nav.navigateTab(it) }
        },
    ) { padding ->
        NavHost(nav, startDestination = "day") {
            composable("day") { DayScreen(vm, nav, padding) }
            composable(FOCUS) {
                FocusScreen(vm, padding, onExit = { save ->
                    // Второе касание во время перехода не должно открыть вторую фразу поверх первой.
                    if (nav.currentDestination?.route == FOCUS) nav.navigate("focus-exit/${vm.nextQuote()}/$save")
                })
            }
            composable(
                FOCUS_EXIT,
                arguments = listOf(navArgument("quote") { type = NavType.IntType }, navArgument("save") { type = NavType.BoolType }),
            ) { exit ->
                val save = exit.arguments?.getBoolean("save") ?: true
                // Именно этот экран: если он уже закрывается, второй вызов не должен закрыть и «Фокус» под ним.
                val close = { nav.popBackStack(FOCUS_EXIT, inclusive = true) }
                FocusExitScreen(
                    quote = Quotes.all[exit.arguments?.getInt("quote") ?: 0],
                    timer = timer,
                    save = save,
                    onReturn = { close() },
                    onStop = { vm.finishTimer(save) },
                    onOver = { close() },
                )
            }
            composable("system") { SystemScreen(vm, padding) }
            composable("week") { WeekScreen(vm, nav, padding) }
            composable("habits") { HabitsScreen(vm, nav, padding) }
            composable("settings") { SettingsScreen(vm, nav) }
            composable("focus-apps") { FocusAppsScreen(vm, nav) }
        }
    }
}

/** Экран не гаснет, пока идёт рабочая сессия и открыт «Дзен» — на любой вкладке. */
@Composable
private fun KeepScreenOn(timer: TimerState?, enabled: Boolean) {
    val view = LocalView.current
    LaunchedEffect(timer, enabled) {
        if (!enabled) return@LaunchedEffect
        try {
            while (Cycle.guardsFocus(timer, System.currentTimeMillis())) {
                view.keepScreenOn = true
                delay(1_000)
            }
        } finally {
            view.keepScreenOn = false
        }
    }
}

/**
 * Нижняя панель: капсула с четырьмя вкладками и отдельный шар «Фокус».
 * Подпись есть только у активной вкладки. Фон — затухание, чтобы содержимое проезжало под панелью.
 */
@Composable
private fun TabBar(route: String?, timer: TimerState?, onSelect: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(0f to Palette.bg.copy(alpha = 0f), 0.4f to Palette.bg.copy(alpha = 0.94f), 0.65f to Palette.bg))
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BoxWithConstraints(Modifier.weight(1f)) {
            // Если с подписью остальным вкладкам не хватает места, остаются одни значки.
            // На узком экране так бывает и во время таймера: раскрытый шар с остатком важнее подписи.
            val labeled = maxWidth >= 250.dp
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .clip(CircleShape)
                    .background(Color(0xF21C1C1C))
                    .border(1.dp, Color(0x12FFFFFF), CircleShape)
                    .padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                tabs.forEach { TabItem(it, route == it.route, labeled) { onSelect(it.route) } }
            }
        }
        FocusOrb(route == FOCUS, timer) { onSelect(FOCUS) }
    }
}

@Composable
private fun RowScope.TabItem(tab: Tab, selected: Boolean, labeled: Boolean, onClick: () -> Unit) {
    val fill by animateColorAsState(if (selected) Color(0xFF3A3A3A) else Color.Transparent, label = "tab")
    Row(
        Modifier
            .then(if (selected && labeled) Modifier.width(128.dp) else Modifier.weight(1f))
            .fillMaxHeight()
            .clip(RoundedCornerShape(25.dp))
            .background(fill)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected },
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            tab.icon,
            contentDescription = if (selected && labeled) null else tab.label,
            tint = if (selected) Palette.text else Palette.muted,
            modifier = Modifier.size(21.dp),
        )
        if (selected && labeled) Text(tab.label, style = sans(15, 600), color = Palette.text, maxLines = 1)
    }
}

private fun orbGlow(radius: Float, center: Offset) =
    Brush.radialGradient(0f to Color(0xFFC2520F), 0.65f to Color(0xFF6B2A08), 1f to Color(0xFF2A1208), center = center, radius = radius)

/** Шар «Фокус»: на своём экране и пока идёт таймер раскрыт и показывает остаток (привычка 11). */
@Composable
private fun FocusOrb(selected: Boolean, timer: TimerState?, onClick: () -> Unit) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(timer?.startedAt) {
        while (timer != null) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }
    val left = timer?.let { (it.endsAt - now).coerceAtLeast(0) }
    val label = when {
        left == null -> "Фокус"
        left == 0L -> "Готово"
        else -> "${(left + 59_999) / 60_000} мин"
    }
    val open = selected || timer != null
    val width by animateDpAsState(if (open) 128.dp else 60.dp, label = "orb")
    Row(
        Modifier
            .size(width, 60.dp)
            .clip(CircleShape)
            .drawBehind {
                // Свечение тянется по всей кнопке: круглый градиент растянут до её ширины.
                scale(size.width / size.height, 1f) { drawRect(orbGlow(size.height / 2, center), Offset(center.x - size.height / 2, 0f), Size(size.height, size.height)) }
            }
            .border(if (open) 2.dp else 1.dp, if (open) Palette.emberText else Palette.ember.copy(alpha = 0.4f), CircleShape)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected },
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Lucide.Flame, contentDescription = if (open) null else "Фокус", tint = Color.White, modifier = Modifier.size(22.dp))
        if (open) Text(label, style = sans(15, 600), color = Color.White, maxLines = 1)
    }
}
