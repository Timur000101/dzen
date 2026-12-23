package app.dzen.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import app.dzen.R
import app.dzen.data.AutomaticityCheck
import app.dzen.data.DayLog
import app.dzen.data.HabitOutcome
import app.dzen.domain.Cycle
import app.dzen.domain.CycleStatus
import app.dzen.domain.DayPhase
import app.dzen.ui.BeadRing
import app.dzen.ui.CheckRow
import app.dzen.ui.Chevron
import app.dzen.ui.ConfirmDialog
import app.dzen.ui.CycleThread
import app.dzen.ui.Dot
import app.dzen.ui.DzenCheckbox
import app.dzen.ui.DzenMenu
import app.dzen.ui.DzenViewModel
import app.dzen.ui.HintText
import app.dzen.ui.Lucide
import app.dzen.ui.MoreMenu
import app.dzen.ui.Nebula
import app.dzen.ui.OrbRow
import app.dzen.ui.PageHeader
import app.dzen.ui.PillButton
import app.dzen.ui.PillStyle
import app.dzen.ui.RoundIconButton
import app.dzen.ui.Section
import app.dzen.ui.SettingsButton
import app.dzen.ui.Sheet
import app.dzen.ui.SyncedField
import app.dzen.ui.SyncedInline
import app.dzen.ui.TabPage
import app.dzen.ui.TimeDialog
import app.dzen.ui.cycleBeads
import app.dzen.ui.dashedBorder
import app.dzen.ui.formatMinutes
import app.dzen.ui.hhmm
import app.dzen.ui.navigateTab
import app.dzen.ui.plural
import app.dzen.ui.ruDate
import app.dzen.ui.ruDecimal
import app.dzen.ui.ruDow
import app.dzen.ui.theme.Palette
import app.dzen.ui.theme.Slopes
import app.dzen.ui.theme.display
import app.dzen.ui.theme.sans
import app.dzen.ui.todayIndex
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.delay

@Composable
fun DayScreen(vm: DzenViewModel, nav: NavController, outer: PaddingValues) {
    val today by vm.today.collectAsStateWithLifecycle()
    val log by vm.todayLog.collectAsStateWithLifecycle()
    val tomorrow by vm.tomorrowLog.collectAsStateWithLifecycle()
    val cycle by vm.cycle.collectAsStateWithLifecycle()
    val facts by vm.weekFacts.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val weekly by vm.weekly.collectAsStateWithLifecycle()
    val automaticity by vm.automaticity.collectAsStateWithLifecycle()

    var now by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalTime.now()
            delay(30_000)
        }
    }
    val evening = LocalTime.of(settings.eveningHour, settings.eveningMinute)
    val phase = Cycle.dayPhase(now, evening)
    var customStart by remember { mutableStateOf(false) }

    TabPage(outer, if (phase == DayPhase.EVENING) Nebula.Evening else Nebula.Violet) {
        PageHeader(ruDate(today)) { SettingsButton { nav.navigate("settings") } }
        val l = log
        val t = tomorrow
        if (l == null || t == null) return@TabPage
        key(today) {
            val c = cycle
            // Вечером полоса дней не нужна: день уже отмечен, впереди только сброс.
            if (c != null && !c.decisionDue && phase != DayPhase.EVENING) WeekStrip(Cycle.lastDays(c, today))
            when {
                c == null -> EmptyThread(onChoose = { nav.navigateTab("habits") }, onCustom = { customStart = true })
                c.decisionDue -> CycleEnd(vm, c, automaticity)
                else -> CycleCard(vm, c, today)
            }

            val weekStart = Cycle.weekStart(today).toString()
            if (today.dayOfWeek.value == settings.weeklyDay && weekly?.any { it.weekStart == weekStart } == false) {
                ReviewInvite(settings.weeklyHour, settings.weeklyMinute) { nav.navigateTab("week") }
            }
            val parts = dayParts(vm, l, t, today, now, evening, facts?.twoMinute ?: l.twoMinuteCount)
            if (c == null) DayAlreadyHere(parts) else DayFlow(parts, phase, now)
            HintText("Меняйся тихо: без объявлений и «дня первого». Привычки скучны снаружи и накапливаются со временем.", size = 13)
        }
    }

    if (customStart) {
        StartCycleSheet(
            initialName = "",
            initialAnchor = "",
            onStart = { name, anchor, days ->
                vm.startHabit(name, anchor, 0, days)
                customStart = false
            },
            onDismiss = { customStart = false },
        )
    }
}

