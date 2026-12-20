@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package app.dzen.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import app.dzen.notify.Notifications
import app.dzen.ui.DzenScaffold
import app.dzen.ui.DzenViewModel
import app.dzen.ui.HintText
import app.dzen.ui.TimeDialog
import app.dzen.ui.hhmm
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
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var canPost by remember { mutableStateOf(Notifications.canPost(context)) }
    var picking by remember { mutableStateOf<TimeTarget?>(null) }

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
                snackbar.showSnackbar(if (ok) "Данные экспортированы" else "Не удалось сохранить файл")
            }
        }
    }

    fun askPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !canPost) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    DzenScaffold(title = "Настройки", onBack = { nav.popBackStack() }, snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Column(
            Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SwitchRow(
                        "Напоминания",
                        "Вечерний сброс и еженедельный обзор. Утреннего напоминания нет намеренно: первые 30 минут — без телефона.",
                        settings.remindersEnabled,
                    ) { on ->
                        vm.updateSettings { it.copy(remindersEnabled = on) }
                        if (on) askPermissionIfNeeded()
                    }
                    HorizontalDivider()
                    TimeRow("Вечерний сброс", hhmm(settings.eveningHour, settings.eveningMinute), settings.remindersEnabled) {
                        picking = TimeTarget.EVENING
                    }
                    Text("Еженедельный обзор", style = MaterialTheme.typography.bodyLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        shortDays.forEachIndexed { i, d ->
                            FilterChip(
                                selected = settings.weeklyDay == i + 1,
                                onClick = { vm.updateSettings { it.copy(weeklyDay = i + 1) } },
                                label = { Text(d, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                                enabled = settings.remindersEnabled,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    TimeRow("Время обзора", hhmm(settings.weeklyHour, settings.weeklyMinute), settings.remindersEnabled) {
                        picking = TimeTarget.WEEKLY
                    }
                    HorizontalDivider()
                    SwitchRow(
                        "Перерывы",
                        "Напоминать о запланированных 20-минутных перерывах.",
                        settings.breakReminders,
                        enabled = settings.remindersEnabled,
                    ) { on -> vm.updateSettings { it.copy(breakReminders = on) } }
                    if (settings.remindersEnabled && !canPost) {
                        HintText("Уведомления запрещены для приложения — напоминания и сигнал таймера не будут видны.")
                        Button(onClick = { askPermissionIfNeeded() }) { Text("Разрешить уведомления") }
                    }
                    HintText("Напоминания неточные: Android может сдвинуть их на несколько минут ради экономии батареи. Сигнал таймера — точный.")
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Данные", style = MaterialTheme.typography.titleMedium)
                    HintText(
                        "Всё хранится только на этом телефоне: без аккаунтов, без сети, без кнопок «поделиться». " +
                            "Удаление приложения удаляет данные — время от времени делай экспорт.",
                    )
                    OutlinedButton(onClick = { exportLauncher.launch("dzen-$today.json") }) { Text("Экспорт в JSON") }
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("О приложении", style = MaterialTheme.typography.titleMedium)
                    HintText(
                        "13 привычек из видео «13 японских привычек, чтобы улучшить жизнь» (канал «Проще, чем кажется») — " +
                            "с проверкой японских терминов и научной базы. Подробности и источники — на вкладке «13».",
                    )
                }
            }
        }
    }

    picking?.let { target ->
        val initial = if (target == TimeTarget.EVENING) LocalTime.of(settings.eveningHour, settings.eveningMinute)
        else LocalTime.of(settings.weeklyHour, settings.weeklyMinute)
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

@Composable
private fun SwitchRow(title: String, hint: String, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            HintText(hint)
        }
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}

@Composable
private fun TimeRow(label: String, value: String, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
        )
    }
}
