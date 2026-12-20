@file:OptIn(ExperimentalLayoutApi::class)

package app.dzen.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.dzen.data.Practice
import app.dzen.domain.FloorDay
import app.dzen.domain.FloorSuggestion
import app.dzen.domain.PracticeStats
import app.dzen.domain.Ring
import app.dzen.ui.ConfirmDialog
import app.dzen.ui.DzenScaffold
import app.dzen.ui.DzenViewModel
import app.dzen.ui.HintText
import app.dzen.ui.NumberField
import app.dzen.ui.RingCard
import app.dzen.ui.SectionTitle
import app.dzen.ui.StatRow
import app.dzen.ui.daysText
import app.dzen.ui.formatMinutes
import app.dzen.ui.info
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun WaterScreen(vm: DzenViewModel) {
    val all by vm.allStats.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    var adding by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Practice?>(null) }
    var logFor by remember { mutableStateOf<Practice?>(null) }
    var deleting by remember { mutableStateOf<Practice?>(null) }
    val active = all.filter { !it.practice.archived }
    val archived = all.filter { it.practice.archived }

    DzenScaffold(
        title = "Вода",
        subtitle = "Пол, а не потолок",
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { adding = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Практика") },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { RingCard(Ring.WATER) }
            if (active.isEmpty()) {
                item {
                    HintText(
                        "Добавь первую практику. Спроси себя не «сколько я могу в лучший день», а «какой минимум я приму " +
                            "в свой худший реальный день» — болезнь, завал, дорога. Планка должна быть почти неловко низкой.",
                    )
                }
            }
            items(active, key = { it.practice.id }) { s ->
                PracticeStatsCard(
                    s = s,
                    onEdit = { editing = s.practice },
                    onLog = { logFor = s.practice },
                    onArchive = { vm.updatePractice(s.practice.copy(archived = true)) },
                    onDelete = { deleting = s.practice },
                    onApplyFloor = { to -> vm.updatePractice(s.practice.copy(floorMinutes = to)) },
                )
            }
            if (archived.isNotEmpty()) {
                item { SectionTitle("Архив") }
                items(archived, key = { "a-${it.practice.id}" }) { s ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)) {
                            Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                                Text(s.practice.name, style = MaterialTheme.typography.titleSmall)
                                HintText("${daysText(s.totalDaysMet)} с полом · ${formatMinutes(s.totalMinutes)}")
                            }
                            TextButton(onClick = { vm.updatePractice(s.practice.copy(archived = false)) }) { Text("Вернуть") }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (adding || editing != null) {
        PracticeDialog(
            initial = editing,
            onDismiss = {
                adding = false
                editing = null
            },
            onSave = { name, floor, anchor ->
                val e = editing
                if (e == null) vm.addPractice(name, floor, anchor)
                else vm.updatePractice(e.copy(name = name.trim(), floorMinutes = floor, anchor = anchor.trim()))
                adding = false
                editing = null
            },
        )
    }
    logFor?.let { p ->
        LogMinutesDialog(
            practice = p,
            today = today,
            onDismiss = { logFor = null },
            onSave = { date, minutes ->
                vm.addMinutes(p.id, date, minutes)
                logFor = null
            },
        )
    }
    deleting?.let { p ->
        ConfirmDialog(
            title = "Удалить «${p.name}»?",
            text = "Вся история минут этой практики будет удалена. Чтобы сохранить историю, лучше отправить практику в архив.",
            onConfirm = {
                vm.deletePractice(p)
                deleting = null
            },
            onDismiss = { deleting = null },
        )
    }
}

@Composable
private fun PracticeStatsCard(
    s: PracticeStats,
    onEdit: () -> Unit,
    onLog: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onApplyFloor: (Int) -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val pct = if (s.last28Count == 0) "—" else "${(s.last28Met * 100.0 / s.last28Count).roundToInt()}%"
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row {
                Column(Modifier.weight(1f)) {
                    Text(s.practice.name, style = MaterialTheme.typography.titleMedium)
                    HintText("Пол: ${formatMinutes(s.practice.floorMinutes)}" + if (s.practice.anchor.isNotBlank()) " · ${s.practice.anchor}" else "")
                }
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, contentDescription = "Действия") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Изменить") }, onClick = { menu = false; onEdit() })
                        DropdownMenuItem(text = { Text("Отметить минуты задним числом") }, onClick = { menu = false; onLog() })
                        DropdownMenuItem(text = { Text("В архив") }, onClick = { menu = false; onArchive() })
                        DropdownMenuItem(text = { Text("Удалить") }, onClick = { menu = false; onDelete() })
                    }
                }
            }
            FloorStrip(s.strip)
            HintText("Последние 30 дней. Пропуски — не провал: важно, что ты возвращаешься.")
            StatRow(
                pct to "дней с полом\nза 4 недели",
                "${s.totalDaysMet}" to "всего дней\nс полом",
                formatMinutes(s.totalMinutes) to "всего\nпрактики",
                "${s.returns}" to "возвращений\nпосле пропуска",
            )
            HintText(
                "Сейчас подряд: ${daysText(s.currentRun)} · в среднем ${s.avgMinutesLast14.roundToInt()} мин/день за 2 недели",
            )
            s.suggestion?.let { SuggestionBox(it, s, onApplyFloor) }
        }
    }
}