/** Последние семь дней: отмеченные залиты, пропуск — контур, сегодня — белый. Дни до начала цикла просто тихие. */
@Composable
private fun WeekStrip(days: List<Pair<LocalDate, Boolean?>>) {
    BoxWithConstraints {
        // На узком экране кружки уменьшаются, но помещаются все дни.
        val circle = ((maxWidth - 4.dp * (days.size - 1)) / days.size).coerceAtMost(46.dp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            days.forEachIndexed { i, (date, done) ->
                val isToday = i == days.lastIndex
                val state = if (isToday) "сегодня" else if (done == true) "отмечено" else if (done == false) "пропуск" else "до цикла"
                Column(
                    Modifier
                        .size(circle)
                        .clip(CircleShape)
                        .background(if (isToday) Color.White else if (done == true) Palette.plum else Color(0x0FFFFFFF))
                        .then(if (!isToday && done == false) Modifier.border(1.5.dp, Color(0x80FFFFFF), CircleShape) else Modifier)
                        .clearAndSetSemantics { contentDescription = "${ruDate(date)}, $state" },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    val fg = if (isToday) Palette.bg else if (done == null) Palette.muted else Color.White
                    Text("${date.dayOfMonth}", style = sans(15, 600, 1.1), color = fg)
                    Text(ruDow(date), style = sans(11, 500, 1.1), color = if (isToday) fg else fg.copy(alpha = 0.8f))
                }
            }
        }
    }
}

// ---------- Привычка 3: цикл одной привычки ----------

/** Диалоги цикла: якорь, проверка автоматизма, прекращение. Общие для всех состояний карточки. */
private class CycleDialogs {
    var anchor by mutableStateOf(false)
    var srbai by mutableStateOf(false)
    var drop by mutableStateOf(false)
}

@Composable
private fun CycleDialogsHost(vm: DzenViewModel, c: CycleStatus, d: CycleDialogs) {
    val habit = c.habit
    if (d.anchor) AnchorDialog(habit.anchor, { vm.updateHabit(habit.copy(anchor = it)) }, { d.anchor = false })
    if (d.srbai) SrbaiSheet(habit.name, { vm.addAutomaticity(habit, it) }, { d.srbai = false })
    if (d.drop) {
        ConfirmDialog(
            title = "Прекратить цикл?",
            text = "«${habit.name}» уйдёт в историю как «не подошла». После этого можно начать другую привычку.",
            confirmLabel = "Прекратить",
            onConfirm = {
                vm.closeCycle(habit, HabitOutcome.DROPPED)
                d.drop = false
            },
            onDismiss = { d.drop = false },
        )
    }
}

private val cardSoft = Color(0xCCFFFFFF)

