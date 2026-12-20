@file:OptIn(ExperimentalMaterial3Api::class)

package app.dzen.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import app.dzen.data.DayLog
import app.dzen.data.HabitOutcome
import app.dzen.domain.Cycle
import app.dzen.domain.CycleStatus
import app.dzen.domain.WeekFacts
import app.dzen.ui.AccentCard
import app.dzen.ui.CheckRow
import app.dzen.ui.ConfirmDialog
import app.dzen.ui.DzenScaffold
import app.dzen.ui.DzenViewModel
import app.dzen.ui.HintText
import app.dzen.ui.Palette
import app.dzen.ui.StatRow
import app.dzen.ui.SyncedField
import app.dzen.ui.TimeDialog
import app.dzen.ui.daysText
import app.dzen.ui.hhmm
import app.dzen.ui.listPadding
import app.dzen.ui.navigateTab
import app.dzen.ui.ruDayLong
import app.dzen.ui.ruDayOfWeekAcc
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun DayScreen(vm: DzenViewModel, nav: NavController) {
    val today by vm.today.collectAsStateWithLifecycle()
    val log by vm.todayLog.collectAsStateWithLifecycle()
    val tomorrow by vm.tomorrowLog.collectAsStateWithLifecycle()
    val cycle by vm.cycle.collectAsStateWithLifecycle()
    val facts by vm.weekFacts.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val weekly by vm.weekly.collectAsStateWithLifecycle()

    DzenScaffold(
        title = "Сегодня",
        subtitle = ruDayLong(today),
        actions = {
            IconButton(onClick = { nav.navigate("settings") }) {
                Icon(Icons.Outlined.Settings, contentDescription = "Настройки")
            }
        },
    ) { padding ->
        val l = log
        val t = tomorrow
        if (l == null || t == null) return@DzenScaffold
        key(today) {
            LazyColumn(contentPadding = listPadding(padding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item { CycleCard(vm, cycle, today, onChoose = { nav.navigateTab("habits") }) }
                item { MorningCard(vm, l, today) }
                item { BreaksCard(vm, l, t, today) }
                item { TwoMinuteCard(vm, l, today, facts) }
                item { EveningCard(vm, l, today) }
                val weekStart = Cycle.weekStart(today).toString()
                val reviewDone = weekly?.any { it.weekStart == weekStart } == true
                if (today.dayOfWeek.value == settings.weeklyDay && !reviewDone) {
                    item {
                        AccentCard("Сегодня — обзор недели", color = Palette.week, badge = "привычка 7") {
                            HintText("По расписанию: ${ruDayOfWeekAcc(settings.weeklyDay)}, ${hhmm(settings.weeklyHour, settings.weeklyMinute)}. 20–30 минут, три вопроса.")
                            TextButton(onClick = { nav.navigateTab("week") }) { Text("Открыть обзор") }
                        }
                    }
                }
                item {
                    HintText(
                        "Меняйся тихо: без объявлений и «дня первого». Привычки скучны снаружи, невидимы для других и накапливаются со временем.",
                        Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

// ---------- Привычка 3: одна за раз ----------

@Composable
private fun CycleCard(vm: DzenViewModel, cycle: CycleStatus?, today: LocalDate, onChoose: () -> Unit) {
    if (cycle == null) {
        AccentCard("Одна привычка за раз", color = Palette.cycle, icon = Icons.Outlined.Spa, badge = "привычка 3") {
            Text("Сейчас привычки цикла нет.", style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(4.dp))
            HintText(
                "Выбери одну и занимайся только ею — ничего нового до конца цикла. " +
                    "Остальные привычки из видео удобно внедрять по одной именно так.",
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = onChoose) { Text("Выбрать привычку") }
        }
        return
    }
    val habit = cycle.habit
    var menu by remember { mutableStateOf(false) }
    var confirmDrop by remember { mutableStateOf(false) }
    var editAnchor by remember { mutableStateOf(false) }
    var srbai by remember { mutableStateOf(false) }

    AccentCard(
        habit.name,
        color = Palette.cycle,
        icon = Icons.Outlined.Spa,
        badge = "день ${minOf(cycle.dayNumber, habit.cycleDays)} из ${habit.cycleDays}",
    ) {
        if (habit.anchor.isNotBlank()) HintText("Якорь: ${habit.anchor}")
        Spacer(Modifier.height(8.dp))
        CycleStrip(cycle.days)
        Spacer(Modifier.height(8.dp))
        StatRow(
            "${cycle.doneDays}" to "дней сделано",
            "${cycle.returns}" to "возвращений\nпосле пропуска",
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (cycle.doneToday) {
                OutlinedButton(onClick = { vm.toggleCheck(habit, today) }) { Text("Сделано сегодня ✓") }
            } else {
                Button(onClick = { vm.toggleCheck(habit, today) }) { Text("Отметить сегодня") }
            }
            Spacer(Modifier.weight(1f))
            Column {
                IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, contentDescription = "Ещё") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    if (!cycle.doneToday && cycle.dayNumber > 1) {
                        DropdownMenuItem(text = { Text("Отметить вчера") }, onClick = {
                            vm.toggleCheck(habit, today.minusDays(1))
                            menu = false
                        })
                    }
                    DropdownMenuItem(text = { Text("Изменить якорь") }, onClick = {
                        editAnchor = true
                        menu = false
                    })
                    DropdownMenuItem(text = { Text("Проверить автоматизм") }, onClick = {
                        srbai = true
                        menu = false
                    })
                    DropdownMenuItem(text = { Text("Прекратить цикл") }, onClick = {
                        confirmDrop = true
                        menu = false
                    })
                }
            }
        }
        if (cycle.missedYesterday && !cycle.doneToday && !cycle.reachedEnd) {
            Spacer(Modifier.height(4.dp))
            HintText("Вчера — пропуск. Это не сброс: один пропуск почти не мешает привычке формироваться. Просто сегодня.")
        }
        if (cycle.reachedEnd) {
            Spacer(Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(Modifier.height(8.dp))
            Text("Цикл пройден: ${daysText(cycle.doneDays)} из ${habit.cycleDays}", fontWeight = FontWeight.SemiBold)
            HintText(
                "Видео говорит о 30 днях, исследования — о медиане около двух месяцев с большим разбросом. " +
                    "Проверь, стало ли автоматически, и реши сам: закрепить или продлить.",
            )
            Spacer(Modifier.height(4.dp))
            OutlinedButton(onClick = { srbai = true }) { Text("Проверить автоматизм (4 вопроса)") }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { vm.closeCycle(habit, HabitOutcome.ADOPTED) }) { Text("Закрепилась") }
                OutlinedButton(onClick = { vm.extendCycle(habit) }) { Text("Ещё 30 дней") }
            }
        }
    }

    if (confirmDrop) {
        ConfirmDialog(
            title = "Прекратить цикл?",
            text = "«${habit.name}» уйдёт в историю как «не подошла». После этого можно начать другую привычку.",
            confirmLabel = "Прекратить",
            onConfirm = {
                vm.closeCycle(habit, HabitOutcome.DROPPED)
                confirmDrop = false
            },
            onDismiss = { confirmDrop = false },
        )
    }
    if (editAnchor) {
        var text by rememberSaveable { mutableStateOf(habit.anchor) }
        AlertDialog(
            onDismissRequest = { editAnchor = false },
            title = { Text("Якорь") },
            text = {
                Column {
                    HintText("После чего ты это делаешь? Одно и то же место и момент дня помогают привычке закрепиться.")
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(text, { text = it }, placeholder = { Text("После утреннего кофе") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.updateHabit(habit.copy(anchor = text.trim()))
                    editAnchor = false
                }) { Text("Сохранить") }
            },
            dismissButton = { TextButton(onClick = { editAnchor = false }) { Text("Отмена") } },
        )
    }
    if (srbai) {
        SrbaiDialog(
            habitName = habit.name,
            onSave = { answers ->
                vm.addAutomaticity(habit, answers)
            },
            onDismiss = { srbai = false },
        )
    }
}

/** Клетки цикла: отмечено / пропущено / впереди. */
@Composable
private fun CycleStrip(days: List<Boolean?>) {
    val done = Palette.cycle
    val missed = MaterialTheme.colorScheme.outlineVariant
    val future = MaterialTheme.colorScheme.surfaceContainerHighest
    val perRow = 15
    val rows = (days.size + perRow - 1) / perRow
    Canvas(
        Modifier
            .fillMaxWidth()
            .height((rows * 18).dp),
    ) {
        val gap = 4.dp.toPx()
        val cell = (size.width - gap * (perRow - 1)) / perRow
        val h = 14.dp.toPx()
        days.forEachIndexed { i, d ->
            val x = (i % perRow) * (cell + gap)
            val y = (i / perRow) * (h + gap)
            val color = when (d) {
                true -> done
                false -> missed
                null -> future
            }
            drawRoundRect(color, Offset(x, y), Size(cell, h), CornerRadius(3.dp.toPx()))
        }
    }
}

private val srbaiItems = listOf(
    "Делаю это автоматически",
    "Делаю, не вспоминая об этом специально",
    "Делаю, не задумываясь",
    "Начинаю делать раньше, чем осознаю это",
)

/** Индекс автоматизма SRBAI (Gardner et al., 2012): 4 утверждения, шкала 1–7. */
@Composable
fun SrbaiDialog(habitName: String, onSave: (List<Int>) -> Unit, onDismiss: () -> Unit) {
    val answers = remember { mutableStateOf(listOf(4, 4, 4, 4)) }
    var saved by remember { mutableIntStateOf(0) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Насколько это автоматически?") },
        text = {
            Column {
                HintText("«$habitName» — это то, что я… (1 — совсем не согласен, 7 — полностью согласен)")
                srbaiItems.forEachIndexed { i, item ->
                    Spacer(Modifier.height(8.dp))
                    Text("$item: ${answers.value[i]}", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = answers.value[i].toFloat(),
                        onValueChange = { v -> answers.value = answers.value.toMutableList().also { it[i] = v.toInt() } },
                        valueRange = 1f..7f,
                        steps = 5,
                    )
                }
                if (saved > 0) {
                    val mean = answers.value.average()
                    Text("Среднее: ${"%.1f".format(mean)} из 7", fontWeight = FontWeight.SemiBold)
                    HintText(
                        if (mean >= 4) {
                            "Выше середины шкалы — поведение становится привычным. Единого порога нет: решаешь ты."
                        } else {
                            "Ниже середины — пока требует усилий. Это нормально: продли цикл, разброс сроков у людей большой."
                        },
                    )
                }
            }
        },
        confirmButton = {
            if (saved == 0) {
                TextButton(onClick = {
                    onSave(answers.value)
                    saved = 1
                }) { Text("Сохранить") }
            } else {
                TextButton(onClick = onDismiss) { Text("Готово") }
            }
        },
        dismissButton = { if (saved == 0) TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

// ---------- Привычка 1: первый час ----------

@Composable
private fun MorningCard(vm: DzenViewModel, log: DayLog, date: LocalDate) {
    AccentCard("Первый час", color = Palette.morning, icon = Icons.Outlined.WbTwilight, badge = "привычка 1") {
        CheckRow(
            "Первые 30 минут — без телефона",
            log.phoneFreeMorning,
            { v -> vm.updateDay(date) { it.copy(phoneFreeMorning = v) } },
        )
        HintText("Три главных дела — не срочные, не чужие, твои. Видео советует писать на бумаге; сюда можно перенести, когда первые полчаса прошли.")
        Spacer(Modifier.height(4.dp))
        PriorityRow(1, log.p1, log.p1Done, { t -> vm.updateDay(date) { it.copy(p1 = t) } }, { d -> vm.updateDay(date) { it.copy(p1Done = d) } })
        PriorityRow(2, log.p2, log.p2Done, { t -> vm.updateDay(date) { it.copy(p2 = t) } }, { d -> vm.updateDay(date) { it.copy(p2Done = d) } })
        PriorityRow(3, log.p3, log.p3Done, { t -> vm.updateDay(date) { it.copy(p3 = t) } }, { d -> vm.updateDay(date) { it.copy(p3Done = d) } })
    }
}

@Composable
private fun PriorityRow(n: Int, text: String, done: Boolean, onText: (String) -> Unit, onDone: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = done, onCheckedChange = onDone, enabled = text.isNotBlank())
        SyncedField(
            initial = text,
            label = "Дело $n",
            onSave = onText,
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
    }
}

// ---------- Привычка 5: отдых раньше работы ----------

private enum class BreakSlot { T1, T2, M1, M2 }

@Composable
private fun BreaksCard(vm: DzenViewModel, log: DayLog, tomorrow: DayLog, today: LocalDate) {
    var picking by remember { mutableStateOf<BreakSlot?>(null) }
    AccentCard("Отдых по плану", color = Palette.rest, icon = Icons.Outlined.Coffee, badge = "привычка 5") {
        HintText("Два перерыва по 20 минут — как встреча, которую нельзя отменить. Прогулка, окно, тишина — не лента.")
        Spacer(Modifier.height(8.dp))
        BreakRow("Сегодня", log.break1, log.break1Done, { picking = BreakSlot.T1 }) { d -> vm.updateDay(today) { it.copy(break1Done = d) } }
        BreakRow("", log.break2, log.break2Done, { picking = BreakSlot.T2 }) { d -> vm.updateDay(today) { it.copy(break2Done = d) } }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Завтра", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(72.dp))
            TimeChip(tomorrow.break1) { picking = BreakSlot.M1 }
            Spacer(Modifier.width(8.dp))
            TimeChip(tomorrow.break2) { picking = BreakSlot.M2 }
        }
    }
    picking?.let { slot ->
        val current = when (slot) {
            BreakSlot.T1 -> log.break1
            BreakSlot.T2 -> log.break2
            BreakSlot.M1 -> tomorrow.break1
            BreakSlot.M2 -> tomorrow.break2
        }
        val initial = runCatching { LocalTime.parse(current) }.getOrNull() ?: LocalTime.of(if (slot == BreakSlot.T1 || slot == BreakSlot.M1) 11 else 15, 0)
        fun set(value: String) {
            when (slot) {
                BreakSlot.T1 -> vm.updateDay(today) { it.copy(break1 = value, break1Done = if (value.isEmpty()) false else it.break1Done) }
                BreakSlot.T2 -> vm.updateDay(today) { it.copy(break2 = value, break2Done = if (value.isEmpty()) false else it.break2Done) }
                BreakSlot.M1 -> vm.updateDay(today.plusDays(1)) { it.copy(break1 = value) }
                BreakSlot.M2 -> vm.updateDay(today.plusDays(1)) { it.copy(break2 = value) }
            }
            picking = null
        }
        TimeDialog(
            title = "Перерыв 20 минут",
            initial = initial,
            onConfirm = { t -> set(hhmm(t.hour, t.minute)) },
            onDismiss = { picking = null },
            onClear = if (current.isNotEmpty()) ({ set("") }) else null,
        )
    }
}

@Composable
private fun BreakRow(label: String, time: String, done: Boolean, onTime: () -> Unit, onDone: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(72.dp))
        TimeChip(time, onTime)
        if (time.isNotEmpty()) {
            Spacer(Modifier.width(8.dp))
            Checkbox(checked = done, onCheckedChange = onDone)
            Text("был", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun TimeChip(time: String, onClick: () -> Unit) {
    AssistChip(
        onClick = onClick,
        label = { Text(time.ifEmpty { "время" }) },
        leadingIcon = { Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(18.dp)) },
    )
}

// ---------- Привычка 10: правило двух минут ----------

@Composable
private fun TwoMinuteCard(vm: DzenViewModel, log: DayLog, date: LocalDate, facts: WeekFacts?) {
    AccentCard("Правило двух минут", color = Palette.system, icon = Icons.Outlined.Bolt, badge = "привычка 10") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${log.twoMinuteCount}", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("сделано сразу", style = MaterialTheme.typography.bodyMedium)
                if (facts != null) HintText("за неделю: ${facts.twoMinute}")
            }
            FilledTonalIconButton(
                onClick = { vm.updateDay(date) { it.copy(twoMinuteCount = (it.twoMinuteCount - 1).coerceAtLeast(0)) } },
                enabled = log.twoMinuteCount > 0,
            ) { Icon(Icons.Filled.Remove, contentDescription = "Минус один") }
            Spacer(Modifier.width(4.dp))
            FilledIconButton(onClick = { vm.updateDay(date) { it.copy(twoMinuteCount = it.twoMinuteCount + 1) } }) {
                Icon(Icons.Filled.Add, contentDescription = "Плюс один")
            }
        }
        HintText("Если дело занимает меньше двух минут — сделай сразу, не записывай и не откладывай. Счётчик — по желанию.")
    }
}

// ---------- Привычка 8: вечерний сброс ----------

@Composable
private fun EveningCard(vm: DzenViewModel, log: DayLog, date: LocalDate) {
    AccentCard("Вечерний сброс", color = Palette.evening, icon = Icons.Outlined.Bedtime, badge = "привычка 8") {
        HintText("15–20 минут. Утро определяется вечером. Конкретный список на завтра помогает быстрее уснуть.")
        CheckRow(
            "Физический сброс",
            log.resetPhysical,
            { v -> vm.updateDay(date) { it.copy(resetPhysical = v) } },
            hint = "посуда, поверхности, одежда на завтра, сумка",
        )
        CheckRow(
            "Выгрузка из головы",
            log.resetDump,
            { v -> vm.updateDay(date) { it.copy(resetDump = v) } },
            hint = "выписать всё из головы, не решая; для дел на завтра — конкретный следующий шаг",
        )
        SyncedField(
            initial = log.dumpText,
            label = "Что в голове",
            placeholder = "Завтра: позвонить в банк до 12. Отчёт — начать с таблицы. Идея для выходных…",
            onSave = { t -> vm.updateDay(date) { it.copy(dumpText = t, resetDump = it.resetDump || t.isNotBlank()) } },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )
        CheckRow(
            "Экраны выключены",
            log.screensOff,
            { v -> vm.updateDay(date) { it.copy(screensOff = v) } },
            hint = "за 30+ минут до сна, телефон не в постели — можно отметить утром",
        )
        Spacer(Modifier.height(8.dp))
        HorizontalDivider()
        Spacer(Modifier.height(8.dp))
        SyncedField(
            initial = log.quietApproval,
            label = "Тихое одобрение",
            placeholder = "Что сегодня было сделано хорошо — для себя",
            onSave = { t -> vm.updateDay(date) { it.copy(quietApproval = t) } },
            modifier = Modifier.fillMaxWidth(),
        )
        HintText("Единственное одобрение, которое имеет значение, — то, что даёшь себе сам, тихо, в конце дня.")
    }
}
