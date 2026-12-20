package app.dzen.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.dzen.data.EnvKind
import app.dzen.data.PrivateGoal
import app.dzen.data.StopStatus
import app.dzen.ui.ChoiceChip
import app.dzen.ui.ConfirmDialog
import app.dzen.ui.Divider
import app.dzen.ui.DzenViewModel
import app.dzen.ui.GroupLabel
import app.dzen.ui.HintText
import app.dzen.ui.PageHeader
import app.dzen.ui.Palette
import app.dzen.ui.PillButton
import app.dzen.ui.PillStyle
import app.dzen.ui.RoundIconButton
import app.dzen.ui.TabPage
import app.dzen.ui.TextInputDialog
import app.dzen.ui.ruDate
import app.dzen.ui.ruShort
import app.dzen.ui.theme.sans
import app.dzen.ui.theme.serif
import java.time.LocalDate

@Composable
fun SystemScreen(vm: DzenViewModel, outer: PaddingValues) {
    val env by vm.env.collectAsStateWithLifecycle()
    val rules by vm.rules.collectAsStateWithLifecycle()
    val stops by vm.stops.collectAsStateWithLifecycle()
    val goals by vm.goals.collectAsStateWithLifecycle()
    // Открыт один ящик за раз: комод, а не лента.
    var open by rememberSaveable { mutableIntStateOf(-1) }
    fun toggle(i: Int) {
        open = if (open == i) -1 else i
    }

    TabPage(outer) {
        PageHeader("Система", "Решения, которые работают вместо силы воли. Сюда заходишь не каждый день.")
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Palette.sunken).padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Drawer("Среда", "привычка 2 · трение и видимость", "${env.size}", open == 0, { toggle(0) }) { Environment(vm) }
            Drawer("Предрешения", "привычка 9 · правила раз и навсегда", "${rules.size}", open == 1, { toggle(1) }) { Rules(vm) }
            val active = stops.count { it.status == StopStatus.ACTIVE }
            val pending = stops.count { it.status != StopStatus.STOPPED }
            Drawer(
                "Стоп-лист",
                "привычка 4 · один пункт в работе",
                if (active > 0) "$active / $pending" else "$pending",
                open == 2,
                { toggle(2) },
            ) { StopList(vm) }
            Drawer("Тихие цели", "привычка 6 · видны только тебе", "${goals.count { it.resultDate == null }}", open == 3, { toggle(3) }) {
                PrivateGoals(vm)
            }
        }
    }
}

/** Ящик комода: лицевая сторона с ручкой, внутри — содержимое раздела. */
@Composable
private fun Drawer(
    title: String,
    subtitle: String,
    count: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .then(if (expanded) Modifier.shadow(6.dp, shape, ambientColor = Palette.ink, spotColor = Palette.ink) else Modifier)
            .clip(shape)
            .background(Palette.surface),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onToggle)
                .semantics { stateDescription = if (expanded) "открыт" else "закрыт" }
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = serif(21), color = Palette.ink)
                Text(subtitle, style = sans(12), color = Palette.ink2)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(count, style = serif(22), color = if (expanded) Palette.thread else Palette.ink)
                Box(Modifier.size(30.dp, 5.dp).clip(RoundedCornerShape(3.dp)).background(if (expanded) Palette.thread else Palette.ink2))
            }
        }
        if (expanded) {
            Column(
                Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                content = content,
            )
        }
    }
}

@Composable
private fun Explain(text: String, examples: String?) {
    Text(text, style = sans(14, lh = 1.45), color = Palette.ink)
    if (examples != null) HintText("Например: $examples")
}

@Composable
private fun AddButton(text: String, onClick: () -> Unit) {
    PillButton(text, onClick, Modifier.fillMaxWidth(), style = PillStyle.DASHED, height = 48.dp, textSize = 15, icon = Icons.Rounded.Add)
}

// ---------- Привычка 2: среда ----------