/** Карточка цикла: нить созвездием, три числа и главное действие дня — отметить. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CycleCard(vm: DzenViewModel, c: CycleStatus, today: LocalDate) {
    val habit = c.habit
    val dialogs = remember { CycleDialogs() }
    Sheet(nebula = Nebula.Card, radius = 28.dp, padding = PaddingValues(18.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(habit.name, style = display(23, lh = 1.3), color = Color.White)
                if (habit.anchor.isNotBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Lucide.Anchor, contentDescription = "Якорь", tint = cardSoft, modifier = Modifier.size(15.dp))
                        Text(habit.anchor, style = sans(14), color = cardSoft)
                    }
                }
            }
            if (!c.doneToday) {
                MoreMenu(
                    listOf(
                        "Изменить якорь" to { dialogs.anchor = true },
                        "Проверить автоматизм" to { dialogs.srbai = true },
                        "Прекратить цикл" to { dialogs.drop = true },
                    ),
                    tint = Color.White,
                    background = Palette.veil,
                )
            }
        }
        BoxWithConstraints {
            // Равные колонки на узком экране и при крупном шрифте рвут слова — тогда ширина по содержимому.
            val even = maxWidth / LocalDensity.current.fontScale >= 300.dp
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = if (even) Arrangement.spacedBy(12.dp) else Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val column = if (even) Modifier.weight(1f) else Modifier
                Stat("${minOf(c.dayNumber, habit.cycleDays)} / ${habit.cycleDays}", "день цикла", if (even) Modifier.weight(1.15f) else Modifier)
                Stat("${c.doneDays}", if (c.doneToday) plural(c.doneDays, "день сделан", "дня сделано", "дней сделано") else "отмечено", column)
                Stat("${c.returns}", plural(c.returns, "возвращение", "возвращения", "возвращений"), column)
            }
        }
        CycleThread(cycleBeads(c.days, todayIndex(c.dayNumber, habit.cycleDays), c.doneToday))
        if (c.doneToday) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(CircleShape).background(Palette.shade).padding(start = 18.dp, end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Lucide.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                Text("Сегодня отмечено", style = sans(16, 600), color = Color.White, modifier = Modifier.weight(1f))
                PillButton("Отменить", { vm.toggleCheck(habit, today) }, style = PillStyle.GLASS, height = 40.dp)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CycleAction(Lucide.Anchor, "Якорь") { dialogs.anchor = true }
                CycleAction(Lucide.Gauge, "Автоматизм") { dialogs.srbai = true }
                CycleAction(Lucide.CircleMinus, "Прекратить") { dialogs.drop = true }
            }
        } else {
            if (c.missedYesterday && c.dayNumber > 1) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Palette.shade)
                        .padding(start = 14.dp, top = 10.dp, end = 10.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Пропуск не обнуляет прогресс: так и говорим.
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text("Вчера пропуск", style = sans(15, 500), color = Color.White)
                        Text("Нить не рвётся", style = sans(13), color = cardSoft)
                    }
                    PillButton("Отметить вчера", { vm.toggleCheck(habit, today.minusDays(1)) }, style = PillStyle.GLASS, height = 44.dp, icon = Lucide.History)
                }
            }
            PillButton("Отметить сегодня", { vm.toggleCheck(habit, today) }, Modifier.fillMaxWidth(), icon = Lucide.Check)
        }
    }
    CycleDialogsHost(vm, c, dialogs)
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, style = display(30, 500), color = Color.White, maxLines = 1, softWrap = false)
        Text(label, style = sans(13), color = cardSoft)
    }
}

@Composable
private fun RowScope.CycleAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        Modifier
            .weight(1f)
            .clip(RoundedCornerShape(18.dp))
            .background(Palette.veil)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        Text(label, style = sans(13, 500), color = Color.White, maxLines = 1)
    }
}

/** Конец цикла: замкнутая нить и решение — закрепить или продлить. */
@Composable
private fun CycleEnd(vm: DzenViewModel, c: CycleStatus, automaticity: List<AutomaticityCheck>) {
    val habit = c.habit
    val dialogs = remember { CycleDialogs() }
    val last = automaticity.lastOrNull { it.habitId == habit.id }
    val soft = Color(0xE6FFFFFF)
    Sheet(nebula = Nebula.Card, radius = 28.dp, padding = PaddingValues(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Цикл пройден · ${habit.cycleDays} из ${habit.cycleDays}", style = sans(14, 500), color = Color.White)
        BeadRing(cycleBeads(c.days, todayIndex(c.dayNumber, habit.cycleDays), c.doneToday)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${c.doneDays}", style = sans(68, 400, 1.0).copy(letterSpacing = (-3).sp), color = Color.White)
                Text(plural(c.doneDays, "день сделан", "дня сделано", "дней сделано"), style = sans(14), color = soft)
                Text("${c.returns} " + plural(c.returns, "возвращение", "возвращения", "возвращений"), style = sans(14), color = soft)
            }
        }
        Text(habit.name, style = display(23, lh = 1.35), color = Color.White, textAlign = TextAlign.Center)
        Text(
            "Видео говорит о 30 днях, исследования — о медиане около двух месяцев с большим разбросом. " +
                "Проверь, стало ли автоматически, и реши сам.",
            style = sans(14, lh = 1.45),
            color = soft,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 10.dp),
        )
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Palette.shade)
                .clickable(role = Role.Button) { dialogs.srbai = true }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Lucide.Gauge, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Проверка автоматизма", style = sans(16, 600), color = Color.White)
                Text(
                    "4 утверждения · " + (last?.let { "последняя: ${ruDecimal(it.score())} из 7" } ?: "пара минут"),
                    style = sans(13),
                    color = Palette.onColor,
                )
            }
            Icon(Lucide.ChevronRight, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton("Закрепилась", { vm.closeCycle(habit, HabitOutcome.ADOPTED) }, Modifier.weight(1f), icon = Lucide.Check, hPadding = 8.dp)
            PillButton("Ещё 30 дней", { vm.extendCycle(habit) }, Modifier.weight(1f), style = PillStyle.GLASS, icon = Lucide.Repeat, hPadding = 8.dp)
        }
    }
    CycleDialogsHost(vm, c, dialogs)
}

