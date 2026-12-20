@file:OptIn(ExperimentalLayoutApi::class)

package app.dzen.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import app.dzen.data.Feeling
import app.dzen.data.FireEntry
import app.dzen.domain.Ring
import app.dzen.ui.ConfirmDialog
import app.dzen.ui.DzenScaffold
import app.dzen.ui.DzenViewModel
import app.dzen.ui.HintText
import app.dzen.ui.RingCard
import app.dzen.ui.SectionTitle
import app.dzen.ui.info
import app.dzen.ui.ruShort
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun FireScreen(vm: DzenViewModel, nav: NavController) {
    val today by vm.today.collectAsStateWithLifecycle()
    val fire by vm.fire.collectAsStateWithLifecycle()
    var deleting by remember { mutableStateOf<FireEntry?>(null) }
    val open = fire.filter { !it.done }.sortedBy { it.taskDate }

    DzenScaffold(
        title = "Огонь",
        subtitle = "Назвать и направить",
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { nav.navigate("fire/new") },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Записать") },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { RingCard(Ring.FIRE) }
            if (open.isNotEmpty()) {
                item { SectionTitle("Открытые планы «если–то»") }
                items(open, key = { "o-${it.id}" }) { t ->
                    FireTaskRow(t, today, onToggle = { done -> vm.setFireDone(t, done) })
                }
            }
            item { SectionTitle("Журнал") }
            if (fire.isEmpty()) {
                item {
                    HintText(
                        "Когда приходят раздражение, злость, зависть или стыд — не гаси и не выплёскивай. " +
                            "Запиши, что конкретно случилось, и преврати это в один план на завтра.",
                    )
                }
            }
            items(fire, key = { it.id }) { e ->
                FireEntryCard(e, onToggle = { vm.setFireDone(e, it) }, onDelete = { deleting = e })
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    deleting?.let { e ->
        ConfirmDialog(
            title = "Удалить запись?",
            text = "Запись от ${ruShort(LocalDate.parse(e.date))} будет удалена.",
            onConfirm = {
                vm.deleteFire(e)
                deleting = null
            },
            onDismiss = { deleting = null },
        )
    }
}

@Composable
private fun FireEntryCard(e: FireEntry, onToggle: (Boolean) -> Unit, onDelete: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${ruShort(LocalDate.parse(e.date))} · ${e.feeling.title} · ${e.intensity}/10",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDelete) { Icon(Icons.Outlined.Delete, contentDescription = "Удалить") }
            }
            Column(Modifier.padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Labeled("Что случилось", e.cause)
                Labeled("На что указывает", e.weakness)
                if (e.approach.isNotBlank()) Labeled("Меняю в подходе", e.approach)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = e.done, onCheckedChange = onToggle)
                Text(
                    ifThen(e) + " (${ruShort(LocalDate.parse(e.taskDate))})",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(end = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun Labeled(label: String, text: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun FireEditScreen(vm: DzenViewModel, initialCause: String, onBack: () -> Unit) {
    val today by vm.today.collectAsStateWithLifecycle()
    val fire by vm.fire.collectAsStateWithLifecycle()
    var feeling by rememberSaveable { mutableStateOf(if (initialCause.isNotBlank()) Feeling.DISAPPOINTMENT else Feeling.IRRITATION) }
    var intensity by rememberSaveable { mutableFloatStateOf(5f) }
    var cause by rememberSaveable { mutableStateOf(initialCause) }
    var weakness by rememberSaveable { mutableStateOf("") }
    var taskWhen by rememberSaveable { mutableStateOf("") }
    var taskAction by rememberSaveable { mutableStateOf("") }
    var approach by rememberSaveable { mutableStateOf("") }
    var forTomorrow by rememberSaveable { mutableStateOf(true) }

    val taskDate = if (forTomorrow) today.plusDays(1) else today
    val alreadyPlanned = fire.count { !it.done && it.taskDate == taskDate.toString() }
    val valid = cause.isNotBlank() && weakness.isNotBlank() && taskWhen.isNotBlank() && taskAction.isNotBlank()

    DzenScaffold(title = "Запись огня", onBack = onBack) { padding ->
        Column(
            Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("1. Назови чувство", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Feeling.entries.forEach { f ->
                    FilterChip(selected = feeling == f, onClick = { feeling = f }, label = { Text(f.title) })
                }
            }
            Text("Сила: ${intensity.roundToInt()} из 10", style = MaterialTheme.typography.bodyMedium)
            Slider(value = intensity, onValueChange = { intensity = it }, valueRange = 1f..10f, steps = 8)
            BreathingCard()

            Text("2. Что конкретно случилось?", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = cause,
                onValueChange = { cause = it },
                label = { Text("Момент, действие, обстоятельства") },
                placeholder = { Text("Поспешил со входом в приём, и техника развалилась") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            Text("3. На какую конкретную слабость это указывает?", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = weakness,
                onValueChange = { weakness = it },
                label = {
                    Text(if (feeling == Feeling.ENVY) "Что он делает такого, чего пока не делаешь ты?" else "Навык, привычка или условие")
                },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            if (feeling == Feeling.ENVY) {
                HintText(
                    "Зависть помогает, только когда разрыв кажется преодолимым. Смотри не на результат человека, " +
                        "а на один его приём, который ты можешь повторить.",
                )
            }

            Text("4. Один план «если–то»", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = forTomorrow, onClick = { forTomorrow = true }, label = { Text("На завтра") })
                FilterChip(selected = !forTomorrow, onClick = { forTomorrow = false }, label = { Text("На сегодня") })
            }
            OutlinedTextField(
                value = taskWhen,
                onValueChange = { taskWhen = it },
                label = { Text("Если… (ситуация, время, место)") },
                placeholder = { Text("в 7:30 сяду за рабочий стол") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = taskAction,
                onValueChange = { taskAction = it },
                label = { Text("…то (одно конкретное действие)") },
                placeholder = { Text("15 минут отрабатываю вход отдельно, на половинной скорости") },
                modifier = Modifier.fillMaxWidth(),
            )
            if (taskWhen.isNotBlank() && taskAction.isNotBlank()) {
                Card(colors = CardDefaults.cardColors(containerColor = Ring.FIRE.info.color.copy(alpha = 0.10f))) {
                    Text(
                        "Если ${taskWhen.trim()}, то ${taskAction.trim()}.",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
            if (alreadyPlanned > 0) {
                Text(
                    "На этот день уже есть план из журнала огня. Одна точная задача лучше нескольких размытых.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            OutlinedTextField(
                value = approach,
                onValueChange = { approach = it },
                label = { Text("Что меняю в подходе — не сроки (по желанию)") },
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    vm.saveFire(
                        FireEntry(
                            date = today.toString(),
                            feeling = feeling,
                            intensity = intensity.roundToInt(),
                            cause = cause.trim(),
                            weakness = weakness.trim(),
                            taskWhen = taskWhen.trim(),
                            taskAction = taskAction.trim(),
                            approach = approach.trim(),
                            taskDate = taskDate.toString(),
                            createdAt = System.currentTimeMillis(),
                        ),
                    )
                    onBack()
                },
                enabled = valid,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Сохранить") }
            if (!valid) HintText("Нужны причина, слабость и обе части плана.")
        }
    }
}

/** Необязательная минута медленного дыхания: вдох 4 с, выдох 6 с. */
@Composable
private fun BreathingCard() {
    var running by remember { mutableStateOf(false) }
    var inhale by remember { mutableStateOf(true) }
    var secondsLeft by remember { mutableIntStateOf(60) }
    val scale = remember { Animatable(0.5f) }
    val color = Ring.FIRE.info.color

    LaunchedEffect(running) {
        scale.snapTo(0.5f)
        if (!running) return@LaunchedEffect
        val start = System.currentTimeMillis()
        launch {
            while (true) {
                val left = 60 - ((System.currentTimeMillis() - start) / 1000).toInt()
                secondsLeft = left.coerceAtLeast(0)
                if (left <= 0) break
                delay(250)
            }
        }
        while (System.currentTimeMillis() - start < 60_000) {
            inhale = true
            scale.animateTo(1f, tween(4000, easing = FastOutSlowInEasing))
            inhale = false
            scale.animateTo(0.5f, tween(6000, easing = FastOutSlowInEasing))
        }
        running = false
    }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(
            Modifier.fillMaxWidth().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("Минута дыхания — по желанию", style = MaterialTheme.typography.titleSmall)
            if (running) {
                Box(Modifier.size(120.dp), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .size(120.dp)
                            .graphicsLayer {
                                scaleX = scale.value
                                scaleY = scale.value
                            }
                            .clip(CircleShape)
                            .background(color.copy(alpha = 0.25f)),
                    )
                    Text(if (inhale) "Вдох" else "Выдох", style = MaterialTheme.typography.titleMedium)
                }
                Text("$secondsLeft с", style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = { running = false }) { Text("Остановить") }
            } else {
                HintText("Успокаивающие практики снижают гнев, а «выпускание пара» — нет. Потом проще писать конкретно.")
                OutlinedButton(onClick = { running = true }) { Text("Начать") }
            }
        }
    }
}
