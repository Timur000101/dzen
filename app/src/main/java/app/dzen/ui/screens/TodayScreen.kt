@file:OptIn(ExperimentalLayoutApi::class)

package app.dzen.ui.screens

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import app.dzen.data.DailyReview
import app.dzen.data.FireEntry
import app.dzen.data.TimerState
import app.dzen.domain.Diagnosis
import app.dzen.domain.Discipline
import app.dzen.domain.PracticeStats
import app.dzen.domain.Ring
import app.dzen.ui.DzenScaffold
import app.dzen.ui.DzenViewModel
import app.dzen.ui.HintText
import app.dzen.ui.NumberField
import app.dzen.ui.QuoteCard
import app.dzen.ui.Quotes
import app.dzen.ui.SectionTitle
import app.dzen.ui.formatMinutes
import app.dzen.ui.gapLabel
import app.dzen.ui.info
import app.dzen.ui.navigateTab
import app.dzen.ui.ruDayLong
import app.dzen.ui.ruShort
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun TodayScreen(vm: DzenViewModel, nav: NavController) {
    val today by vm.today.collectAsStateWithLifecycle()
    val stats by vm.stats.collectAsStateWithLifecycle()
    val reviews by vm.reviews.collectAsStateWithLifecycle()
    val fire by vm.fire.collectAsStateWithLifecycle()
    val diagnosis by vm.diagnosis.collectAsStateWithLifecycle()
    val timer by vm.timer.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val todayStr = today.toString()
    val review = reviews.firstOrNull { it.date == todayStr }
    val tasks = remember(fire, todayStr) {
        fire.filter { (!it.done && it.taskDate <= todayStr) || (it.done && it.taskDate == todayStr) }
            .sortedBy { it.taskDate }
    }
    val missed = stats.filter { it.missedYesterday && !it.metToday }

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(timer) {
        while (timer != null) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }

    DzenScaffold(
        title = "Сегодня",
        subtitle = ruDayLong(today),
        actions = {
            IconButton(onClick = { nav.navigate("settings") }) {
                Icon(Icons.Outlined.Settings, contentDescription = "Настройки")
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            diagnosis?.let { d -> item { DiagnosisCard(d) } }
            if (settings.identity.isNotBlank()) {
                item {
                    Text(
                        "Я — ${settings.identity}",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }
            if (missed.isNotEmpty()) {
                item {
                    MissCard(missed) { s ->
                        nav.navigate("fire/new?cause=" + Uri.encode("Пропуск: ${s.practice.name}. Помешало: "))
                    }
                }
            }
            item { IntentionCard(review, onSave = { text, minutes -> vm.saveIntention(text, minutes) }) }

            item { SectionTitle("Практики — пол на сегодня") }
            if (stats.isEmpty()) {
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Пока нет ни одной практики.", style = MaterialTheme.typography.titleSmall)
                            HintText("Начни с одной — и с минимума, который выдержит твой худший реальный день.")
                            TextButton(onClick = { nav.navigateTab("water") }) { Text("Добавить практику") }
                        }
                    }
                }
            }
            items(stats, key = { it.practice.id }) { s ->
                PracticeTodayCard(
                    s = s,
                    timer = timer,
                    now = now,
                    onAdd = { m -> vm.addMinutes(s.practice.id, today, m) },
                    onUndo = { vm.undoLast(s.practice.id) },
                    onStart = { vm.startTimer(s.practice.id) },
                    onStop = {
                        val m = vm.stopTimer()
                        scope.launch {
                            snackbar.showSnackbar(if (m > 0) "Записано: ${formatMinutes(m)}" else "Меньше минуты — не записано")
                        }
                    },
                )
            }

            if (tasks.isNotEmpty()) {
                item { SectionTitle("Планы «если–то» из журнала огня") }
                items(tasks, key = { "fire-${it.id}" }) { t ->
                    FireTaskRow(t, today, onToggle = { done -> vm.setFireDone(t, done) })
                }
            }

            item { EveningCard(review, onOpen = { nav.navigate("review/$todayStr") }) }
            item { QuoteCard(Quotes.forDay(today)) }
        }
    }
}

@Composable
private fun DiagnosisCard(d: Diagnosis) {
    val info = d.ring.info
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = info.color.copy(alpha = 0.12f)),
    ) {
        Row(Modifier.padding(16.dp)) {
            Icon(info.icon, contentDescription = null, tint = info.color, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Сейчас — кольцо ${info.genitive}", style = MaterialTheme.typography.titleMedium)
                Text(d.reason, style = MaterialTheme.typography.bodyMedium)
                Text(d.action, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                HintText("Подсказка по твоим данным, а не диагноз.")
            }
        }
    }
}