/** Цикла нет: пустая нить и выбор привычки. */
@Composable
private fun EmptyThread(onChoose: () -> Unit, onCustom: () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Palette.card)) {
        Box(Modifier.fillMaxWidth().height(270.dp)) {
            Image(
                painterResource(R.drawable.empty_thread),
                contentDescription = "Светящаяся нить с одной бусиной",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(0.55f to Palette.card.copy(alpha = 0f), 1f to Palette.card)))
        }
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Нить пока пустая", style = display(28), color = Palette.text)
            HintText(
                "Выбери одну привычку — из видео или свою — и 30, 60 или 90 дней занимайся только ею. " +
                    "Каждый день станет бусиной. Пропуск оставит пустую бусину, но нить не порвётся.",
                size = 15,
            )
            PillButton("Выбрать из 13 привычек", onChoose, Modifier.fillMaxWidth())
            PillButton("Своя привычка", onCustom, Modifier.fillMaxWidth(), style = PillStyle.RAISE, height = 52.dp, icon = Lucide.Plus)
        }
    }
}

// ---------- Обзор недели (привычка 7) ----------

@Composable
private fun ReviewInvite(hour: Int, minute: Int, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Slopes.blue)
            .padding(start = 18.dp, top = 14.dp, end = 14.dp, bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Сегодня обзор недели", style = sans(16, 600), color = Color.White)
            Text("по расписанию в ${hhmm(hour, minute)} · 20–30 минут, три вопроса", style = sans(13), color = Palette.onColor)
        }
        PillButton("Открыть", onOpen, height = 48.dp, hPadding = 20.dp)
    }
}

// ---------- Части дня ----------

/** Часть дня. Раскрытая — раздел с содержимым, свёрнутая — строка с итогом. */
private class DayPart(
    val title: String,
    val hint: String,
    val icon: ImageVector,
    val color: Color,
    /** Что это за часть — для первого запуска, когда записей ещё нет. */
    val about: String,
    val summary: String,
    val done: Boolean,
    val content: @Composable ColumnScope.() -> Unit,
)

private fun dayParts(
    vm: DzenViewModel,
    log: DayLog,
    tomorrow: DayLog,
    today: LocalDate,
    now: LocalTime,
    evening: LocalTime,
    twoWeek: Int,
): List<DayPart> {
    val tasks = tasks(log)
    val steps = Cycle.resetSteps(log, tomorrow)
    val eveningAt = hhmm(evening.hour, evening.minute)
    val morningEnd = "до ${Cycle.MORNING_END.hour}:00"
    return listOf(
        DayPart(
            "Первый час", morningEnd, Lucide.Sunrise, Palette.blue,
            about = "$morningEnd · без телефона, дела — с вечера",
            summary = morningSummary(log),
            done = log.phoneFreeMorning && tasks.isNotEmpty() && tasks.all { it.second },
        ) { MorningContent(vm, log, today) },
        DayPart(
            "Отдых по плану", "2 × 20 минут", Lucide.Leaf, Palette.green,
            about = "два перерыва по 20 минут",
            summary = breaksSummary(log, tomorrow),
            done = log.break1Done && log.break2Done,
        ) { BreaksContent(vm, log, tomorrow, today, now) },
        DayPart(
            "Правило двух минут", "весь день", Lucide.Timer, Palette.yellow,
            about = "весь день · короткое дело — сразу",
            summary = "${log.twoMinuteCount} сегодня · $twoWeek за неделю",
            done = log.twoMinuteCount > 0,
        ) { TwoMinuteContent(vm, log, today, twoWeek) },
        DayPart(
            "Вечерний сброс", if (steps > 0) "$eveningAt · $steps из ${Cycle.RESET_STEPS}" else eveningAt, Lucide.Moon, Palette.pink,
            about = "$eveningAt · четыре шага",
            summary = "Порядок, дела на завтра, экраны",
            done = steps == Cycle.RESET_STEPS,
        ) { EveningContent(vm, log, tomorrow, today) },
    )
}

