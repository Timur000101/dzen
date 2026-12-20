@file:OptIn(ExperimentalMaterial3Api::class)

package app.dzen.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.dzen.data.EnvKind
import app.dzen.data.StopStatus
import app.dzen.ui.AccentCard
import app.dzen.ui.ConfirmDialog
import app.dzen.ui.DzenScaffold
import app.dzen.ui.DzenViewModel
import app.dzen.ui.HintText
import app.dzen.ui.Palette
import app.dzen.ui.SectionTitle
import app.dzen.ui.TextInputDialog
import app.dzen.ui.ruShort
import java.time.LocalDate

private val systemTabs = listOf("Среда", "Правила", "Стоп-лист", "Тихие цели")

@Composable
fun SystemScreen(vm: DzenViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    DzenScaffold(title = "Система", subtitle = "То, что работает вместо силы воли") { padding ->
        Column(Modifier.padding(top = padding.calculateTopPadding()).fillMaxSize()) {
            PrimaryScrollableTabRow(selectedTabIndex = tab, edgePadding = 8.dp) {
                systemTabs.forEachIndexed { i, title ->
                    Tab(selected = tab == i, onClick = { tab = i }, text = { Text(title) })
                }
            }
            val listPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = padding.calculateBottomPadding() + 24.dp)
            LazyColumn(contentPadding = listPadding, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (tab) {
                    0 -> environment(vm)
                    1 -> rules(vm)
                    2 -> stopList(vm)
                    else -> privateGoals(vm)
                }
            }
        }
    }
}

// ---------- Привычка 2: среда ----------

private fun LazyListScope.environment(vm: DzenViewModel) {
    item {
        var adding by remember { mutableStateOf(false) }
        Intro(
            title = "Среда раньше силы воли",
            habit = 2,
            color = Palette.system,
            icon = Icons.Outlined.Tune,
            text = "Поведение сильно зависит от того, что под рукой. Трение — для того, что мешает; видимость — для того, что нужно. " +
                "Найди одно место, где среда работает против тебя, и измени одну вещь сегодня.",
            examples = "Одежда с вечера · зарядка не у кровати · блокнот на столе · карты удалены из браузера",
            action = "Записать изменение",
            onAction = { adding = true },
        )
        if (adding) {
            var kind by remember { mutableStateOf(EnvKind.FRICTION) }
            TextInputDialog(
                title = "Одно изменение среды",
                fields = listOf("Что сейчас мешает" to "Телефон заряжается у кровати", "Что меняешь" to "Зарядка — на кухне"),
                extra = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EnvKind.entries.forEach { k ->
                            FilterChip(selected = k == kind, onClick = { kind = k }, label = { Text(k.title) })
                        }
                    }
                    HintText(if (kind == EnvKind.FRICTION) "Трение: сделать нежелательное дальше и неудобнее." else "Видимость: сделать нужное ближе и заметнее.")
                },
                onConfirm = { v ->
                    vm.addEnv(v[0], v[1], kind)
                    adding = false
                },
                onDismiss = { adding = false },
            )
        }
    }
    item {
        val env by vm.env.collectAsStateWithLifecycle()
        if (env.isNotEmpty()) SectionTitle("Изменения (${env.size})")
    }
    item {
        val env by vm.env.collectAsStateWithLifecycle()
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            env.forEach { e ->
                ItemCard(
                    title = e.change.ifBlank { e.obstacle },
                    subtitle = buildString {
                        append(e.kind.title)
                        append(" · ")
                        append(ruShort(LocalDate.parse(e.date)))
                        if (e.obstacle.isNotBlank() && e.change.isNotBlank()) append(" · было: ${e.obstacle}")
                    },
                    actions = listOf("Удалить" to { vm.deleteEnv(e) }),
                    confirmDelete = true,
                )
            }
        }
    }
}

// ---------- Привычка 9: решения заранее ----------

