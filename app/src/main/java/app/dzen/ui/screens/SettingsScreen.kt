package app.dzen.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import app.dzen.focus.FocusLock
import app.dzen.notify.Notifications
import app.dzen.ui.ChoiceChip
import app.dzen.ui.DzenSwitch
import app.dzen.ui.DzenViewModel
import app.dzen.ui.HintText
import app.dzen.ui.Lucide
import app.dzen.ui.PageHeader
import app.dzen.ui.PillButton
import app.dzen.ui.PillStyle
import app.dzen.ui.RoundIconButton
import app.dzen.ui.Section
import app.dzen.ui.Sheet
import app.dzen.ui.TabPage
import app.dzen.ui.TimeDialog
import app.dzen.ui.hhmm
import app.dzen.ui.plural
import app.dzen.ui.theme.Palette
import app.dzen.ui.theme.Slopes
import app.dzen.ui.theme.sans
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalTime

private enum class TimeTarget { EVENING, WEEKLY }

private val shortDays = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

@Composable
fun SettingsScreen(vm: DzenViewModel, nav: NavController) {
    val context = LocalContext.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var canPost by remember { mutableStateOf(Notifications.canPost(context)) }
    val lockReady = rememberLockReady()
    var picking by remember { mutableStateOf<TimeTarget?>(null) }
    var exportResult by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        canPost = granted
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = runCatching {
                    val json = vm.exportJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                    }
                }.isSuccess
                exportResult = if (ok) "Данные экспортированы" else "Не удалось сохранить файл"
            }
        }
    }

    fun askPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !canPost) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Box {
        TabPage(WindowInsets.navigationBars.asPaddingValues()) {
            PageHeader(
                "Настройки",
                leading = { RoundIconButton(Lucide.ArrowLeft, "Назад", { nav.popBackStack() }, size = 44.dp, background = Color(0x1AFFFFFF)) },
            )
            if (settings.remindersEnabled && !canPost) PermissionAlert(::askPermissionIfNeeded)

            Section("Напоминания", gap = 8.dp) {
                val on = settings.remindersEnabled
                SwitchCard(
                    "Напоминания",
                    "Вечерний сброс и еженедельный обзор. Утреннего напоминания нет намеренно: первые 30 минут — без телефона.",
                    on,
                ) { v ->
                    vm.updateSettings { it.copy(remindersEnabled = v) }
                    if (v) askPermissionIfNeeded()
                }
                SettingCard(on) {
                    TimeRow("Вечерний сброс", null, hhmm(settings.eveningHour, settings.eveningMinute), on) { picking = TimeTarget.EVENING }
                }
                SettingCard(on) {
                    Text("Еженедельный обзор", style = sans(16, 500), color = Palette.text)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        shortDays.forEachIndexed { i, d ->
                            // Недоступность уже показывает вся карточка, поэтому чип не бледнеет второй раз.
                            ChoiceChip(
                                d,
                                settings.weeklyDay == i + 1,
                                { vm.updateSettings { it.copy(weeklyDay = i + 1) } },
                                Modifier.weight(1f),
                                enabled = on,
                                dim = false,
                            )
                        }
                    }
                    TimeRow("Время обзора", "20–30 минут, в одно и то же время", hhmm(settings.weeklyHour, settings.weeklyMinute), on) {
                        picking = TimeTarget.WEEKLY
                    }
                }
                SwitchCard("Перерывы", "Напоминать о запланированных 20-минутных перерывах.", settings.breakReminders, enabled = on) { v ->
                    vm.updateSettings { it.copy(breakReminders = v) }
                }
                HintText("Напоминания неточные: Android может сдвинуть их на несколько минут ради экономии батареи. Сигнал таймера — точный.", size = 13)
            }

            Section("Фокус", gap = 8.dp) {
                SwitchCard(
                    "Закрывать другие приложения",
                    "Пока идёт «Однозадачность» или «Глубокая работа». Откроются сами, когда выйдет время или ты закончишь сессию.",
                    settings.focusLock,
                ) { v -> vm.updateSettings { it.copy(focusLock = v) } }
                if (settings.focusLock) {
                    if (!lockReady) FocusLockAlert()
                    // Удалённые приложения остаются в наборе, но в счёт не идут.
                    val allowed = remember(settings.focusAllowed) { settings.focusAllowed.count { FocusLock.hasIcon(context, it) } }
                    ExceptionsCard(allowed) { nav.navigate("focus-apps") }
                }
                SwitchCard(
                    "Не гасить экран",
                    "В тех же двух режимах, пока открыт «Дзен». Кнопка питания гасит экран как обычно.",
                    settings.keepScreenOn,
                ) { v -> vm.updateSettings { it.copy(keepScreenOn = v) } }
                HintText(
                    "Сигнал об окончании слышен и в «Не беспокоить», и в беззвучном режиме: он звучит на громкости будильника. " +
                        "Если «Не беспокоить» глушит и будильники, сигнала не будет.",
                    size = 13,
                )
            }

            Section("Данные", gap = 8.dp) {
                Sheet(padding = PaddingValues(18.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Lucide.ShieldCheck, contentDescription = null, tint = Palette.green, modifier = Modifier.size(24.dp))
                        Text(
                            "Всё хранится только на этом телефоне: без аккаунтов, без сети, без кнопок «поделиться». " +
                                "Удаление приложения удаляет данные — время от времени делай экспорт.",
                            style = sans(15, lh = 1.45),
                            color = Palette.body,
                        )
                    }
                    PillButton(
                        "Экспорт в JSON",
                        {
                            exportResult = null
                            exportLauncher.launch("dzen-$today.json")
                        },
                        Modifier.fillMaxWidth(),
                        style = PillStyle.RAISE,
                        height = 52.dp,
                        icon = Lucide.Download,
                    )
                    exportResult?.let { Text(it, style = sans(13, 500), color = Palette.soft) }
                }
            }

            Section("О приложении", gap = 8.dp) {
                Sheet(padding = PaddingValues(18.dp)) {
                    Text(
                        "13 привычек из видео «13 японских привычек, чтобы улучшить жизнь» (канал «Проще, чем кажется») — " +
                            "с проверкой японских терминов и научной базы. Подробности и источники — в разделе «13».",
                        style = sans(15, lh = 1.45),
                        color = Palette.body,
                    )
                }
            }
        }
        // Системная подложка под кнопками навигации отключена (MainActivity), а нижней панели здесь нет.
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().windowInsetsBottomHeight(WindowInsets.navigationBars).background(Palette.bg.copy(alpha = 0.92f)))
    }

    picking?.let { target ->
        val initial = if (target == TimeTarget.EVENING) {
            LocalTime.of(settings.eveningHour, settings.eveningMinute)
        } else {
            LocalTime.of(settings.weeklyHour, settings.weeklyMinute)
        }
        TimeDialog(
            title = if (target == TimeTarget.EVENING) "Вечерний сброс" else "Еженедельный обзор",
            initial = initial,
            onDismiss = { picking = null },
            onConfirm = { t ->
                vm.updateSettings {
                    if (target == TimeTarget.EVENING) it.copy(eveningHour = t.hour, eveningMinute = t.minute)
                    else it.copy(weeklyHour = t.hour, weeklyMinute = t.minute)
                }
                picking = null
            },
        )
    }
}