/** День по порядку: первый час, отдых, двухминутки, сброс. Днём раскрыто всё, кроме вечера; вечером — только сброс. */
@Composable
private fun DayFlow(parts: List<DayPart>, phase: DayPhase, now: LocalTime) {
    val isEvening = phase == DayPhase.EVENING
    val open = List(parts.size) { i -> rememberSaveable(phase, i) { mutableStateOf((i == parts.lastIndex) == isEvening) } }
    Column {
        parts.forEachIndexed { i, part ->
            val isOpen = open[i].value
            val last = i == parts.lastIndex
            // Соседние свёрнутые строки стоят теснее, чем разделы.
            val tight = i > 0 && !isOpen && !open[i - 1].value && !(last && !isEvening)
            if (i > 0) Box(Modifier.height(if (tight) 8.dp else 18.dp))
            if (i == 1 && phase == DayPhase.DAY) NowLine(now)
            val toggle = { open[i].value = !isOpen }
            when {
                isOpen -> Section(part.title, part.hint, true, toggle, content = part.content)
                last && !isEvening -> Section(
                    part.title,
                    part.hint,
                    false,
                    toggle,
                    closed = { PartRow(part, part.summary, if (part.done) "Сделано" else "Откроется вечером", toggle, trailing = false) },
                ) {}
                else -> PartRow(part, part.title, part.summary, toggle)
            }
        }
    }
}

@Composable
private fun PartRow(part: DayPart, title: String, subtitle: String, onClick: () -> Unit, trailing: Boolean = true) {
    OrbRow(
        part.icon,
        part.color,
        title,
        subtitle,
        Modifier.clip(RoundedCornerShape(22.dp)).background(Palette.card),
        onClick,
    ) {
        if (trailing) {
            if (part.done) {
                Icon(Lucide.Check, contentDescription = "Сделано", tint = Palette.green, modifier = Modifier.size(20.dp))
            } else {
                Chevron(false)
            }
        }
    }
}

/** Где мы сейчас на ленте дня. */
@Composable
private fun NowLine(now: LocalTime) {
    Row(Modifier.fillMaxWidth().padding(bottom = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).height(2.dp).background(Brush.horizontalGradient(listOf(Palette.violet.copy(alpha = 0f), Palette.violet)), CircleShape))
        Text("${hhmm(now.hour, now.minute)} — сейчас", style = sans(13, 600), color = Palette.violetText)
    }
}

/** Без цикла: части дня строками, каждая раскрывается. */
@Composable
private fun DayAlreadyHere(parts: List<DayPart>) {
    var open by rememberSaveable { mutableIntStateOf(-1) }
    Section("День уже здесь") {
        HintText("Первый час, перерывы, двухминутки и вечерний сброс работают без цикла. Отмечай то, что подходит, остальное пропускай.")
        parts.forEachIndexed { i, part ->
            OrbRow(
                part.icon,
                part.color,
                part.title,
                part.about,
                Modifier.clip(RoundedCornerShape(22.dp)).background(Palette.card),
                { open = if (open == i) -1 else i },
            ) { Chevron(open == i) }
            if (open == i) part.content(this)
        }
    }
}

private fun tasks(log: DayLog): List<Pair<String, Boolean>> =
    listOf(log.p1 to log.p1Done, log.p2 to log.p2Done, log.p3 to log.p3Done).filter { it.first.isNotBlank() }

private fun morningSummary(log: DayLog): String {
    val tasks = tasks(log)
    val phone = if (log.phoneFreeMorning) "Без телефона" else "Телефон не отмечен"
    val deeds = if (tasks.isEmpty()) "дела не записаны" else "дела: ${tasks.count { it.second }} из ${tasks.size}"
    return "$phone · $deeds"
}

private fun breaksSummary(log: DayLog, tomorrow: DayLog): String {
    val slots = listOf(log.break1 to log.break1Done, log.break2 to log.break2Done).filter { it.first.isNotEmpty() }
    val done = slots.count { it.second }
    val next = listOf(tomorrow.break1, tomorrow.break2).filter { it.isNotEmpty() }
    return listOfNotNull(
        if (slots.isEmpty()) "Сегодня не поставлены" else slots.joinToString(" и ") { it.first },
        if (slots.isNotEmpty() && done < slots.size) "был $done из ${slots.size}" else null,
        if (next.isEmpty()) "завтра не поставлены" else "завтра ${next.joinToString(" и ")}",
    ).joinToString(" · ")
}