@Composable
private fun Environment(vm: DzenViewModel) {
    val env by vm.env.collectAsStateWithLifecycle()
    var adding by remember { mutableStateOf(false) }
    Explain(
        "Поведение сильно зависит от того, что под рукой. Трение — для того, что мешает; видимость — для того, что нужно. " +
            "Найди одно место, где среда работает против тебя, и измени одну вещь сегодня.",
        "одежда с вечера · зарядка не у кровати · блокнот на столе · карты удалены из браузера",
    )
    if (env.isNotEmpty()) {
        ItemList {
            env.forEach { e ->
                ItemRow(
                    title = e.change.ifBlank { e.obstacle },
                    subtitle = buildString {
                        append(e.kind.title.lowercase())
                        append(" · ")
                        append(ruShort(LocalDate.parse(e.date)))
                        if (e.obstacle.isNotBlank() && e.change.isNotBlank()) append(" · было: ${e.obstacle}")
                    },
                    actions = listOf(Action("Удалить", confirm = true) { vm.deleteEnv(e) }),
                )
            }
        }
    }
    AddButton("Записать изменение") { adding = true }
    if (adding) {
        var kind by remember { mutableStateOf(EnvKind.FRICTION) }
        TextInputDialog(
            title = "Одно изменение среды",
            fields = listOf("Что сейчас мешает" to "Телефон заряжается у кровати", "Что меняешь" to "Зарядка — на кухне"),
            extra = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EnvKind.entries.forEach { k -> ChoiceChip(k.title, k == kind, { kind = k }) }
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

// ---------- Привычка 9: решения заранее ----------

@Composable
private fun Rules(vm: DzenViewModel) {
    val rules by vm.rules.collectAsStateWithLifecycle()
    var adding by remember { mutableStateOf(false) }
    Explain(
        "Готовое правило убирает ежедневный торг с собой: решение уже принято, и в усталый момент его не нужно принимать заново. " +
            "Выпиши три решения, которые принимаешь каждый день (завтрак, когда смотреть телефон, во сколько ложиться), и прими их раз и навсегда. " +
            if (rules.size < 3) "Начни с трёх." else "Правил: ${rules.size}. В примере из видео их было 20.",
        "почта — не раньше 9:00 · одинаковый завтрак в будни · по лестнице, если ниже 4-го этажа · встречи только с повесткой",
    )
    if (rules.isNotEmpty()) {
        ItemList {
            rules.forEachIndexed { i, r ->
                ItemRow(
                    title = "${i + 1}. ${r.text}",
                    subtitle = "с ${ruDate(LocalDate.parse(r.createdDate))}",
                    actions = listOf(Action("Удалить", confirm = true) { vm.deleteRule(r) }),
                )
            }
        }
    }
    AddButton("Добавить правило") { adding = true }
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

// ---------- Привычка 4: стратегический отказ ----------

@Composable
private fun StopList(vm: DzenViewModel) {
    val stops by vm.stops.collectAsStateWithLifecycle()
    var adding by remember { mutableStateOf(false) }
    Explain(
        "Научиться отказываться важнее, чем начинать. Запиши то, что отнимает время и энергию без значимой отдачи, " +
            "выбери одно — и начни с него. В работе — только один пункт за раз.",
        "утренние новости · лишняя соцсеть · подписка, которой не пользуешься · обязательство из чувства вины",
    )
    val active = stops.firstOrNull { it.status == StopStatus.ACTIVE }
    if (active != null) {
        GroupLabel("Сейчас прекращаю", color = Palette.thread)
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Palette.threadSoft).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(active.text, style = serif(20), color = Palette.ink)
                // Дату начала работы база не хранит, поэтому показываем, когда пункт появился в списке.
                Text("в работе · в списке с ${ruDate(LocalDate.parse(active.createdDate))}", style = sans(12), color = Palette.ink2)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton(
                    "Прекращено",
                    { vm.markStopped(active) },
                    Modifier.weight(1f),
                    height = 44.dp,
                    textSize = 14,
                    icon = Icons.Rounded.Check,
                    hPadding = 8.dp,
                    iconSize = 18.dp,
                    gap = 6.dp,
                )
                PillButton(
                    "Вернуть в список",
                    { vm.returnStopToList(active) },
                    Modifier.weight(1f),
                    style = PillStyle.OUTLINE,
                    height = 44.dp,
                    textSize = 14,
                    hPadding = 8.dp,
                    textWeight = 500,
                )
            }
        }
    }
    val waiting = stops.filter { it.status == StopStatus.LIST }
    if (waiting.isNotEmpty()) {
        GroupLabel("В списке")
        ItemList {
            waiting.forEach { s ->
                ItemRow(
                    title = s.text,
                    subtitle = if (active == null) "можно взять в работу" else "возьмёшь, когда закончишь текущий пункт",
                    actions = buildList {
                        if (active == null) add(Action("Взять в работу") { vm.activateStop(s) })
                        add(Action("Удалить", confirm = true) { vm.deleteStop(s) })
                    },
                )
            }
        }
    }
    val stopped = stops.filter { it.status == StopStatus.STOPPED }
    if (stopped.isNotEmpty()) {
        GroupLabel("Прекращено · ${stopped.size}")
        ItemList {
            stopped.forEach { s ->
                ItemRow(
                    title = s.text,
                    subtitle = s.stoppedDate?.let { "прекращено ${ruDate(LocalDate.parse(it))}" },
                    done = true,
                    actions = listOf(Action("Вернуть в список") { vm.returnStopToList(s) }, Action("Удалить", confirm = true) { vm.deleteStop(s) }),
                )
            }
        }
    }
    AddButton("Добавить в список") { adding = true }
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

// ---------- Привычка 6: планы при себе ----------

@Composable
private fun PrivateGoals(vm: DzenViewModel) {
    val goals by vm.goals.collectAsStateWithLifecycle()
    var adding by remember { mutableStateOf(false) }
    var resultFor by remember { mutableStateOf<PrivateGoal?>(null) }
    Explain(
        "Цель, о которой никому не рассказываешь, пока нет результата. Проверь себя: не заменил ли рассказ о цели само действие? " +
            "В приложении нет кнопки «поделиться» — намеренно. Оговорка из исследований: вредит скорее громкое «кем я стану», а отчёт о делах уважаемому человеку может помогать.",
        null,
    )
    val openGoals = goals.filter { it.resultDate == null }
    val reached = goals.filter { it.resultDate != null }
    if (openGoals.isNotEmpty()) {
        GroupLabel("В тишине")
        ItemList {
            openGoals.forEach { g ->
                ItemRow(
                    title = g.text,
                    subtitle = "с ${ruDate(LocalDate.parse(g.createdDate))}",
                    actions = listOf(Action("Есть результат") { resultFor = g }, Action("Удалить", confirm = true) { vm.deleteGoal(g) }),
                )
            }
        }
    }
    if (reached.isNotEmpty()) {
        GroupLabel("Результат есть · ${reached.size}")
        ItemList {
            reached.forEach { g ->
                ItemRow(
                    title = g.text,
                    subtitle = listOfNotNull(g.resultDate?.let { ruDate(LocalDate.parse(it)) }, g.resultNote.ifBlank { null }).joinToString(" · "),
                    done = true,
                    actions = listOf(Action("Удалить", confirm = true) { vm.deleteGoal(g) }),
                )
            }
        }
    }
    AddButton("Добавить цель") { adding = true }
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

// ---------- Строки списков ----------

private class Action(val label: String, val confirm: Boolean = false, val run: () -> Unit)

@Composable
private fun ItemList(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth(), content = content)
}

@Composable
private fun ItemRow(title: String, subtitle: String?, actions: List<Action>, done: Boolean = false) {
    var menu by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<Action?>(null) }
    Column {
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = sans(15), color = if (done) Palette.ink2 else Palette.ink)
                if (!subtitle.isNullOrBlank()) Text(subtitle, style = sans(12), color = Palette.ink2)
            }
            Box {
                RoundIconButton(Icons.Outlined.MoreHoriz, "Действия", { menu = true }, size = 40.dp, iconSize = 20.dp)
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = Palette.surface) {
                    actions.forEach { a ->
                        DropdownMenuItem(
                            text = { Text(a.label, style = sans(15), color = Palette.ink) },
                            onClick = {
                                menu = false
                                if (a.confirm) confirm = a else a.run()
                            },
                        )
                    }
                }
            }
        }
        Divider()
    }
    confirm?.let { a ->
        ConfirmDialog(
            title = "Удалить?",
            text = title,
            onConfirm = {
                a.run()
                confirm = null
            },
            onDismiss = { confirm = null },
        )
    }
}