/** Уведомления запрещены: напоминания включены, но их никто не увидит. */
@Composable
private fun PermissionAlert(onAsk: () -> Unit) {
    Sheet(brush = Slopes.alert, radius = 28.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Lucide.BellOff, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
            Text("Уведомления запрещены — напоминания и сигнал таймера не будут видны.", style = sans(15, 500, 1.4), color = Color.White)
        }
        PillButton("Разрешить уведомления", onAsk, Modifier.fillMaxWidth(), height = 52.dp, icon = Lucide.Bell)
    }
}

@Composable
private fun SettingCard(enabled: Boolean, content: @Composable () -> Unit) {
    Sheet(Modifier.alpha(if (enabled) 1f else 0.45f), radius = 22.dp, padding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) { content() }
}

@Composable
private fun SwitchCard(title: String, hint: String, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(22.dp))
            .background(Palette.card)
            .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = sans(16, 500), color = Palette.text)
            Text(hint, style = sans(13, lh = 1.4), color = Palette.muted)
        }
        DzenSwitch(checked, onChange, enabled = enabled, dim = false)
    }
}

@Composable
private fun ExceptionsCard(count: Int, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Palette.card)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Исключения", style = sans(16, 500), color = Palette.text)
            Text(
                if (count == 0) "Телефон, будильник и настройки доступны всегда" else "$count ${plural(count, "приложение", "приложения", "приложений")}",
                style = sans(13, lh = 1.4),
                color = Palette.muted,
            )
        }
        Icon(Lucide.ChevronRight, contentDescription = null, tint = Palette.muted, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun TimeRow(label: String, sub: String?, value: String, enabled: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = sans(if (sub == null) 16 else 15, 500), color = Palette.text)
            if (sub != null) Text(sub, style = sans(13), color = Palette.muted)
        }
        Box(
            Modifier
                .clip(CircleShape)
                .background(Palette.raise)
                .clickable(enabled = enabled, onClickLabel = "Изменить время", role = Role.Button, onClick = onClick)
                .heightIn(min = 44.dp)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(value, style = sans(18, 600), color = Palette.text)
        }
    }
}