// ---------- Привычка 1: первый час ----------

@Composable
private fun MorningContent(vm: DzenViewModel, log: DayLog, date: LocalDate) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Palette.card)
            .toggleable(log.phoneFreeMorning, role = Role.Checkbox) { v -> vm.updateDay(date) { it.copy(phoneFreeMorning = v) } }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DzenCheckbox(log.phoneFreeMorning)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Первые 30 минут — без телефона", style = sans(16, 500), color = if (log.phoneFreeMorning) Palette.muted else Palette.text)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Dot(Palette.blue)
                Text("Привычка 1", style = sans(13), color = Palette.muted)
            }
        }
    }
    val tasks = tasks(log)
    HintText(
        if (tasks.isEmpty()) {
            "Три главных дела с вечера не записаны. Впиши, когда пройдут 30 минут без телефона."
        } else {
            "Три главных дела · ${tasks.count { it.second }} из 3"
        },
        size = 13,
    )
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        PriorityRow(1, log.p1, log.p1Done, { t -> vm.updateDay(date) { it.copy(p1 = t, p1Done = it.p1Done && t.isNotBlank()) } }) { d -> vm.updateDay(date) { it.copy(p1Done = d) } }
        PriorityRow(2, log.p2, log.p2Done, { t -> vm.updateDay(date) { it.copy(p2 = t, p2Done = it.p2Done && t.isNotBlank()) } }) { d -> vm.updateDay(date) { it.copy(p2Done = d) } }
        PriorityRow(3, log.p3, log.p3Done, { t -> vm.updateDay(date) { it.copy(p3 = t, p3Done = it.p3Done && t.isNotBlank()) } }) { d -> vm.updateDay(date) { it.copy(p3Done = d) } }
    }
}

/** Дело дня: отметка и текст прямо в строке. Отметить можно, только когда дело записано. */
@Composable
private fun PriorityRow(n: Int, text: String, done: Boolean, onText: (String) -> Unit, onDone: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(Palette.card).heightIn(min = 52.dp).padding(start = 4.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(48.dp).clip(CircleShape).toggleable(done, enabled = text.isNotBlank(), role = Role.Checkbox, onValueChange = onDone),
            contentAlignment = Alignment.Center,
        ) {
            DzenCheckbox(done, ring = if (text.isBlank()) Color(0xFF3A3A3A) else Palette.ring)
        }
        SyncedInline(
            initial = text,
            placeholder = "Дело $n",
            onSave = onText,
            color = if (done) Palette.muted else Palette.text,
            modifier = Modifier.weight(1f),
        )
    }
}

// ---------- Привычка 5: отдых по плану ----------

private enum class BreakSlot { T1, T2, M1, M2 }

@Composable
private fun BreaksContent(vm: DzenViewModel, log: DayLog, tomorrow: DayLog, today: LocalDate, now: LocalTime) {
    var picking by remember { mutableStateOf<BreakSlot?>(null) }
    fun setDone(slot: BreakSlot, done: Boolean) = vm.updateDay(today) {
        if (slot == BreakSlot.T1) it.copy(break1Done = done) else it.copy(break2Done = done)
    }
    fun set(slot: BreakSlot, value: String) {
        when (slot) {
            BreakSlot.T1 -> vm.updateDay(today) { it.copy(break1 = value, break1Done = if (value.isEmpty()) false else it.break1Done) }
            BreakSlot.T2 -> vm.updateDay(today) { it.copy(break2 = value, break2Done = if (value.isEmpty()) false else it.break2Done) }
            BreakSlot.M1 -> vm.updateDay(today.plusDays(1)) { it.copy(break1 = value) }
            BreakSlot.M2 -> vm.updateDay(today.plusDays(1)) { it.copy(break2 = value) }
        }
    }
    Sheet(brush = Slopes.green) {
        SlotRow("Сегодня") {
            BreakSlotView(log.break1, log.break1Done, 1, true, now, Modifier.weight(1f), { picking = BreakSlot.T1 }, { setDone(BreakSlot.T1, it) }, { set(BreakSlot.T1, "") })
            BreakSlotView(log.break2, log.break2Done, 2, true, now, Modifier.weight(1f), { picking = BreakSlot.T2 }, { setDone(BreakSlot.T2, it) }, { set(BreakSlot.T2, "") })
        }
        SlotRow("Завтра") {
            BreakSlotView(tomorrow.break1, false, 1, false, now, Modifier.weight(1f), { picking = BreakSlot.M1 }, {}, { set(BreakSlot.M1, "") })
            BreakSlotView(tomorrow.break2, false, 2, false, now, Modifier.weight(1f), { picking = BreakSlot.M2 }, {}, { set(BreakSlot.M2, "") })
        }
    }
    picking?.let { slot ->
        val current = when (slot) {
            BreakSlot.T1 -> log.break1
            BreakSlot.T2 -> log.break2
            BreakSlot.M1 -> tomorrow.break1
            BreakSlot.M2 -> tomorrow.break2
        }
        val initial = runCatching { LocalTime.parse(current) }.getOrNull()
            ?: LocalTime.of(if (slot == BreakSlot.T1 || slot == BreakSlot.M1) 11 else 15, 0)
        TimeDialog(
            title = "Перерыв 20 минут",
            initial = initial,
            onConfirm = { t ->
                set(slot, hhmm(t.hour, t.minute))
                picking = null
            },
            onDismiss = { picking = null },
            onClear = if (current.isNotEmpty()) ({ set(slot, ""); picking = null }) else null,
        )
    }
}

