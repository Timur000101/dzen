package app.dzen.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import app.dzen.data.AutomaticityCheck
import app.dzen.data.Practice
import app.dzen.data.WindEntry
import app.dzen.domain.LongTerm
import app.dzen.domain.PracticeStats
import app.dzen.domain.Ring
import app.dzen.ui.ConfirmDialog
import app.dzen.ui.DzenScaffold
import app.dzen.ui.DzenViewModel
import app.dzen.ui.HintText
import app.dzen.ui.RingCard
import app.dzen.ui.SectionTitle
import app.dzen.ui.StatRow
import app.dzen.ui.formatMinutes
import app.dzen.ui.info
import app.dzen.ui.ruMonth
import app.dzen.ui.ruShort
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

@Composable
fun PathScreen(vm: DzenViewModel, nav: NavController) {
    val today by vm.today.collectAsStateWithLifecycle()
    val wind by vm.wind.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val stats by vm.stats.collectAsStateWithLifecycle()
    val checks by vm.checks.collectAsStateWithLifecycle()
    val longTerm by vm.longTerm.collectAsStateWithLifecycle()
    val relapse by vm.windRelapse.collectAsStateWithLifecycle()
    var checkFor by remember { mutableStateOf<Practice?>(null) }
    var deleting by remember { mutableStateOf<WindEntry?>(null) }
    val month = YearMonth.from(today)
    val monthDone = wind.any { it.month == month.toString() }

    DzenScaffold(
        title = "Путь",
        subtitle = "Ветер · Пустота",
        actions = {
            IconButton(onClick = { nav.navigate("principles") }) {
                Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = "Принципы и источники")
            }
            IconButton(onClick = { nav.navigate("settings") }) {
                Icon(Icons.Outlined.Settings, contentDescription = "Настройки")
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // ---- Ветер ----
            item { RingCard(Ring.WIND) }
            if (relapse) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                        Text(
                            "Учёт затих после хорошего периода. Так бывает почти у всех: ощущение прогресса «разрешает» расслабиться. " +
                                "Срыв — не рецидив. Сегодня — только пол и короткий вечерний разбор.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Ритуал ветра — ${ruMonth(month)}", style = MaterialTheme.typography.titleMedium)
                        if (monthDone) {
                            HintText("В этом месяце ритуал сделан. Учёт не бросай — особенно когда кажется, что он больше не нужен.")
                            OutlinedButton(onClick = { nav.navigate("wind/new") }) { Text("Добавить ещё") }
                        } else {
                            HintText(
                                "Образец на 1–2 шага впереди в твоём деле, один его приём, который можно повторить, " +
                                    "и обратная связь о работе — не о тебе.",
                            )
                            Button(onClick = { nav.navigate("wind/new") }) { Text("Провести ритуал") }
                        }
                    }
                }
            }
            items(wind, key = { it.id }) { w -> WindCard(w, onDelete = { deleting = w }) }

            // ---- Пустота ----
            item { RingCard(Ring.VOID, Modifier.padding(top = 12.dp)) }
            item { IdentityCard(settings.identity, onSave = vm::setIdentity) }
            item { AutomaticityCard(stats, checks, today, onCheck = { checkFor = it }) }

            // ---- Тень ----
            longTerm?.let { lt -> item { ShadowCard(lt) } }
            item {
                TextButton(onClick = { nav.navigate("principles") }) {
                    Text("Принципы, факты и источники")
                }
            }
        }
    }

    checkFor?.let { p ->
        SrbaiDialog(
            practice = p,
            onDismiss = { checkFor = null },
            onSave = { answers ->
                vm.addCheck(p.id, answers)
                checkFor = null
            },
        )
    }
    deleting?.let { w ->
        ConfirmDialog(
            title = "Удалить запись ритуала?",
            text = "Запись «${w.model}» будет удалена.",
            onConfirm = {
                vm.deleteWind(w)
                deleting = null
            },
            onDismiss = { deleting = null },
        )
    }
}

