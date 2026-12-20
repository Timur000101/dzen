package app.dzen.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.dzen.data.TimeCategory
import app.dzen.ui.DzenScaffold
import app.dzen.ui.DzenViewModel
import app.dzen.ui.HintText
import app.dzen.ui.NumberField
import app.dzen.ui.ReviewForm
import app.dzen.ui.formatMinutes
import app.dzen.ui.gapLabel
import app.dzen.ui.ruDayLong
import java.time.LocalDate

@Composable
fun ReviewScreen(vm: DzenViewModel, date: LocalDate, onBack: () -> Unit) {
    val hours by vm.hours.collectAsStateWithLifecycle()

    var loaded by rememberSaveable { mutableStateOf(false) }
    var intention by rememberSaveable { mutableStateOf("") }
    var planned by rememberSaveable { mutableStateOf("") }
    var actualText by rememberSaveable { mutableStateOf("") }
    var actual by rememberSaveable { mutableStateOf("") }
    var gap by rememberSaveable { mutableStateOf("") }
    var logged by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(date) {
        if (!loaded) {
            val f = vm.loadReviewForm(date)
            intention = f.intention
            planned = f.planned
            actualText = f.actualText
            actual = f.actual
            gap = f.gap
            logged = f.loggedMinutes
            loaded = true
        }
    }

    val dayHours = remember(hours, date) {
        hours.filter { it.date == date.toString() }.groupingBy { it.category }.eachCount()
    }

    DzenScaffold(title = "Вечерний разбор", subtitle = ruDayLong(date), onBack = onBack) { padding ->
        if (!loaded) {
            Column(Modifier.padding(padding).fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(Modifier.padding(32.dp))
            }
            return@DzenScaffold
        }
        val p = planned.toIntOrNull() ?: 0
        val a = actual.toIntOrNull() ?: 0
        Column(
            Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HintText("Не для наказания, а чтобы увидеть точную форму разрыва. Разрыв, который видишь ясно, можно закрыть.")

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NumberField(planned, { planned = it }, "План, мин", Modifier.weight(1f))
                NumberField(actual, { actual = it }, "Факт, мин", Modifier.weight(1f))
            }
            if (logged > 0 && actual != logged.toString()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HintText("По таймеру и отметкам: ${formatMinutes(logged)}", Modifier.weight(1f))
                    TextButton(onClick = { actual = logged.toString() }) { Text("Подставить") }
                }
            }
            if (p > 0 || a > 0) {
                Text(
                    gapLabel(p - a).replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            OutlinedTextField(
                value = gap,
                onValueChange = { gap = it },
                label = { Text("Разрыв: что конкретно помешало или помогло?") },
                placeholder = { Text("Когда именно и на что ушло время — без оправданий и без самобичевания") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            if (dayHours.isNotEmpty()) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text("По аудиту часов", style = MaterialTheme.typography.titleSmall)
                        HintText(
                            TimeCategory.entries.filter { (dayHours[it] ?: 0) > 0 }
                                .joinToString(" · ") { "${it.title.lowercase()} ${dayHours[it]} ч" },
                        )
                    }
                }
            }

            Text("Подробнее — по желанию", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = intention,
                onValueChange = { intention = it },
                label = { Text("Что собирался сделать") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = actualText,
                onValueChange = { actualText = it },
                label = { Text("Что сделал на самом деле") },
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.width(1.dp))
            Button(
                onClick = {
                    vm.saveReview(
                        date,
                        ReviewForm(
                            intention = intention,
                            planned = planned,
                            actualText = actualText,
                            actual = actual,
                            gap = gap,
                            loggedMinutes = logged,
                        ),
                    )
                    onBack()
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Сохранить разбор") }
            if (p > a) {
                HintText("Если разрыв повторяется по одной и той же причине — запиши её в журнал огня и сделай план «если–то».")
            }
        }
    }
}