@Composable
private fun SlotRow(label: String, content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = sans(14, 500), color = Color.White, modifier = Modifier.width(62.dp))
        content()
    }
}

/**
 * Слот перерыва. Пустой — пунктир «+ Время». Сегодняшний поставленный открывает меню: был / время / убрать.
 * Завтрашний — сразу выбор времени.
 */
@Composable
private fun BreakSlotView(
    time: String,
    done: Boolean,
    index: Int,
    isToday: Boolean,
    now: LocalTime,
    modifier: Modifier,
    onPick: () -> Unit,
    onDone: (Boolean) -> Unit,
    onClear: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val empty = time.isEmpty()
    val sub = when {
        empty -> if (index == 1) "первый перерыв" else "второй перерыв"
        !isToday -> "поставлено"
        done -> "был"
        else -> {
            val t = runCatching { LocalTime.parse(time) }.getOrNull()
            if (t != null && t.isAfter(now)) "через ${formatMinutes(Duration.between(now, t).toMinutes().toInt().coerceAtLeast(1))}" else "прошёл · отметить"
        }
    }
    val fg = if (done) Color(0xFF0F3A22) else Color.White
    Box(modifier) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .then(
                    when {
                        empty -> Modifier.dashedBorder(Color(0x8CFFFFFF), 16.dp, 1.25.dp)
                        done -> Modifier.background(Color.White)
                        else -> Modifier.background(Color(0x4D0A0A0A))
                    },
                )
                .clickable(role = Role.Button) { if (empty || !isToday) onPick() else menu = true }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                if (empty || done) {
                    Icon(if (done) Lucide.Check else Lucide.Plus, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                }
                Text(if (empty) "Время" else time, style = sans(17, 600), color = fg)
            }
            Text(sub, style = sans(12), color = if (done) fg else Palette.onColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        DzenMenu(
            menu,
            { menu = false },
            listOf((if (done) "Не был" else "Был") to { onDone(!done) }, "Изменить время" to onPick, "Убрать" to onClear),
        )
    }
}

// ---------- Привычка 10: правило двух минут ----------

@Composable
private fun TwoMinuteContent(vm: DzenViewModel, log: DayLog, date: LocalDate, week: Int) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Slopes.yellow).padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("${log.twoMinuteCount}", style = display(44, 500), color = Color.White)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("сделано сразу", style = sans(16, 500), color = Color.White)
            Text("$week за неделю", style = sans(13), color = Palette.onColor)
        }
        RoundIconButton(
            Lucide.Minus,
            "Минус один",
            { vm.updateDay(date) { it.copy(twoMinuteCount = (it.twoMinuteCount - 1).coerceAtLeast(0)) } },
            iconSize = 22.dp,
            background = Palette.shade,
            enabled = log.twoMinuteCount > 0,
        )
        RoundIconButton(
            Lucide.Plus,
            "Плюс один",
            { vm.updateDay(date) { it.copy(twoMinuteCount = it.twoMinuteCount + 1) } },
            iconSize = 22.dp,
            background = Color.White,
            tint = Palette.bg,
        )
    }
}

// ---------- Привычка 8: вечерний сброс ----------

