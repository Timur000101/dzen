@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package app.dzen.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import app.dzen.data.Habit
import app.dzen.data.HabitOutcome
import app.dzen.ui.AccentCard
import app.dzen.ui.DzenScaffold
import app.dzen.ui.DzenViewModel
import app.dzen.ui.Habits
import app.dzen.ui.HintText
import app.dzen.ui.SectionTitle
import app.dzen.ui.VideoHabit
import app.dzen.ui.listPadding
import app.dzen.ui.navigateTab
import app.dzen.ui.ruShort
import java.time.LocalDate

@Composable
fun HabitsScreen(vm: DzenViewModel, nav: NavController) {
    val habits by vm.habits.collectAsStateWithLifecycle()
    val checks by vm.checks.collectAsStateWithLifecycle()
    val automaticity by vm.automaticity.collectAsStateWithLifecycle()
    val active by vm.activeHabit.collectAsStateWithLifecycle()
    var starting by remember { mutableStateOf<VideoHabit?>(null) }
    var startingCustom by remember { mutableStateOf(false) }

    DzenScaffold(
        title = "13 привычек",
        subtitle = "Видео, проверка фактов и твой путь",
        actions = {
            IconButton(onClick = { nav.navigate("settings") }) { Icon(Icons.Outlined.Settings, contentDescription = "Настройки") }
        },
    ) { padding ->
        LazyColumn(contentPadding = listPadding(padding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                AccentCard("Как пользоваться", color = MaterialTheme.colorScheme.primary) {
                    Text(Habits.howTo, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    val a = active
                    if (a == null) {
                        FilledTonalButton(onClick = { startingCustom = true }) { Text("Своя привычка на цикл") }
                    } else {
                        HintText("Сейчас в цикле: «${a.name}». Новую можно начать, когда цикл закончится.")
                        TextButton(onClick = { nav.navigateTab("day") }) { Text("К сегодняшнему дню") }
                    }
                }
            }
            val closed = habits.filter { it.closedDate != null }.reversed()
            if (closed.isNotEmpty()) {
                item { SectionTitle("Пройденные циклы") }
                items(closed, key = { "h${it.id}" }) { h ->
                    val done = checks.count { it.habitId == h.id }
                    val score = automaticity.lastOrNull { it.habitId == h.id }?.score()
                    PastCycle(h, done, score)
                }
            }
            item { SectionTitle("Привычки из видео") }
            items(Habits.all, key = { it.n }) { h ->
                HabitCard(h, canStart = active == null, onStart = { starting = h })
            }
            item { SectionTitle("Общая мысль видео") }
            item {
                AccentCard("Меняться тихо", color = MaterialTheme.colorScheme.primary) {
                    Habits.principles.forEach { (title, text) ->
                        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(text, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
            item {
                AccentCard("Чего приложение не утверждает", color = MaterialTheme.colorScheme.error) {
                    HintText("Утверждения из видео, которые не подтверждаются или преувеличены.")
                    Spacer(Modifier.height(6.dp))
                    Habits.myths.forEach { (myth, fact) ->
                        Text("✕ $myth", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(fact, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
            item { SectionTitle("Источники") }
            item { Sources() }
        }
    }

    starting?.let { h ->
        StartCycleDialog(
            initialName = h.starter,
            initialAnchor = h.starterAnchor,
            onStart = { name, anchor, days ->
                vm.startHabit(name, anchor, h.n, days)
                starting = null
                nav.navigateTab("day")
            },
            onDismiss = { starting = null },
        )
    }
    if (startingCustom) {
        StartCycleDialog(
            initialName = "",
            initialAnchor = "",
            onStart = { name, anchor, days ->
                vm.startHabit(name, anchor, 0, days)
                startingCustom = false
                nav.navigateTab("day")
            },
            onDismiss = { startingCustom = false },
        )
    }
}

@Composable
private fun HabitCard(h: VideoHabit, canStart: Boolean, onStart: () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.clickable { open = !open }.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = h.color, modifier = Modifier.size(30.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text("${h.n}", color = MaterialTheme.colorScheme.surface, style = MaterialTheme.typography.labelLarge)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(h.title, style = MaterialTheme.typography.titleMedium)
                    HintText("${h.time} · ${h.where}")
                }
                Icon(if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = null)
            }
            if (open) {
                Spacer(Modifier.height(12.dp))
                Block("Видео говорит", h.video)
                Block("Что делать", h.practice)
                Block("Что говорят исследования", h.evidence, badge = h.verdict.label, badgeColor = h.verdict.color())
                Block("Японский образ: ${h.metaphor}", h.metaphorNote)
                Spacer(Modifier.height(4.dp))
                if (canStart) {
                    FilledTonalButton(onClick = onStart) { Text("Сделать привычкой цикла") }
                } else {
                    HintText("Одна привычка за раз: начать можно, когда текущий цикл закончится.")
                }
            }
        }
    }
}

@Composable
private fun Block(title: String, text: String, badge: String? = null, badgeColor: androidx.compose.ui.graphics.Color? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f, fill = false))
        if (badge != null && badgeColor != null) {
            Spacer(Modifier.width(8.dp))
            Surface(color = badgeColor.copy(alpha = 0.15f), shape = MaterialTheme.shapes.small) {
                Text(badge, color = badgeColor, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
            }
        }
    }
    Text(text, style = MaterialTheme.typography.bodyMedium)
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun PastCycle(h: Habit, doneDays: Int, score: Double?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(h.name, style = MaterialTheme.typography.titleSmall)
            val outcome = when (h.outcome) {
                HabitOutcome.ADOPTED -> "закрепилась"
                HabitOutcome.DROPPED -> "не подошла"
                null -> ""
            }
            val period = "${ruShort(LocalDate.parse(h.startDate))} — ${h.closedDate?.let { ruShort(LocalDate.parse(it)) }.orEmpty()}"
            HintText(listOfNotNull(period, outcome, "$doneDays дн. из ${h.cycleDays}", score?.let { "автоматизм ${"%.1f".format(it)}/7" }).joinToString(" · "))
        }
    }
}

@Composable
private fun StartCycleDialog(
    initialName: String,
    initialAnchor: String,
    onStart: (String, String, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var anchor by rememberSaveable { mutableStateOf(initialAnchor) }
    var days by rememberSaveable { mutableIntStateOf(30) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Привычка цикла") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Что делаю") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    anchor,
                    { anchor = it },
                    label = { Text("Якорь: после чего / где") },
                    placeholder = { Text("После утреннего кофе, за столом") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Длина цикла", style = MaterialTheme.typography.bodyMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30, 60, 90).forEach { d ->
                        FilterChip(selected = days == d, onClick = { days = d }, label = { Text("$d дней") })
                    }
                }
                HintText("Формулируй как действие («делать X»), а не запрет — такие цели выполняются чаще. Якорь — конкретные момент и место.")
                HintText(Habits.cycleLengthNote)
            }
        },
        confirmButton = {
            TextButton(onClick = { onStart(name, anchor, days) }, enabled = name.isNotBlank()) { Text("Начать") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

@Composable
private fun Sources() {
    val uri = LocalUriHandler.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Habits.sources.forEachIndexed { i, (label, url) ->
                if (i > 0) HorizontalDivider()
                Text(
                    label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { runCatching { uri.openUri(url) } }
                        .padding(vertical = 4.dp),
                )
            }
        }
    }
}

