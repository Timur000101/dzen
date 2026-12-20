@file:OptIn(ExperimentalMaterial3Api::class)

package app.dzen.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import app.dzen.notify.Notifications
import app.dzen.ui.DzenScaffold
import app.dzen.ui.DzenViewModel
import app.dzen.ui.HintText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class TimeTarget { MORNING, EVENING }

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

    DzenScaffold(
        title = "Настройки",
        onBack = { nav.popBackStack() },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Напоминания", style = MaterialTheme.typography.titleMedium)
                            HintText("Утром — намерение дня, вечером — разбор. Раз в месяц — ритуал ветра.")
                        }
                        Switch(
                            checked = settings.remindersEnabled,
                            onCheckedChange = { on ->
                                vm.updateSettings { it.copy(remindersEnabled = on) }
                                if (on) askPermissionIfNeeded()
                            },
                        )
                    }
                    HorizontalDivider()
                    TimeRow("Утро", settings.morningHour, settings.morningMinute, settings.remindersEnabled) {
                        picking = TimeTarget.MORNING
                    }
                    TimeRow("Вечер", settings.eveningHour, settings.eveningMinute, settings.remindersEnabled) {
                        picking = TimeTarget.EVENING
                    }
                    if (settings.remindersEnabled && !canPost) {
                        HintText("Уведомления запрещены для приложения — напоминания не будут видны.")
                        Button(onClick = { askPermissionIfNeeded() }) { Text("Разрешить уведомления") }
                    }
                    HintText("Напоминания неточные: Android может сдвинуть их на несколько минут ради экономии батареи.")
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Данные", style = MaterialTheme.typography.titleMedium)
                    HintText(
                        "Всё хранится только на этом телефоне: без аккаунтов, без сети. Удаление приложения удаляет данные — " +
                            "время от времени делай экспорт.",
                    )
                    OutlinedButton(onClick = { exportLauncher.launch("dzen-$today.json") }) { Text("Экспорт в JSON") }
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("О приложении", style = MaterialTheme.typography.titleMedium)
                    HintText(
                        "Пять колец Мусаси как система дисциплины — по видео «Как стать настолько дисциплинированным…» " +
                            "(канал «Тихая сила»), с проверкой истории и научной базы.",
                    )
                    TextButton(onClick = { nav.navigate("principles") }) { Text("Принципы, факты и источники") }
                }
            }
        }
    }

    picking?.let { target ->
        val (h, m) = if (target == TimeTarget.MORNING) settings.morningHour to settings.morningMinute
        else settings.eveningHour to settings.eveningMinute
        TimeDialog(
            hour = h,
            minute = m,
            onDismiss = { picking = null },
            onConfirm = { nh, nm ->
                vm.updateSettings {
                    if (target == TimeTarget.MORNING) it.copy(morningHour = nh, morningMinute = nm)
                    else it.copy(eveningHour = nh, eveningMinute = nm)
                }
                picking = null
            },
        )
    }
}

@Composable
private fun TimeRow(label: String, hour: Int, minute: Int, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(
            "%02d:%02d".format(hour, minute),
            style = MaterialTheme.typography.titleMedium,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
        )
    }
}

@Composable
private fun TimeDialog(hour: Int, minute: Int, onDismiss: () -> Unit, onConfirm: (Int, Int) -> Unit) {
    val state = rememberTimePickerState(initialHour = hour, initialMinute = minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = { onConfirm(state.hour, state.minute) }) { Text("Готово") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
        text = { TimePicker(state = state) },
    )
}