private fun LazyListScope.rules(vm: DzenViewModel) {
    item {
        var adding by remember { mutableStateOf(false) }
        val rules by vm.rules.collectAsStateWithLifecycle()
        Intro(
            title = "Решения, принятые заранее",
            habit = 9,
            color = Palette.system,
            icon = Icons.Outlined.Gavel,
            text = "Готовое правило убирает ежедневный торг с собой: решение уже принято, и в усталый момент его не нужно принимать заново. " +
                "Выпиши три решения, которые принимаешь каждый день (завтрак, когда смотреть телефон, во сколько ложиться), и прими их раз и навсегда. " +
                if (rules.size < 3) "Начни с трёх." else "Правил: ${rules.size}. В примере из видео их было 20.",
            examples = "Почта — не раньше 9:00 · одинаковый завтрак в будни · по лестнице, если ниже 4-го этажа · встречи только с повесткой",
            action = "Добавить правило",
            onAction = { adding = true },
        )
        if (adding) {
            TextInputDialog(
                title = "Правило",
                hint = "Формулируй как готовое решение: «Если/когда …, то …» или «Всегда/никогда …».",
                fields = listOf("Решение" to "Ложусь в 23:30, в будни и выходные"),
                onConfirm = { v ->
                    vm.addRule(v[0])
                    adding = false
                },
                onDismiss = { adding = false },
            )
        }
    }
    item {
        val rules by vm.rules.collectAsStateWithLifecycle()
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rules.forEachIndexed { i, r ->
                ItemCard(
                    title = "${i + 1}. ${r.text}",
                    subtitle = "с ${ruShort(LocalDate.parse(r.createdDate))}",
                    actions = listOf("Удалить" to { vm.deleteRule(r) }),
                    confirmDelete = true,
                )
            }
        }
    }
}

// ---------- Привычка 4: стратегический отказ ----------

private fun LazyListScope.stopList(vm: DzenViewModel) {
    item {
        var adding by remember { mutableStateOf(false) }
        Intro(
            title = "Список прекращений",
            habit = 4,
            color = Palette.system,
            icon = Icons.Outlined.Block,
            text = "Научиться отказываться важнее, чем начинать. Запиши то, что отнимает время и энергию без значимой отдачи, " +
                "выбери одно — и начни с него. В работе — только один пункт за раз.",
            examples = "Утренние новости · лишняя соцсеть · подписка, которой не пользуешься · обязательство из чувства вины",
            action = "Добавить в список",
            onAction = { adding = true },
        )
        if (adding) {
            TextInputDialog(
                title = "Что отнимает энергию без отдачи?",
                fields = listOf("Что прекратить" to "Утренние новости"),
                onConfirm = { v ->
                    vm.addStop(v[0])
                    adding = false
                },
                onDismiss = { adding = false },
            )
        }
    }
    item {
        val stops by vm.stops.collectAsStateWithLifecycle()
        val active = stops.firstOrNull { it.status == StopStatus.ACTIVE }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (active != null) {
                SectionTitle("Сейчас прекращаю")
                Card(colors = CardDefaults.cardColors(containerColor = Palette.system.copy(alpha = 0.12f)), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(active.text, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = { vm.markStopped(active) }) { Text("Прекращено") }
                            OutlinedButton(onClick = { vm.returnStopToList(active) }) { Text("Вернуть в список") }
                        }
                    }
                }
            }
            val waiting = stops.filter { it.status == StopStatus.LIST }
            if (waiting.isNotEmpty()) {
                SectionTitle("В списке")
                waiting.forEach { s ->
                    ItemCard(
                        title = s.text,
                        subtitle = if (active == null) "Можно взять в работу" else "Сначала закончи текущий пункт",
                        actions = buildList {
                            if (active == null) add("Взять в работу" to { vm.activateStop(s) })
                            add("Удалить" to { vm.deleteStop(s) })
                        },
                    )
                }
            }
            val stopped = stops.filter { it.status == StopStatus.STOPPED }
            if (stopped.isNotEmpty()) {
                SectionTitle("Прекращено (${stopped.size})")
                stopped.forEach { s ->
                    ItemCard(
                        title = s.text,
                        subtitle = s.stoppedDate?.let { "с ${ruShort(LocalDate.parse(it))}" },
                        done = true,
                        actions = listOf("Вернуть в список" to { vm.returnStopToList(s) }, "Удалить" to { vm.deleteStop(s) }),
                    )
                }
            }
        }
    }
}

// ---------- Привычка 6: планы при себе ----------

