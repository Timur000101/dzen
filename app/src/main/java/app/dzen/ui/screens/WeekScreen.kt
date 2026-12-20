@file:OptIn(ExperimentalMaterial3Api::class)

package app.dzen.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import app.dzen.data.SessionKind
import app.dzen.data.WeeklyReview
import app.dzen.domain.Cycle
import app.dzen.domain.WeekFacts
import app.dzen.ui.AccentCard
import app.dzen.ui.CheckRow
import app.dzen.ui.DzenScaffold
import app.dzen.ui.DzenViewModel
import app.dzen.ui.HintText
import app.dzen.ui.Palette
import app.dzen.ui.SectionTitle
import app.dzen.ui.formatMinutes
import app.dzen.ui.hhmm
import app.dzen.ui.listPadding
import app.dzen.ui.ruDate
import app.dzen.ui.ruDayOfWeekAcc
import app.dzen.ui.ruShort
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Четыре вопроса привычки 13 — дословно по смыслу из видео. */
val honestyQuestions = listOf(
    "Двигаюсь ли я к тому, что, по своим словам, хочу?",
    "Трачу ли я время на важное — или заполняю часы, чтобы чувствовать себя занятым?",
    "Избегаю ли я того, что нужно встретить?",
    "Есть ли паттерн, которого я делаю вид, что не существует?",
)