@Composable
private fun EveningContent(vm: DzenViewModel, log: DayLog, tomorrow: DayLog, date: LocalDate) {
    HintText("15–20 минут. Утро определяется вечером: конкретный список на завтра помогает быстрее уснуть.")
    Sheet(brush = Slopes.pink, radius = 28.dp) {
        StepRow("Порядок вокруг", "посуда, поверхности, одежда на завтра, сумка", log.resetPhysical) { v ->
            vm.updateDay(date) { it.copy(resetPhysical = v) }
        }
        StepRow("Выгрузка из головы", "выписать всё, не решая; для дел на завтра — следующий шаг", log.resetDump) { v ->
            vm.updateDay(date) { it.copy(resetDump = v) }
        }
        SyncedField(
            initial = log.dumpText,
            label = "Что в голове",
            placeholder = "Завтра: позвонить в банк до 12. Отчёт — начать с таблицы.",
            onSave = { t -> vm.updateDay(date) { it.copy(dumpText = t, resetDump = it.resetDump || t.isNotBlank()) } },
            minLines = 2,
            fill = Color(0x660A0A0A),
            labelColor = cardSoft,
            textStyle = sans(15, lh = 1.45),
            radius = 18.dp,
        )
        TomorrowTasks(vm, tomorrow, date.plusDays(1))
        StepRow("Экраны выключены", "за 30+ минут до сна, телефон не в постели — можно отметить утром", log.screensOff) { v ->
            vm.updateDay(date) { it.copy(screensOff = v) }
        }
    }
    Sheet(padding = PaddingValues(18.dp), gap = 6.dp) {
        Text("Тихое одобрение", style = sans(18, 600), color = Palette.text)
        SyncedInline(
            initial = log.quietApproval,
            placeholder = "Что сегодня было сделано хорошо — для себя",
            onSave = { t -> vm.updateDay(date) { it.copy(quietApproval = t) } },
            singleLine = false,
            textStyle = sans(16, lh = 1.45),
            color = Palette.body,
            modifier = Modifier.fillMaxWidth(),
        )
        HintText("Для себя. Единственное одобрение, которое имеет значение.", size = 13)
    }
}

/**
 * Три главных дела (привычка 1) выбираются с вечера, чтобы утром не брать ради них телефон.
 * Кружок ставится сам, когда записаны все три; нажатие на строку ведёт к первому пустому делу.
 */
@Composable
private fun TomorrowTasks(vm: DzenViewModel, tomorrow: DayLog, date: LocalDate) {
    val texts = listOf(tomorrow.p1, tomorrow.p2, tomorrow.p3)
    val written = texts.count { it.isNotBlank() }
    val focus = remember { List(texts.size) { FocusRequester() } }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(interactionSource = null, indication = null, onClickLabel = "Записать") {
                focus[texts.indexOfFirst(String::isBlank).coerceAtLeast(0)].requestFocus()
            }
            .semantics { stateDescription = "Записано $written из ${texts.size}" },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DzenCheckbox(Cycle.prioritiesSet(tomorrow), ring = stepRing)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Три главных дела на завтра", style = sans(16, 600), color = Palette.text)
            // Дата — на случай сброса после полуночи: «завтра» тогда уже другой день.
            Text("${ruDate(date)}: твои, а не чужие", style = sans(13), color = Palette.onColor)
        }
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        TomorrowRow(1, tomorrow.p1, focus[0]) { t -> vm.updateDay(date) { it.copy(p1 = t) } }
        TomorrowRow(2, tomorrow.p2, focus[1]) { t -> vm.updateDay(date) { it.copy(p2 = t) } }
        TomorrowRow(3, tomorrow.p3, focus[2]) { t -> vm.updateDay(date) { it.copy(p3 = t) } }
    }
}

/** Дело на завтра: только текст, отмечать его ещё рано. */
@Composable
private fun TomorrowRow(n: Int, text: String, focus: FocusRequester, onText: (String) -> Unit) {
    SyncedInline(
        initial = text,
        placeholder = "Дело $n",
        onSave = onText,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0x660A0A0A))
            .focusRequester(focus)
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    )
}

/** Кольцо пустой отметки на розовой карточке. */
private val stepRing = Color(0x8CFFFFFF)

@Composable
private fun StepRow(title: String, hint: String, checked: Boolean, onChange: (Boolean) -> Unit) =
    CheckRow(title, checked, onChange, hint = hint, hintColor = Palette.onColor, ring = stepRing, weight = 600)