private fun LazyListScope.privateGoals(vm: DzenViewModel) {
    item {
        var adding by remember { mutableStateOf(false) }
        Intro(
            title = "Тихие цели",
            habit = 6,
            color = Palette.system,
            icon = Icons.Outlined.Lock,
            text = "Цель, о которой никому не рассказываешь, пока нет результата. Проверь себя: не заменил ли рассказ о цели само действие? " +
                "В приложении нет кнопки «поделиться» — намеренно. Оговорка из исследований: вредит скорее громкое «кем я стану», а отчёт о делах уважаемому человеку может помогать.",
            examples = null,
            action = "Добавить цель",
            onAction = { adding = true },
        )
        if (adding) {
            TextInputDialog(
                title = "Тихая цель",
                hint = "Видна только тебе.",
                fields = listOf("Цель" to "Пробежать 10 км"),
                onConfirm = { v ->
                    vm.addGoal(v[0])
                    adding = false
                },
                onDismiss = { adding = false },
            )
        }
    }
    item {
        val goals by vm.goals.collectAsStateWithLifecycle()
        var resultFor by remember { mutableStateOf<app.dzen.data.PrivateGoal?>(null) }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val open = goals.filter { it.resultDate == null }
            val reached = goals.filter { it.resultDate != null }
            if (open.isNotEmpty()) SectionTitle("В тишине")
            open.forEach { g ->
                ItemCard(
                    title = g.text,
                    subtitle = "с ${ruShort(LocalDate.parse(g.createdDate))}",
                    actions = listOf("Есть результат" to { resultFor = g }, "Удалить" to { vm.deleteGoal(g) }),
                )
            }
            if (reached.isNotEmpty()) SectionTitle("Результат есть (${reached.size})")
            reached.forEach { g ->
                ItemCard(
                    title = g.text,
                    subtitle = listOfNotNull(g.resultDate?.let { ruShort(LocalDate.parse(it)) }, g.resultNote.ifBlank { null }).joinToString(" · "),
                    done = true,
                    actions = listOf("Удалить" to { vm.deleteGoal(g) }),
                )
            }
        }
        resultFor?.let { g ->
            TextInputDialog(
                title = "Результат",
                hint = "«${g.text}». Теперь, если хочется, можно и рассказать.",
                fields = listOf("Что получилось (по желанию)" to ""),
                confirmLabel = "Отметить",
                onConfirm = { v ->
                    vm.markGoalResult(g, v[0])
                    resultFor = null
                },
                onDismiss = { resultFor = null },
                requireFirst = false,
            )
        }
    }
}

// ---------- Общие элементы ----------

@Composable
private fun Intro(
    title: String,
    habit: Int,
    color: Color,
    icon: ImageVector,
    text: String,
    examples: String?,
    action: String,
    onAction: () -> Unit,
) {
    AccentCard(title, color = color, icon = icon, badge = "привычка $habit") {
        Text(text, style = MaterialTheme.typography.bodyMedium)
        if (examples != null) {
            Spacer(Modifier.height(6.dp))
            HintText("Примеры: $examples")
        }
        Spacer(Modifier.height(8.dp))
        FilledTonalButton(onClick = onAction) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(action)
        }
    }
}

@Composable
private fun ItemCard(
    title: String,
    subtitle: String?,
    actions: List<Pair<String, () -> Unit>>,
    done: Boolean = false,
    confirmDelete: Boolean = false,
) {
    var menu by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<(() -> Unit)?>(null) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (done) FontWeight.Normal else FontWeight.Medium,
                    textDecoration = if (done) TextDecoration.LineThrough else null,
                    color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )
                if (!subtitle.isNullOrBlank()) HintText(subtitle)
            }
            Column {
                IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, contentDescription = "Действия") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    actions.forEach { (label, action) ->
                        DropdownMenuItem(text = { Text(label) }, onClick = {
                            menu = false
                            if (confirmDelete && label == "Удалить") confirm = action else action()
                        })
                    }
                }
            }
        }
    }
    confirm?.let { action ->
        ConfirmDialog(
            title = "Удалить?",
            text = title,
            onConfirm = {
                action()
                confirm = null
            },
            onDismiss = { confirm = null },
        )
    }
}