@Composable
fun WeekScreen(vm: DzenViewModel, nav: NavController) {
    val today by vm.today.collectAsStateWithLifecycle()
    val weekly by vm.weekly.collectAsStateWithLifecycle()
    val facts by vm.weekFacts.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val weekStart = Cycle.weekStart(today)
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    DzenScaffold(
        title = "Неделя",
        subtitle = "${ruDate(weekStart)} — ${ruDate(weekStart.plusDays(6))}",
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val all = weekly ?: return@DzenScaffold
        val existing = all.firstOrNull { it.weekStart == weekStart.toString() }
        val past = all.filter { it.weekStart != weekStart.toString() }
        LazyColumn(contentPadding = listPadding(padding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                AccentCard("Еженедельный обзор", color = Palette.week, icon = Icons.Outlined.CalendarMonth, badge = "привычка 7") {
                    Text(
                        "Каждую неделю в одно время: ${ruDayOfWeekAcc(settings.weeklyDay)}, ${hhmm(settings.weeklyHour, settings.weeklyMinute)}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    HintText("20–30 минут, три вопроса, без таблиц. Ограничение по времени важно: цель — следующий шаг, а не самокопание.")
                    Spacer(Modifier.height(4.dp))
                    val year = today.year
                    HintText("Обзоров в $year: ${Cycle.reviewsInYear(all, year)} — каждый из них маленькая корректировка курса.")
                    androidx.compose.material3.TextButton(onClick = { nav.navigate("settings") }) { Text("Настройки") }
                }
            }
            facts?.let { f -> item { FactsCard(f) } }
            item {
                key(weekStart) {
                    ReviewForm(
                        weekStart = weekStart,
                        existing = existing,
                        onSave = { r ->
                            vm.saveWeekly(r)
                            scope.launch { snackbar.showSnackbar("Обзор сохранён") }
                        },
                    )
                }
            }
            if (past.isNotEmpty()) {
                item { SectionTitle("Прошлые обзоры") }
                items(past, key = { it.weekStart }) { PastReview(it) }
            }
        }
    }
}

@Composable
private fun key(k: Any, content: @Composable () -> Unit) = androidx.compose.runtime.key(k) { content() }

@Composable
private fun FactsCard(f: WeekFacts) {
    AccentCard("Факты недели", color = MaterialTheme.colorScheme.outline, icon = Icons.Outlined.Insights, badge = "дней: ${f.daysElapsed}") {
        HintText("Чтобы обзор опирался на записи, а не на ощущения.")
        Spacer(Modifier.height(6.dp))
        FactLine("Утро без телефона", "${f.phoneFreeMornings} из ${f.daysElapsed}")
        FactLine("Три дела записаны", "${f.prioritiesSet} из ${f.daysElapsed}")
        FactLine("Привычка цикла", "${f.cycleDays} из ${f.daysElapsed}")
        FactLine("Перерывы по плану", "${f.breaksTaken}")
        FactLine("Двухминутки", "${f.twoMinute}")
        FactLine("Вечерний сброс", "${f.eveningResets} из ${f.daysElapsed}")
        FactLine("Экраны выключены до сна", "${f.screensOff} из ${f.daysElapsed}")
        SessionKind.entries.forEach { k ->
            val m = f.minutes[k] ?: 0
            if (m > 0) FactLine(k.title, formatMinutes(m))
        }
        if (f.envChanges > 0) FactLine("Изменения среды", "${f.envChanges}")
    }
}

@Composable
private fun FactLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ReviewForm(weekStart: LocalDate, existing: WeeklyReview?, onSave: (WeeklyReview) -> Unit) {
    var worked by rememberSaveable { mutableStateOf(existing?.worked.orEmpty()) }
    var didnt by rememberSaveable { mutableStateOf(existing?.didnt.orEmpty()) }
    var adjust by rememberSaveable { mutableStateOf(existing?.adjust.orEmpty()) }
    var honesty by rememberSaveable { mutableIntStateOf(existing?.honestyIndex ?: -1) }
    var honestyNote by rememberSaveable { mutableStateOf(existing?.honestyNote.orEmpty()) }
    var walk by rememberSaveable { mutableStateOf(existing?.soloWalk ?: false) }

    AccentCard("Три вопроса", color = Palette.week, badge = if (existing != null) "сохранён" else null) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(worked, { worked = it }, label = { Text("Что сработало") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(didnt, { didnt = it }, label = { Text("Что не сработало") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(adjust, { adjust = it }, label = { Text("Что скорректирую") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        }
    }
    Spacer(Modifier.height(12.dp))
    AccentCard("Честность в тишине", color = Palette.silence, icon = Icons.Outlined.Visibility, badge = "привычка 13") {
        HintText("Выбери один вопрос и посиди с ним в тишине, не торопясь с ответом. Это не дневник: записывать не обязательно. Думай конкретно — «что именно происходит и какой следующий шаг», а не бесконечное «почему».")
        Spacer(Modifier.height(4.dp))
        honestyQuestions.forEachIndexed { i, q ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .selectable(selected = honesty == i, role = Role.RadioButton, onClick = { honesty = if (honesty == i) -1 else i })
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = honesty == i, onClick = null)
                Text(q, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 8.dp))
            }
        }
        if (honesty >= 0) {
            OutlinedTextField(
                honestyNote,
                { honestyNote = it },
                label = { Text("Если хочется — одна строка") },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    Spacer(Modifier.height(12.dp))
    AccentCard("Одиночество", color = Palette.silence, badge = "привычка 12") {
        CheckRow(
            "Была прогулка в одиночестве",
            walk,
            { walk = it },
            hint = "без наушников и телефона — пример из видео: раз в неделю, около двух часов",
        )
    }
    Spacer(Modifier.height(12.dp))
    Button(
        onClick = {
            onSave(
                WeeklyReview(
                    weekStart = weekStart.toString(),
                    worked = worked.trim(),
                    didnt = didnt.trim(),
                    adjust = adjust.trim(),
                    honestyIndex = honesty,
                    honestyNote = if (honesty >= 0) honestyNote.trim() else "",
                    soloWalk = walk,
                    createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                ),
            )
        },
        modifier = Modifier.fillMaxWidth(),
    ) { Text(if (existing != null) "Обновить обзор" else "Сохранить обзор") }
}

@Composable
private fun PastReview(r: WeeklyReview) {
    var open by remember { mutableStateOf(false) }
    val start = LocalDate.parse(r.weekStart)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { open = !open },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("${ruShort(start)} — ${ruShort(start.plusDays(6))}", style = MaterialTheme.typography.titleSmall)
            if (r.adjust.isNotBlank()) Text("Корректировка: ${r.adjust}", style = MaterialTheme.typography.bodyMedium, maxLines = if (open) Int.MAX_VALUE else 2)
            if (open) {
                if (r.worked.isNotBlank()) Text("Сработало: ${r.worked}", style = MaterialTheme.typography.bodyMedium)
                if (r.didnt.isNotBlank()) Text("Не сработало: ${r.didnt}", style = MaterialTheme.typography.bodyMedium)
                if (r.honestyIndex in honestyQuestions.indices) {
                    HintText("Вопрос: ${honestyQuestions[r.honestyIndex]}")
                    if (r.honestyNote.isNotBlank()) Text(r.honestyNote, style = MaterialTheme.typography.bodyMedium)
                }
                if (r.soloWalk) HintText("Была прогулка в одиночестве")
            }
        }
    }
}
