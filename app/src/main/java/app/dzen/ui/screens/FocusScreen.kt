@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package app.dzen.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.dzen.data.Session
import app.dzen.data.SessionKind
import app.dzen.data.TimerState
import app.dzen.domain.Cycle
import app.dzen.ui.AccentCard
import app.dzen.ui.DzenScaffold
import app.dzen.ui.DzenViewModel
import app.dzen.ui.HintText
import app.dzen.ui.Palette
import app.dzen.ui.SectionTitle
import app.dzen.ui.formatMinutes
import app.dzen.ui.listPadding
import app.dzen.ui.ruShort
import kotlinx.coroutines.delay
import java.time.LocalDate

private data class ModeInfo(val habit: Int, val color: Color, val about: String, val needsTask: Boolean)

private val SessionKind.info: ModeInfo
    get() = when (this) {
        SessionKind.FOCUS -> ModeInfo(
            11,
            Palette.focus,
            "Одна вещь перед глазами, одна вещь в голове. Телефон — из комнаты (сигнал прозвучит), все вкладки, кроме одной, закрыты.",
            true,
        )
        SessionKind.WORK -> ModeInfo(
            5,
            Palette.focus,
            "Блок фокуса из видео: 90 минут работы, затем 20 минут настоящего отдыха. Длину подбери под себя — жёсткой «нормы» наука не даёт.",
            true,
        )
        SessionKind.REST -> ModeInfo(
            5,
            Palette.rest,
            "Настоящий отдых: прогулка, взгляд в окно, тишина. Не скроллинг. Перерывы снимают усталость — это их честная цель.",
            false,
        )
        SessionKind.SILENCE -> ModeInfo(
            12,
            Palette.silence,
            "Без телефона, музыки и задачи. Первые минуты будут неудобными — это ожидаемо, их нужно просто выдержать. Положи телефон экраном вниз или в другую комнату.",
            false,
        )
    }

@Composable
fun FocusScreen(vm: DzenViewModel) {
    val timer by vm.timer.collectAsStateWithLifecycle()
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()

    DzenScaffold(title = "Фокус", subtitle = "Однозадачность · работа и отдых · тишина") { padding ->
        LazyColumn(contentPadding = listPadding(padding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                val t = timer
                if (t != null) RunningTimer(vm, t) else TimerSetup(vm)
            }
            item { WeekMinutes(sessions, today) }
            val recent = sessions.take(15)
            if (recent.isNotEmpty()) {
                item { SectionTitle("Последние сессии") }
                items(recent, key = { it.id }) { SessionRow(it) }
            }
        }
    }
}

@Composable
private fun TimerSetup(vm: DzenViewModel) {
    var kind by rememberSaveable { mutableStateOf(SessionKind.FOCUS) }
    var minutes by rememberSaveable { mutableIntStateOf(SessionKind.FOCUS.defaultMinutes) }
    var task by rememberSaveable { mutableStateOf("") }
    val info = kind.info

    AccentCard("Таймер", color = info.color, icon = Icons.Outlined.Timer, badge = "привычка ${info.habit}") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SessionKind.entries.forEach { k ->
                FilterChip(
                    selected = k == kind,
                    onClick = {
                        kind = k
                        minutes = k.defaultMinutes
                    },
                    label = { Text("${k.title} · ${k.defaultMinutes}") },
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        HintText(info.about)
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(onClick = { minutes = (minutes - 5).coerceAtLeast(5) }) {
                Icon(Icons.Filled.Remove, contentDescription = "Меньше")
            }
            Text(
                "$minutes мин",
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(120.dp),
            )
            FilledTonalIconButton(onClick = { minutes = (minutes + 5).coerceAtMost(180) }) {
                Icon(Icons.Filled.Add, contentDescription = "Больше")
            }
        }
        if (info.needsTask) {
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = task,
                onValueChange = { task = it },
                label = { Text("Одна задача") },
                placeholder = { Text("Например: черновик главы 3") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = { vm.startTimer(kind, if (info.needsTask) task else "", minutes) },
            enabled = !info.needsTask || task.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Начать") }
    }
}

@Composable
private fun RunningTimer(vm: DzenViewModel, t: TimerState) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(t.startedAt) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    val total = t.plannedMinutes * 60_000L
    val left = (t.endsAt - now).coerceAtLeast(0)
    val finished = left == 0L
    val info = t.kind.info

    AccentCard(t.kind.title, color = info.color, icon = Icons.Outlined.Timer, badge = "привычка ${info.habit}") {
        if (t.task.isNotBlank()) Text(t.task, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        val sec = (left + 999) / 1000
        Text(
            if (finished) "Время вышло" else "%d:%02d".format(sec / 60, sec % 60),
            fontSize = 56.sp,
            fontWeight = FontWeight.Light,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        LinearProgressIndicator(
            progress = { 1f - left.toFloat() / total },
            color = info.color,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
        )
        if (!finished) {
            HintText(
                if (t.kind == SessionKind.SILENCE) "Отложи телефон. Сигнал прозвучит по окончании." else "Сигнал прозвучит по окончании — можно убрать телефон.",
            )
        }
        Spacer(Modifier.height(8.dp))
        if (finished) {
            Button(onClick = { vm.finishTimer(save = true) }, modifier = Modifier.fillMaxWidth()) {
                Text("Записать ${formatMinutes(t.plannedMinutes)}")
            }
            if (t.kind == SessionKind.WORK || t.kind == SessionKind.FOCUS) {
                OutlinedButton(
                    onClick = {
                        vm.finishTimer(save = true)
                        vm.startTimer(SessionKind.REST, "", SessionKind.REST.defaultMinutes)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Записать и отдохнуть 20 минут") }
            }
        } else {
            val done = Cycle.sessionMinutes(t.startedAt, t.plannedMinutes, now)
            OutlinedButton(onClick = { vm.finishTimer(save = true) }, modifier = Modifier.fillMaxWidth(), enabled = done > 0) {
                Text(if (done > 0) "Закончить и записать ${formatMinutes(done)}" else "Закончить и записать")
            }
        }
        TextButton(onClick = { vm.finishTimer(save = false) }, modifier = Modifier.fillMaxWidth()) {
            Text("Отменить без записи")
        }
    }
}

@Composable
private fun WeekMinutes(sessions: List<Session>, today: LocalDate) {
    val m = Cycle.minutesLast7(sessions, today)
    AccentCard("Последние 7 дней", color = MaterialTheme.colorScheme.outline) {
        if (m.isEmpty()) {
            HintText("Пока ни одной сессии.")
        } else {
            SessionKind.entries.forEach { k ->
                val v = m[k] ?: 0
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                    Text(k.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text(if (v == 0) "—" else formatMinutes(v), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun SessionRow(s: Session) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(s.task.ifBlank { s.kind.title }, style = MaterialTheme.typography.bodyMedium)
            HintText("${ruShort(LocalDate.parse(s.date))} · ${s.kind.title}")
        }
        Text(formatMinutes(s.actualMinutes), style = MaterialTheme.typography.bodyMedium)
    }
}