@Composable
private fun FloorStrip(strip: List<FloorDay?>) {
    val water = Ring.WATER.info.color
    val empty = MaterialTheme.colorScheme.surfaceVariant
    val outline = MaterialTheme.colorScheme.outlineVariant
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        strip.forEach { d ->
            val color = when {
                d == null -> Color.Transparent
                d.met -> water
                d.minutes > 0 -> water.copy(alpha = 0.35f)
                else -> empty
            }
            Box(
                Modifier
                    .weight(1f)
                    .height(18.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
                    .then(if (d == null) Modifier.border(1.dp, outline, RoundedCornerShape(3.dp)) else Modifier),
            )
        }
    }
}

@Composable
private fun SuggestionBox(sug: FloorSuggestion, s: PracticeStats, onApply: (Int) -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Ring.WATER.info.color.copy(alpha = 0.10f))) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            when (sug) {
                is FloorSuggestion.Raise -> {
                    Text(
                        "Две недели пол выполнялся каждый день, а в среднем ты делаешь ${s.avgMinutesLast14.roundToInt()} мин. " +
                            "Можно поднять пол до ${sug.to} мин — но только если выдержишь это и в худший день.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    HintText("Порог — эвристика приложения, а не научная норма. Решение — за тобой.")
                    FilledTonalButton(onClick = { onApply(sug.to) }) { Text("Поднять до ${sug.to} мин") }
                }
                is FloorSuggestion.Lower -> {
                    Text(
                        "Пол выдержан в ${s.last14Met} из ${s.last14Count} последних дней. Это не слабость: планка выше твоего " +
                            "реального «сосуда». Снизь её — и держи без исключений.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    FilledTonalButton(onClick = { onApply(sug.to) }) { Text("Снизить до ${sug.to} мин") }
                }
            }
        }
    }
}

@Composable
private fun PracticeDialog(
    initial: Practice?,
    onDismiss: () -> Unit,
    onSave: (String, Int, String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initial?.name.orEmpty()) }
    var floor by rememberSaveable { mutableStateOf(initial?.floorMinutes?.toString() ?: "") }
    var anchor by rememberSaveable { mutableStateOf(initial?.anchor.orEmpty()) }
    val floorValue = floor.toIntOrNull() ?: 0
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Новая практика" else "Практика") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Что практикуешь") },
                    placeholder = { Text("Код, английский, гитара…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                NumberField(floor, { floor = it }, "Пол, минут в день", Modifier.fillMaxWidth(), placeholder = "например, 15")
                HintText("Какой минимум ты примешь в свой худший реальный день? Планка должна быть почти неловко низкой.")
                OutlinedTextField(
                    value = anchor,
                    onValueChange = { anchor = it },
                    label = { Text("Якорь: после чего и где") },
                    placeholder = { Text("После утреннего кофе, за рабочим столом") },
                    modifier = Modifier.fillMaxWidth(),
                )
                HintText("Привычка закрепляется через связь с постоянным контекстом. Утренние привычки в исследованиях закреплялись лучше.")
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, floorValue, anchor) }, enabled = name.isNotBlank() && floorValue >= 1) {
                Text("Сохранить")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

@Composable
private fun LogMinutesDialog(
    practice: Practice,
    today: LocalDate,
    onDismiss: () -> Unit,
    onSave: (LocalDate, Int) -> Unit,
) {
    var back by rememberSaveable { mutableStateOf(1) }
    var minutes by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(practice.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HintText("Для честного учёта, если забыл отметить вовремя.")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Сегодня", 1 to "Вчера", 2 to "Позавчера").forEach { (d, label) ->
                        FilterChip(selected = back == d, onClick = { back = d }, label = { Text(label) })
                    }
                }
                NumberField(minutes, { minutes = it }, "Минут", Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(today.minusDays(back.toLong()), minutes.toIntOrNull() ?: 0) },
                enabled = (minutes.toIntOrNull() ?: 0) > 0,
            ) { Text("Записать") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}
