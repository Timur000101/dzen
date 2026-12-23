package app.dzen.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import app.dzen.data.TimerState
import app.dzen.domain.Cycle
import app.dzen.focus.FocusLock
import app.dzen.focus.InstalledApp
import app.dzen.ui.DzenCheckbox
import app.dzen.ui.DzenViewModel
import app.dzen.ui.HintText
import app.dzen.ui.Lucide
import app.dzen.ui.Nebula
import app.dzen.ui.NebulaFill
import app.dzen.ui.PageHeader
import app.dzen.ui.PillButton
import app.dzen.ui.PillStyle
import app.dzen.ui.RoundIconButton
import app.dzen.ui.Sheet
import app.dzen.ui.formatMinutes
import app.dzen.ui.plural
import app.dzen.ui.theme.Palette
import app.dzen.ui.theme.Slopes
import app.dzen.ui.theme.display
import app.dzen.ui.theme.sans
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

// ---------- Экран поверх закрытого приложения ----------

/** [app] — название закрытого приложения. [onOver] вызывается, когда сессия закончилась и держать экран незачем. */
@Composable
fun FocusLockScreen(app: String?, timer: TimerState?, onReturn: () -> Unit, onStop: () -> Unit, onOver: () -> Unit) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val over by rememberUpdatedState(onOver)
    LaunchedEffect(timer) {
        while (Cycle.guardsFocus(timer, System.currentTimeMillis())) {
            now = System.currentTimeMillis()
            delay(1000)
        }
        over()
    }

    Box(Modifier.fillMaxSize().background(Palette.bg)) {
        NebulaFill(Nebula.Ember, Modifier.fillMaxWidth().height(560.dp))
        if (timer == null) return@Box
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PageHeader("Идёт фокус")
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
            ) {
                val sec = ((timer.endsAt - now).coerceAtLeast(0) + 999) / 1000
                Countdown("%d:%02d".format(sec / 60, sec % 60))
                Text(
                    "осталось из ${timer.plannedMinutes} ${plural(timer.plannedMinutes, "минуты", "минут", "минут")}",
                    style = sans(15),
                    color = Palette.soft,
                )
                if (timer.task.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text("Одна задача", style = sans(13), color = Palette.muted)
                    Text(timer.task, style = display(22, lh = 1.35), color = Palette.text)
                }
                Spacer(Modifier.height(10.dp))
                HintText(if (app != null) "«$app» откроется, когда закончится сессия." else "Приложение откроется, когда закончится сессия.")
            }
            PillButton("Вернуться", onReturn, Modifier.fillMaxWidth(), icon = Lucide.Flame)
            val done = Cycle.sessionMinutes(timer.startedAt, timer.plannedMinutes, now)
            PillButton(
                if (done > 0) "Закончить и записать ${formatMinutes(done)}" else "Закончить фокус",
                onStop,
                Modifier.fillMaxWidth(),
                style = PillStyle.CARD,
                height = 52.dp,
            )
        }
    }
}

// ---------- Доступ к специальным возможностям ----------

/** Служба блокировки включена. Проверяется при каждом возврате на экран: включают её в настройках телефона. */
@Composable
internal fun rememberLockReady(): Boolean {
    val context = LocalContext.current
    var ready by remember { mutableStateOf(FocusLock.isEnabled(context)) }
    LifecycleResumeEffect(Unit) {
        ready = FocusLock.isEnabled(context)
        onPauseOrDispose {}
    }
    return ready
}

/** Блокировка включена в «Дзене», но не в телефоне: доступ ещё не дали, или его отключила прошивка. */
@Composable
internal fun FocusLockAlert() {
    val context = LocalContext.current
    Sheet(brush = Slopes.alert, radius = 28.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Lucide.ShieldCheck, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
            Text(
                "Блокировка пока не работает: включи «Дзен» в специальных возможностях телефона. " +
                    "Приложение узнаёт только, что открылось, — содержимое экрана ему недоступно.",
                style = sans(15, 500, 1.4),
                color = Color.White,
            )
        }
        PillButton(
            "Открыть спецвозможности",
            { context.openSettings(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
            Modifier.fillMaxWidth(),
            height = 52.dp,
        )
        // Android 13+ не даёт включить службу приложению, поставленному не из магазина, пока это не разрешат отдельно.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            HintText(
                "Телефон не даёт включить? Открой страницу «Дзена», нажми ⋮ и выбери «Разрешить ограниченные настройки». " +
                    "Этот пункт появляется после первой попытки.",
                size = 13,
                color = Palette.onColor,
            )
            PillButton(
                "Страница «Дзена» в настройках",
                { context.openSettings(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))) },
                Modifier.fillMaxWidth(),
                style = PillStyle.GLASS,
                height = 52.dp,
            )
        }
    }
}

private fun Context.openSettings(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        startActivity(Intent(Settings.ACTION_SETTINGS))
    }
}

// ---------- Исключения ----------

/** Какие приложения открываются и во время фокуса. */
@Composable
fun FocusAppsScreen(vm: DzenViewModel, nav: NavController) {
    val context = LocalContext.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    // Выбранные — сверху, но по состоянию на открытие: строка не должна убегать из-под пальца.
    val chosenAtOpen = remember { settings.focusAllowed }
    val apps by produceState<List<InstalledApp>?>(null) {
        value = withContext(Dispatchers.IO) { FocusLock.choices(context).sortedByDescending { it.pkg in chosenAtOpen } }
    }
    val bars = WindowInsets.navigationBars.asPaddingValues()

    Box(Modifier.fillMaxSize().background(Palette.bg)) {
        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding().windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal)),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp + bars.calculateBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                PageHeader(
                    "Исключения",
                    "Эти приложения открываются и во время фокуса. Телефон, будильник, настройки, клавиатура и домашний экран доступны всегда. " +
                        "Звонки в мессенджере пройдут, только если отметить его здесь.",
                    leading = { RoundIconButton(Lucide.ArrowLeft, "Назад", { nav.popBackStack() }, size = 44.dp, background = Color(0x1AFFFFFF)) },
                )
                Spacer(Modifier.height(8.dp))
            }
            val list = apps
            if (list == null) {
                item { HintText("Собираю список приложений…") }
            } else {
                items(list, key = { it.pkg }) { app ->
                    AppRow(app, app.pkg in settings.focusAllowed) { on ->
                        vm.updateSettings { it.copy(focusAllowed = if (on) it.focusAllowed + app.pkg else it.focusAllowed - app.pkg) }
                    }
                }
            }
        }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().windowInsetsBottomHeight(WindowInsets.navigationBars).background(Palette.bg.copy(alpha = 0.92f)))
    }
}

@Composable
private fun AppRow(app: InstalledApp, checked: Boolean, onChange: (Boolean) -> Unit) {
    val context = LocalContext.current
    var icon by remember(app.pkg) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(app.pkg) {
        icon = withContext(Dispatchers.IO) {
            runCatching { context.packageManager.getApplicationIcon(app.pkg).toBitmap(ICON_PX, ICON_PX).asImageBitmap() }.getOrNull()
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Palette.card)
            .toggleable(checked, role = Role.Checkbox, onValueChange = onChange)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp)) {
            icon?.let { Image(it, contentDescription = null, modifier = Modifier.fillMaxSize()) }
        }
        Text(app.label, style = sans(16, 500), color = Palette.text, modifier = Modifier.weight(1f))
        DzenCheckbox(checked)
    }
}

private const val ICON_PX = 128