@Composable
private fun WindCard(w: WindEntry, onDelete: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${ruMonth(YearMonth.parse(w.month))} · ${w.model}",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDelete) { Icon(Icons.Outlined.Delete, contentDescription = "Удалить") }
            }
            Column(Modifier.padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                WindLine("Приём, который можно повторить", w.whatTheyDo)
                WindLine("Какой пробел это показывает", w.gapRevealed)
                WindLine("Обратная связь", w.feedback)
                WindLine("Чего избегал", w.avoided)
                WindLine("Следующий уровень работы", w.nextLevel)
            }
        }
    }
}

@Composable
private fun WindLine(label: String, text: String) {
    if (text.isBlank()) return
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun IdentityCard(identity: String, onSave: (String) -> Unit) {
    var editing by remember(identity) { mutableStateOf(identity.isBlank()) }
    var text by remember(identity) { mutableStateOf(identity) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Кто я в этой практике", style = MaterialTheme.typography.titleMedium)
            if (editing) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Я — …") },
                    placeholder = { Text("тот, кто каждое утро пишет код, даже когда не хочется") },
                    modifier = Modifier.fillMaxWidth(),
                )
                HintText("Когда действие «про меня», трудность ощущается как знак важности, а не как «это не для меня». Это помогает, но не заменяет пол и учёт.")
                FilledTonalButton(onClick = { onSave(text); editing = false }, enabled = text.isNotBlank()) { Text("Сохранить") }
            } else {
                Text(
                    "Я — $identity",
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                )
                TextButton(onClick = { editing = true }) { Text("Изменить") }
            }
        }
    }
}

@Composable
private fun AutomaticityCard(
    stats: List<PracticeStats>,
    checks: List<AutomaticityCheck>,
    today: LocalDate,
    onCheck: (Practice) -> Unit,
) {
    val month = YearMonth.from(today).toString()
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Автоматизм привычки", style = MaterialTheme.typography.titleMedium)
            HintText(
                "Нет «21 дня» и нет «66 дней». В исследованиях привычка закреплялась от нескольких недель до 5+ месяцев " +
                    "(медиана около двух месяцев) — у всех по-разному. Раз в месяц ответь на 4 вопроса и смотри, как " +
                    "действие становится автоматичнее.",
            )
            if (stats.isEmpty()) HintText("Появится, когда добавишь практику.")
            stats.forEach { s ->
                val own = checks.filter { it.practiceId == s.practice.id }.sortedBy { it.date }
                val first = own.firstOrNull()
                val last = own.lastOrNull()
                val doneThisMonth = last?.date?.startsWith(month) == true
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(s.practice.name, style = MaterialTheme.typography.titleSmall)
                        val text = when {
                            last == null -> "Ещё не проверял"
                            first == null || first.id == last.id -> "%.1f из 7 · %s".format(last.score(), ruShort(LocalDate.parse(last.date)))
                            else -> "%.1f → %.1f из 7 · с %s".format(first.score(), last.score(), ruShort(LocalDate.parse(first.date)))
                        }
                        HintText(text)
                    }
                    if (doneThisMonth) {
                        TextButton(onClick = { onCheck(s.practice) }) { Text("Ещё раз") }
                    } else {
                        FilledTonalButton(onClick = { onCheck(s.practice) }) { Text("Проверить") }
                    }
                }
            }
        }
    }
}

private val srbaiItems = listOf(
    "делаю автоматически",
    "делаю, не вспоминая об этом специально",
    "делаю, не задумываясь",
    "начинаю делать раньше, чем осознаю это",
)