@Composable
private fun MissCard(missed: List<PracticeStats>, onAnalyze: (PracticeStats) -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                "Вчера пол не выполнен: " + missed.joinToString { it.practice.name },
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                "Это нормально. Один пропуск почти не влияет на формирование привычки — важно вернуться. " +
                    "Сегодня достаточно минимума, ничего не нужно наверстывать.",
                style = MaterialTheme.typography.bodyMedium,
            )
            TextButton(onClick = { onAnalyze(missed.first()) }) {
                Text("Разобрать: какая ситуация помешала?")
            }
        }
    }
}

@Composable
private fun IntentionCard(review: DailyReview?, onSave: (String, Int) -> Unit) {
    val key = review?.date to review?.intention
    var editing by remember(key) { mutableStateOf(review == null || review.intention.isBlank()) }
    var text by remember(key) { mutableStateOf(review?.intention.orEmpty()) }
    var minutes by remember(key) { mutableStateOf(review?.plannedMinutes?.takeIf { it > 0 }?.toString().orEmpty()) }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Намерение дня", style = MaterialTheme.typography.titleMedium)
            if (editing) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Что я собираюсь сделать сегодня") },
                    modifier = Modifier.fillMaxWidth(),
                )
                NumberField(
                    value = minutes,
                    onValueChange = { minutes = it },
                    label = "Минут практики по плану",
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        onSave(text, minutes.toIntOrNull() ?: 0)
                        editing = false
                    },
                    enabled = text.isNotBlank(),
                ) { Text("Зафиксировать") }
            } else if (review != null) {
                Text(review.intention, style = MaterialTheme.typography.bodyLarge)
                if (review.plannedMinutes > 0) {
                    HintText("План: ${formatMinutes(review.plannedMinutes)}. Вечером сравним с фактом.")
                }
                TextButton(onClick = { editing = true }) { Text("Изменить") }
            }
        }
    }
}

@Composable
private fun PracticeTodayCard(
    s: PracticeStats,
    timer: TimerState?,
    now: Long,
    onAdd: (Int) -> Unit,
    onUndo: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
) {
    val water = Ring.WATER.info.color
    val floor = s.practice.floorMinutes.coerceAtLeast(1)
    val running = timer?.practiceId == s.practice.id
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(s.practice.name, style = MaterialTheme.typography.titleMedium)
                    if (s.practice.anchor.isNotBlank()) HintText(s.practice.anchor)
                }
                if (s.metToday) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = "Пол выполнен", tint = water)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "${formatMinutes(s.todayMinutes)} из ${formatMinutes(floor)}",
                style = MaterialTheme.typography.bodyMedium,
            )
            LinearProgressIndicator(
                progress = { (s.todayMinutes.toFloat() / floor).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                color = water,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
            if (s.metToday) {
                HintText("Пол выполнен — день засчитан. Всё сверху — по желанию, а не обязанность.")
                Spacer(Modifier.height(4.dp))
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (running && timer != null) {
                    Button(onClick = onStop) {
                        Icon(Icons.Filled.Stop, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(elapsedText(now - timer.startedAt))
                    }
                } else {
                    FilledTonalButton(onClick = onStart, enabled = timer == null) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Таймер")
                    }
                }
                OutlinedButton(onClick = { onAdd(5) }) { Text("+5") }
                OutlinedButton(onClick = { onAdd(15) }) { Text("+15") }
                IconButton(onClick = onUndo, enabled = s.todayMinutes > 0) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Отменить последнюю отметку")
                }
            }
        }
    }
}

private fun elapsedText(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

@Composable
fun FireTaskRow(t: FireEntry, today: LocalDate, onToggle: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Checkbox(checked = t.done, onCheckedChange = onToggle)
        Column(Modifier.weight(1f)) {
            Text(ifThen(t), style = MaterialTheme.typography.bodyMedium)
            val date = LocalDate.parse(t.taskDate)
            if (!t.done && date.isBefore(today)) {
                Text(
                    "было запланировано на ${ruShort(date)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}

fun ifThen(t: FireEntry): String =
    if (t.taskWhen.isBlank()) t.taskAction else "Если ${t.taskWhen}, то ${t.taskAction}"

@Composable
private fun EveningCard(review: DailyReview?, onOpen: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Вечерний разбор", style = MaterialTheme.typography.titleMedium)
            if (review?.reviewedAt != null) {
                Text(
                    "План ${formatMinutes(review.plannedMinutes)} · Факт ${formatMinutes(review.actualMinutes)} · " +
                        gapLabel(Discipline.gapMinutes(review)),
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (review.gap.isNotBlank()) {
                    Text("«${review.gap}»", style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic)
                }
                TextButton(onClick = onOpen) { Text("Изменить") }
            } else {
                HintText("Две минуты: план и факт в минутах и одна строка — что конкретно помешало или помогло. Без самобичевания: цель — увидеть точную форму разрыва.")
                Button(onClick = onOpen) { Text("Сделать разбор") }
            }
        }
    }
}
