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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.NotificationsOff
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import app.dzen.notify.Notifications
import app.dzen.ui.ChoiceChip
import app.dzen.ui.Divider
import app.dzen.ui.DzenSwitch
import app.dzen.ui.DzenViewModel
import app.dzen.ui.GroupLabel
import app.dzen.ui.HintText
import app.dzen.ui.Palette
import app.dzen.ui.PillButton
import app.dzen.ui.PillStyle
import app.dzen.ui.RoundIconButton
import app.dzen.ui.TimeDialog
import app.dzen.ui.hhmm
import app.dzen.ui.theme.sans
import app.dzen.ui.theme.serif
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

    Column(Modifier.fillMaxSize().background(Palette.bg).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RoundIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Назад", { nav.popBackStack() }, tint = Palette.ink, iconSize = 24.dp)
            Text("Настройки", style = serif(24), color = Palette.ink)
        }
        Column(
            Modifier
                .fillMaxSize()
                // Отступ до прокрутки: системная подложка под кнопками отключена (MainActivity),
                // и без него текст настроек уезжал бы под кнопки навигации.
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            GroupLabel("Напоминания")
            SettingsCard(padding = 6) {
                SwitchRow(
                    "Напоминания",
                    "Вечерний сброс и еженедельный обзор. Утреннего напоминания нет намеренно: первые 30 минут — без телефона.",
                    settings.remindersEnabled,
                ) { on ->
                    vm.updateSettings { it.copy(remindersEnabled = on) }
                    if (on) askPermissionIfNeeded()
                }
                Divider()
                val on = settings.remindersEnabled
                TimeRow("Вечерний сброс", null, hhmm(settings.eveningHour, settings.eveningMinute), on) { picking = TimeTarget.EVENING }
                Divider()
                Column(Modifier.padding(top = 14.dp, bottom = 4.dp).alpha(if (on) 1f else 0.45f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Еженедельный обзор", style = sans(16), color = Palette.ink)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        shortDays.forEachIndexed { i, d ->
                            ChoiceChip(
                                d,
                                settings.weeklyDay == i + 1,
                                { vm.updateSettings { it.copy(weeklyDay = i + 1) } },
                                Modifier.weight(1f),
                                enabled = on,
                            )
                        }
                    }
                }
                TimeRow("Время обзора", "20–30 минут, в одно и то же время", hhmm(settings.weeklyHour, settings.weeklyMinute), on) {
                    picking = TimeTarget.WEEKLY
                }
                Divider()
                SwitchRow(
                    "Перерывы",
                    "Напоминать о запланированных 20-минутных перерывах.",
                    settings.breakReminders,
                    enabled = on,
                ) { v -> vm.updateSettings { it.copy(breakReminders = v) } }
            }
            if (settings.remindersEnabled && !canPost) {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Palette.emberSoft).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Outlined.NotificationsOff, contentDescription = null, tint = Palette.ink, modifier = Modifier.size(22.dp))
                        Text(
                            "Уведомления запрещены — напоминания и сигнал таймера не будут видны.",
                            style = sans(14, lh = 1.4),
                            color = Palette.ink,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Box(
                        Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Palette.ink)
                            .clickable(role = Role.Button) { askPermissionIfNeeded() }
                            .padding(horizontal = 18.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Разрешить уведомления", style = sans(14, 600), color = Palette.bg)
                    }
                }
            }
            HintText("Напоминания неточные: Android может сдвинуть их на несколько минут ради экономии батареи. Сигнал таймера — точный.", size = 12)

            GroupLabel("Данные")
            SettingsCard(padding = 18, gap = 12) {
                Text(
                    "Всё хранится только на этом телефоне: без аккаунтов, без сети, без кнопок «поделиться». " +
                        "Удаление приложения удаляет данные — время от времени делай экспорт.",
                    style = sans(14, lh = 1.45),
                    color = Palette.ink,
                )
                PillButton(
                    "Экспорт в JSON",
                    {
                        exportResult = null
                        exportLauncher.launch("dzen-$today.json")
                    },
                    style = PillStyle.OUTLINE,
                    height = 48.dp,
                    textSize = 15,
                    icon = Icons.Outlined.Download,
                )
                exportResult?.let { Text(it, style = sans(13, 500), color = Palette.thread) }
            }

            GroupLabel("О приложении")
            SettingsCard(padding = 18, gap = 8) {
                Text(
                    "13 привычек из видео «13 японских привычек, чтобы улучшить жизнь» (канал «Проще, чем кажется») — " +
                        "с проверкой японских терминов и научной базы. Подробности и источники — на вкладке «13».",
                    style = sans(14, lh = 1.45),
                    color = Palette.ink,
                )
            }
        }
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

/** Карточка настроек: поверхность со скруглением 24. [padding] — отступ сверху и снизу, по бокам всегда 18. */
@Composable
private fun SettingsCard(padding: Int, gap: Int = 0, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Palette.surface).padding(horizontal = 18.dp, vertical = padding.dp),
        verticalArrangement = Arrangement.spacedBy(gap.dp),
        content = content,
    )
}

@Composable
private fun SwitchRow(title: String, hint: String, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .clickable(enabled = enabled, role = Role.Switch) { onChange(!checked) }
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = sans(16, 500), color = Palette.ink)
            Text(hint, style = sans(12, lh = 1.35), color = Palette.ink2)
        }
        DzenSwitch(checked, onChange, enabled = enabled)
    }
}

@Composable
private fun TimeRow(label: String, sub: String?, value: String, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = sans(16), color = Palette.ink)
            if (sub != null) Text(sub, style = sans(12), color = Palette.ink2)
        }
        Box(Modifier.clip(RoundedCornerShape(12.dp)).background(Palette.bg).padding(horizontal = 12.dp, vertical = 6.dp)) {
            Text(value, style = serif(20), color = Palette.ink)
        }
    }
}