@Composable
private fun SrbaiDialog(practice: Practice, onDismiss: () -> Unit, onSave: (List<Int>) -> Unit) {
    val answers = remember { mutableStateListOf(4f, 4f, 4f, 4f) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("«${practice.name}» — это то, что я…") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                HintText("1 — совсем не согласен, 7 — полностью согласен. Опросник SRBAI (Gardner et al., 2012).")
                srbaiItems.forEachIndexed { i, label ->
                    Text("…$label: ${answers[i].roundToInt()}", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = answers[i],
                        onValueChange = { answers[i] = it },
                        valueRange = 1f..7f,
                        steps = 5,
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(answers.map { it.roundToInt() }) }) { Text("Сохранить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

@Composable
private fun ShadowCard(lt: LongTerm) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Осадок", style = MaterialTheme.typography.titleMedium)
            HintText(
                "В видео это «шестое кольцо Тени». У Мусаси его нет: это авторская идея канала, и видео это признаёт. " +
                    "Здесь просто то, что накопилось за всё время.",
            )
            StatRow(
                "${lt.daysPractised}" to "дней\nпрактики",
                formatMinutes(lt.totalMinutes) to "всего\nвремени",
                "${lt.returns}" to "возвращений\nпосле пропуска",
            )
            StatRow(
                "${lt.reviewsDone}" to "вечерних\nразборов",
                "${lt.fireDone}/${lt.fireTotal}" to "планов огня\nвыполнено",
                "${lt.windMonths}" to "месяцев\nс ритуалом",
            )
            if (lt.firstGapAvg != null && lt.recentGapAvg != null) {
                Text(
                    "Средний разрыв план/факт: было ${lt.firstGapAvg.roundToInt()} мин → сейчас ${lt.recentGapAvg.roundToInt()} мин",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (lt.firstMinutesAvg != null && lt.recentMinutesAvg != null) {
                Text(
                    "Практики в день: первые 30 дней ${lt.firstMinutesAvg.roundToInt()} мин → последние 30 дней ${lt.recentMinutesAvg.roundToInt()} мин",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
fun WindEditScreen(vm: DzenViewModel, onBack: () -> Unit) {
    val today by vm.today.collectAsStateWithLifecycle()
    var model by rememberSaveable { mutableStateOf("") }
    var whatTheyDo by rememberSaveable { mutableStateOf("") }
    var gapRevealed by rememberSaveable { mutableStateOf("") }
    var feedback by rememberSaveable { mutableStateOf("") }
    var avoided by rememberSaveable { mutableStateOf("") }
    var nextLevel by rememberSaveable { mutableStateOf("") }
    val valid = model.isNotBlank() && whatTheyDo.isNotBlank() && nextLevel.isNotBlank()

    DzenScaffold(title = "Ритуал ветра", subtitle = ruMonth(YearMonth.from(today)), onBack = onBack) { padding ->
        Column(
            Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HintText(
                "В видео совет звучит как «найди того, рядом с кем ты новичок». Исследования осторожнее: сравнение " +
                    "вдохновляет, когда разрыв кажется преодолимым, а с недосягаемым образцом чаще бьёт по самооценке. " +
                    "Поэтому — человек на 1–2 шага впереди в твоём деле.",
            )
            OutlinedTextField(
                value = model,
                onValueChange = { model = it },
                label = { Text("Образец: кто на 1–2 шага впереди?") },
                placeholder = { Text("Человек, автор, команда, чья практика сильнее твоей") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = whatTheyDo,
                onValueChange = { whatTheyDo = it },
                label = { Text("Один его приём, который можно повторить") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = gapRevealed,
                onValueChange = { gapRevealed = it },
                label = { Text("Какой пробел это показывает у тебя") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = feedback,
                onValueChange = { feedback = it },
                label = { Text("Обратная связь: у кого спросил и что услышал") },
                placeholder = { Text("Спроси о задаче: «Что в этой работе ты сделал бы иначе?»") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            HintText("Обратная связь помогает, когда она о задаче. Когда она смещается на личность («ты такой»), она чаще вредит.")
            OutlinedTextField(
                value = avoided,
                onValueChange = { avoided = it },
                label = { Text("Чего ты избегал (текст, навык, разговор) — по желанию") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = nextLevel,
                onValueChange = { nextLevel = it },
                label = { Text("Следующий уровень работы на месяц") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    vm.saveWind(
                        WindEntry(
                            month = YearMonth.from(today).toString(),
                            model = model.trim(),
                            whatTheyDo = whatTheyDo.trim(),
                            gapRevealed = gapRevealed.trim(),
                            feedback = feedback.trim(),
                            avoided = avoided.trim(),
                            nextLevel = nextLevel.trim(),
                            createdAt = System.currentTimeMillis(),
                        ),
                    )
                    onBack()
                },
                enabled = valid,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Сохранить") }
            if (!valid) HintText("Нужны образец, приём и следующий уровень работы.")
        }
    }
}
