package app.dzen.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Anchor
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import app.dzen.R
import app.dzen.data.AutomaticityCheck
import app.dzen.data.DayLog
import app.dzen.data.HabitOutcome
import app.dzen.domain.Cycle
import app.dzen.domain.CycleStatus
import app.dzen.domain.DayPhase
import app.dzen.ui.BeadGlyph
import app.dzen.ui.BeadKind
import app.dzen.ui.BeadRing
import app.dzen.ui.CheckRow
import app.dzen.ui.ConfirmDialog
import app.dzen.ui.CycleThread
import app.dzen.ui.Divider
import app.dzen.ui.DzenCheckbox
import app.dzen.ui.DzenViewModel
import app.dzen.ui.HintText
import app.dzen.ui.Palette
import app.dzen.ui.PillButton
import app.dzen.ui.PillStyle
import app.dzen.ui.RoundIconButton
import app.dzen.ui.SectionHeader
import app.dzen.ui.Sheet
import app.dzen.ui.SyncedField
import app.dzen.ui.SyncedInline
import app.dzen.ui.TabPage
import app.dzen.ui.TimeDialog
import app.dzen.ui.beadColors
import app.dzen.ui.cycleBeads
import app.dzen.ui.formatMinutes
import app.dzen.ui.fullBead
import app.dzen.ui.hhmm
import app.dzen.ui.hollowBead
import app.dzen.ui.navigateTab
import app.dzen.ui.plural
import app.dzen.ui.ruDayLong
import app.dzen.ui.ruDecimal
import app.dzen.ui.theme.sans
import app.dzen.ui.theme.serif
import app.dzen.ui.todayIndex
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime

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

    TabPage(outer) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(ruDayLong(today), style = sans(17, 500), color = Palette.ink)
            RoundIconButton(Icons.Outlined.Settings, "Настройки", { nav.navigate("settings") })
        }
        val l = log
        val t = tomorrow
        if (l == null || t == null) return@TabPage
        key(today) {
            val c = cycle
            when {
                c == null -> EmptyThread(onChoose = { nav.navigateTab("habits") }, onCustom = { customStart = true })
                c.decisionDue -> CycleEnd(vm, c, automaticity)
                c.doneToday -> CycleMarked(vm, c, today)
                else -> CycleActive(vm, c, today)
            }

            val weekStart = Cycle.weekStart(today).toString()
            val reviewDue = today.dayOfWeek.value == settings.weeklyDay && weekly?.any { it.weekStart == weekStart } == false
            val twoWeek = facts?.twoMinute ?: l.twoMinuteCount

            if (c == null) {
                Column(Modifier.padding(4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("А пока — день уже здесь", style = serif(20), color = Palette.ink)
                    HintText(
                        "Первый час, перерывы, двухминутки и вечерний сброс работают без цикла. Отмечай то, что подходит, остальное пропускай.",
                        size = 14,
                    )
                }
                if (reviewDue) ReviewInvite(settings.weeklyHour, settings.weeklyMinute) { nav.navigateTab("week") }
                MiniStations(vm, l, t, today, now, evening, twoWeek)
            } else {
                SectionHeader(
                    "День",
                    modifier = Modifier.padding(top = 10.dp),
                    hint = when (phase) {
                        DayPhase.MORNING -> "утро: первый час"
                        DayPhase.DAY -> null
                        DayPhase.EVENING -> "вечер: открыт сброс"
                    },
                )
                if (reviewDue) ReviewInvite(settings.weeklyHour, settings.weeklyMinute) { nav.navigateTab("week") }
                Timeline(vm, l, t, today, now, phase, evening, twoWeek)
            }
            HintText("Меняйся тихо: без объявлений и «дня первого». Привычки скучны снаружи и накапливаются со временем.")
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

@Composable
private fun HabitTitle(name: String, anchor: String, size: Int, weight: Int, lh: Double, anchorSize: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(name, style = serif(size, weight, lh), color = Palette.ink)
        if (anchor.isNotBlank()) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Anchor, contentDescription = "Якорь", tint = Palette.ink2, modifier = Modifier.size((anchorSize + 2).dp))
                Text(anchor, style = sans(anchorSize), color = Palette.ink2)
            }
        }
    }
}

/** День не отмечен: крупный номер дня, нить, легенда, «Отметить сегодня». */
@Composable
private fun CycleActive(vm: DzenViewModel, c: CycleStatus, today: LocalDate) {
    val habit = c.habit
    val dialogs = remember { CycleDialogs() }
    var menu by remember { mutableStateOf(false) }
    Sheet(padding = PaddingValues(start = 20.dp, top = 8.dp, end = 8.dp, bottom = 20.dp), gap = 16.dp) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Привычка цикла", style = sans(15), color = Palette.ink2)
            Box {
                RoundIconButton(Icons.Outlined.MoreHoriz, "Ещё", { menu = true }, tint = Palette.ink, iconSize = 24.dp)
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = Palette.surface) {
                    MenuItem("Изменить якорь") { menu = false; dialogs.anchor = true }
                    MenuItem("Проверить автоматизм") { menu = false; dialogs.srbai = true }
                    MenuItem("Прекратить цикл") { menu = false; dialogs.drop = true }
                }
            }
        }
        Column(Modifier.padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            HabitTitle(habit.name, habit.anchor, 28, 400, 1.15, 16)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Column {
                    Text("день", style = sans(15), color = Palette.ink2)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
                        Text("${minOf(c.dayNumber, habit.cycleDays)}", style = serif(64, 400, 1.0), color = Palette.thread)
                        Text("из ${habit.cycleDays}", style = sans(20, lh = 1.6), color = Palette.ink2)
                    }
                }
                BigStat("${c.doneDays}", "отмечено")
                BigStat("${c.returns}", plural(c.returns, "возвращение", "возвращения", "возвращений"))
            }
            CycleThread(cycleBeads(c.days, todayIndex(c.dayNumber, habit.cycleDays), c.doneToday), bead = 22.dp, labelSize = 14)
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                LegendItem(BeadKind.DONE, "отмечено")
                LegendItem(BeadKind.MISSED, "пропуск")
                LegendItem(BeadKind.TODAY, "сегодня")
            }
            if (c.missedYesterday && c.dayNumber > 1) {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Palette.sunken).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        BeadGlyph(BeadKind.MISSED, 16.dp, ground = Palette.sunken)
                        // Пропуск не обнуляет прогресс: так и говорим.
                        Text("Вчера пропуск. Нить не рвётся", style = sans(16), color = Palette.ink)
                    }
                    PillButton(
                        "Отметить вчера",
                        { vm.toggleCheck(habit, today.minusDays(1)) },
                        Modifier.fillMaxWidth(),
                        style = PillStyle.OUTLINE,
                        height = 48.dp,
                        icon = Icons.Outlined.History,
                    )
                }
            }
            PillButton(
                "Отметить сегодня",
                { vm.toggleCheck(habit, today) },
                Modifier.fillMaxWidth(),
                height = 60.dp,
                textSize = 18,
                leading = {
                    Box(Modifier.size(24.dp).clip(CircleShape).background(Palette.onThread), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Palette.thread, modifier = Modifier.size(18.dp))
                    }
                },
            )
        }
    }
    CycleDialogsHost(vm, c, dialogs)
}

@Composable
private fun BigStat(value: String, label: String) {
    Column(Modifier.padding(bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, style = serif(32, 400, 1.0), color = Palette.ink)
        Text(label, style = sans(14), color = Palette.ink2)
    }
}

@Composable
private fun LegendItem(kind: BeadKind, label: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        BeadGlyph(kind, 16.dp)
        Text(label, style = sans(14), color = Palette.ink2)
    }
}

@Composable
private fun MenuItem(text: String, onClick: () -> Unit) {
    DropdownMenuItem(text = { Text(text, style = sans(15), color = Palette.ink) }, onClick = onClick)
}

/** День отмечен: нить, три числа, «отменить» и инструменты цикла. */
@Composable
private fun CycleMarked(vm: DzenViewModel, c: CycleStatus, today: LocalDate) {
    val habit = c.habit
    val dialogs = remember { CycleDialogs() }
    Sheet(padding = PaddingValues(start = 20.dp, top = 22.dp, end = 20.dp, bottom = 18.dp), gap = 14.dp) {
        Text("Привычка цикла · день ${c.dayNumber} из ${habit.cycleDays}", style = sans(13), color = Palette.ink2)
        HabitTitle(habit.name, habit.anchor, 30, 500, 1.12, 14)
        CycleThread(cycleBeads(c.days, todayIndex(c.dayNumber, habit.cycleDays), c.doneToday), bead = 18.dp, labelSize = 13)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SmallStat("${c.doneDays}", plural(c.doneDays, "день сделан", "дня сделано", "дней сделано"))
            SmallStat("${c.returns}", plural(c.returns, "возвращение", "возвращения", "возвращений") + "\nпосле пропуска")
            SmallStat("${c.daysAhead}", plural(c.daysAhead, "день впереди", "дня впереди", "дней впереди"))
        }
        PillButton(
            "Сегодня отмечено · отменить",
            { vm.toggleCheck(habit, today) },
            Modifier.fillMaxWidth(),
            style = PillStyle.TONAL,
            height = 60.dp,
            textSize = 17,
            leading = { BeadGlyph(BeadKind.DONE, 20.dp, ground = Palette.threadSoft, check = false) },
        )
        CycleTools(dialogs)
    }
    CycleDialogsHost(vm, c, dialogs)
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.SmallStat(value: String, label: String) {
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, style = serif(30), color = Palette.ink)
        Text(label, style = sans(12, lh = 1.3), color = Palette.ink2)
    }
}

@Composable
private fun CycleTools(d: CycleDialogs) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
        Tool(Icons.Outlined.Anchor, "Якорь") { d.anchor = true }
        Tool(Icons.Outlined.Speed, "Автоматизм") { d.srbai = true }
        Tool(Icons.Outlined.DoNotDisturbOn, "Прекратить") { d.drop = true }
    }
}

@Composable
private fun Tool(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, contentDescription = null, tint = Palette.ink2, modifier = Modifier.size(22.dp))
        Text(label, style = sans(12), color = Palette.ink2)
    }
}

/** Конец цикла: замкнутая нить и решение — закрепить или продлить. */
@Composable
private fun CycleEnd(vm: DzenViewModel, c: CycleStatus, automaticity: List<AutomaticityCheck>) {
    val habit = c.habit
    val dialogs = remember { CycleDialogs() }
    val last = automaticity.lastOrNull { it.habitId == habit.id }
    Sheet(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Цикл пройден · ${habit.cycleDays} из ${habit.cycleDays}", style = sans(13), color = Palette.ink2)
        BeadRing(cycleBeads(c.days, todayIndex(c.dayNumber, habit.cycleDays), c.doneToday)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("${c.doneDays}", style = serif(44, 500, 1.0), color = Palette.ink)
                Text(
                    plural(c.doneDays, "день сделан", "дня сделано", "дней сделано") + "\n" +
                        "${c.returns} " + plural(c.returns, "возвращение", "возвращения", "возвращений"),
                    style = sans(12, lh = 1.35),
                    color = Palette.ink2,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Text(habit.name, style = serif(24, 500, 1.15), color = Palette.ink, textAlign = TextAlign.Center)
        Text(
            "Видео говорит о 30 днях, исследования — о медиане около двух месяцев с большим разбросом. " +
                "Проверь, стало ли автоматически, и реши сам.",
            style = sans(14, lh = 1.45),
            color = Palette.ink2,
            textAlign = TextAlign.Center,
        )
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Palette.bg)
                .clickable(role = Role.Button) { dialogs.srbai = true }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Speed, contentDescription = null, tint = Palette.thread, modifier = Modifier.size(22.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Проверка автоматизма", style = sans(15, 600), color = Palette.ink)
                Text(
                    "4 утверждения · " + (last?.let { "последняя: ${ruDecimal(it.score())} из 7" } ?: "пара минут"),
                    style = sans(12),
                    color = Palette.ink2,
                )
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = Palette.ink2, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PillButton("Закрепилась", { vm.closeCycle(habit, HabitOutcome.ADOPTED) }, Modifier.weight(1f))
            PillButton("Ещё 30 дней", { vm.extendCycle(habit) }, Modifier.weight(1f), style = PillStyle.OUTLINE)
        }
    }
    CycleDialogsHost(vm, c, dialogs)
}

/** Цикла нет: пустая нить и выбор привычки. */
@Composable
private fun EmptyThread(onChoose: () -> Unit, onCustom: () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Palette.surface)) {
        Image(
            painterResource(R.drawable.empty_thread),
            contentDescription = "Синяя нить с одной бусиной",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(200.dp),
        )
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Одна привычка за раз", style = sans(13), color = Palette.ink2)
            Text("Нить пока пустая", style = serif(30), color = Palette.ink)
            Text(
                "Выбери одну привычку — из видео или свою — и 30, 60 или 90 дней занимайся только ею. " +
                    "Каждый день станет бусиной. Пропуск оставит пустую бусину, но нить не порвётся.",
                style = sans(15, lh = 1.45),
                color = Palette.ink,
            )
            PillButton("Выбрать из 13 привычек", onChoose, Modifier.fillMaxWidth())
            PillButton("Своя привычка", onCustom, Modifier.fillMaxWidth(), style = PillStyle.TEXT, height = 48.dp, textSize = 15)
        }
    }
}

// ---------- Обзор недели (привычка 7) ----------

@Composable
private fun ReviewInvite(hour: Int, minute: Int, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Palette.threadSoft)
            .padding(start = 16.dp, end = 10.dp, top = 14.dp, bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Сегодня обзор недели", style = sans(16, 600), color = Palette.ink)
            Text("по расписанию в ${hhmm(hour, minute)} · 20–30 минут, три вопроса", style = sans(12), color = Palette.ink2)
        }
        PillButton("Открыть", onOpen, height = 40.dp, textSize = 14)
    }
}

// ---------- Лента дня ----------

private enum class StationState { PAST, NOW, LATER }

private data class StationPlan(val morning: StationState, val breaks: StationState, val twoMinute: StationState, val evening: StationState)

private fun plan(phase: DayPhase) = when (phase) {
    DayPhase.MORNING -> StationPlan(StationState.NOW, StationState.LATER, StationState.NOW, StationState.LATER)
    DayPhase.DAY -> StationPlan(StationState.PAST, StationState.NOW, StationState.NOW, StationState.LATER)
    DayPhase.EVENING -> StationPlan(StationState.PAST, StationState.PAST, StationState.PAST, StationState.NOW)
}

@Composable
private fun Timeline(
    vm: DzenViewModel,
    log: DayLog,
    tomorrow: DayLog,
    today: LocalDate,
    now: LocalTime,
    phase: DayPhase,
    evening: LocalTime,
    twoWeek: Int,
) {
    val p = plan(phase)
    // По умолчанию днём раскрыто всё, кроме вечера; вечером — только сброс. Пользователь может переключить.
    val dayOpen = phase != DayPhase.EVENING
    var morningOpen by rememberSaveable(phase) { mutableStateOf(dayOpen) }
    var breaksOpen by rememberSaveable(phase) { mutableStateOf(dayOpen) }
    var twoOpen by rememberSaveable(phase) { mutableStateOf(dayOpen) }
    var eveningOpen by rememberSaveable(phase) { mutableStateOf(!dayOpen) }
    Column {
        Station("Первый час", "до ${Cycle.MORNING_END.hour}:00", p.morning, morningOpen, { morningOpen = !morningOpen }, morningSummary(log), connectTop = false) {
            MorningContent(vm, log, today, Palette.surface)
        }
        if (phase == DayPhase.DAY) NowMarker(now)
        Station(
            "Отдых по плану",
            "2 × 20 минут",
            p.breaks,
            breaksOpen,
            { breaksOpen = !breaksOpen },
            breaksSummary(log, tomorrow),
            connectTop = phase != DayPhase.DAY,
        ) {
            BreaksContent(vm, log, tomorrow, today, now, Palette.surface)
        }
        Station("Правило двух минут", "весь день", p.twoMinute, twoOpen, { twoOpen = !twoOpen }, "${log.twoMinuteCount} сегодня · $twoWeek за неделю") {
            TwoMinuteContent(vm, log, today, twoWeek, Palette.surface, Palette.bg)
        }
        Station(
            "Вечерний сброс",
            hhmm(evening.hour, evening.minute),
            p.evening,
            eveningOpen,
            { eveningOpen = !eveningOpen },
            eveningSummary(log),
            last = true,
        ) {
            EveningContent(vm, log, today, Palette.surface)
        }
    }
}

private fun morningSummary(log: DayLog): String {
    val tasks = listOf(log.p1 to log.p1Done, log.p2 to log.p2Done, log.p3 to log.p3Done).filter { it.first.isNotBlank() }
    val phone = if (log.phoneFreeMorning) "Без телефона ✓" else "Без телефона —"
    val deeds = if (tasks.isEmpty()) "дела не записаны" else "дела: ${tasks.count { it.second }} из ${tasks.size}"
    return "$phone · $deeds"
}

private fun breaksSummary(log: DayLog, tomorrow: DayLog): String {
    val todayTimes = listOf(log.break1 to log.break1Done, log.break2 to log.break2Done)
        .filter { it.first.isNotEmpty() }
        .joinToString(" ") { (t, done) -> if (done) "$t ✓" else t }
    val tomorrowTimes = listOf(tomorrow.break1, tomorrow.break2).filter { it.isNotEmpty() }
    val first = if (todayTimes.isEmpty()) "Сегодня не поставлены" else "Сегодня $todayTimes"
    val second = if (tomorrowTimes.isEmpty()) "завтра не поставлены" else "завтра ${tomorrowTimes.joinToString(" и ")}"
    return "$first · $second"
}

private fun eveningSummary(log: DayLog): String = listOf(
    "Порядок" to log.resetPhysical,
    "список на завтра" to log.resetDump,
    "экраны" to log.screensOff,
).joinToString(" · ") { (t, done) -> if (done) "$t ✓" else t }

/** Станция ленты: бусина на нити, заголовок со временем, раскрывающееся содержимое. */
@Composable
private fun Station(
    title: String,
    time: String,
    state: StationState,
    expanded: Boolean,
    onToggle: () -> Unit,
    summary: String,
    last: Boolean = false,
    connectTop: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = beadColors(Palette.bg)
    val ink2 = Palette.ink2
    Row(
        Modifier.fillMaxWidth().drawBehind {
            val x = 12.dp.toPx()
            val cy = 24.dp.toPx()
            val d = 16.dp.toPx()
            // Нить идёт от станции к станции; над первой станцией и после отметки «сейчас» её нет.
            if (connectTop) drawLine(colors.thread, Offset(x, 0f), Offset(x, cy - d / 2), 1.4.dp.toPx())
            if (!last) drawLine(colors.thread, Offset(x, cy + d / 2), Offset(x, size.height), 1.4.dp.toPx())
            val c = Offset(x, cy)
            when (state) {
                StationState.PAST -> fullBead(c, d, colors)
                StationState.NOW -> hollowBead(c, d, colors.ground, colors.thread, 2.dp.toPx())
                StationState.LATER -> hollowBead(c, d, colors.ground, ink2, 1.2.dp.toPx())
            }
        },
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(Modifier.width(24.dp))
        Column(Modifier.weight(1f).padding(bottom = 22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onToggle),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, style = sans(18, 600), color = Palette.ink, modifier = Modifier.weight(1f, fill = false))
                    Text(time, style = sans(15), color = Palette.ink2, maxLines = 1)
                }
                Icon(
                    if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) "Свернуть" else "Развернуть",
                    tint = Palette.ink2,
                    modifier = Modifier.size(24.dp),
                )
            }
            if (expanded) content() else Text(summary, style = sans(15, lh = 1.4), color = Palette.ink2)
        }
    }
}

@Composable
private fun NowMarker(now: LocalTime) {
    Row(Modifier.fillMaxWidth().padding(bottom = 18.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(24.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(14.dp, 2.dp).clip(RoundedCornerShape(1.dp)).background(Palette.ink))
        }
        Text("${hhmm(now.hour, now.minute)} — сейчас", style = sans(14, 600), color = Palette.ink)
    }
}

/** Без цикла: компактный список станций в одной карточке, каждая раскрывается. */
@Composable
private fun MiniStations(
    vm: DzenViewModel,
    log: DayLog,
    tomorrow: DayLog,
    today: LocalDate,
    now: LocalTime,
    evening: LocalTime,
    twoWeek: Int,
) {
    var open by rememberSaveable { mutableIntStateOf(-1) }
    val rows = listOf(
        "Первый час" to "до ${Cycle.MORNING_END.hour}:00 · без телефона и три дела",
        "Отдых по плану" to "два перерыва по 20 минут",
        "Правило двух минут" to "весь день · короткое дело — сразу",
        "Вечерний сброс" to "${hhmm(evening.hour, evening.minute)} · четыре шага",
    )
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Palette.surface).padding(horizontal = 16.dp, vertical = 4.dp)) {
        rows.forEachIndexed { i, (title, sub) ->
            if (i > 0) Divider()
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button) { open = if (open == i) -1 else i }.padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BeadGlyph(BeadKind.MISSED, 12.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(title, style = sans(15, 500), color = Palette.ink)
                    Text(sub, style = sans(12), color = Palette.ink2)
                }
                Icon(
                    if (open == i) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = Palette.ink2,
                    modifier = Modifier.size(20.dp),
                )
            }
            if (open == i) {
                Column(Modifier.padding(bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    when (i) {
                        0 -> MorningContent(vm, log, today, Palette.bg)
                        1 -> BreaksContent(vm, log, tomorrow, today, now, Palette.bg)
                        2 -> TwoMinuteContent(vm, log, today, twoWeek, Palette.bg, Palette.surface)
                        else -> EveningContent(vm, log, today, Palette.bg)
                    }
                }
            }
        }
    }
}

// ---------- Привычка 1: первый час ----------

@Composable
private fun MorningContent(vm: DzenViewModel, log: DayLog, date: LocalDate, card: Color) {
    CheckRow("Первые 30 минут — без телефона", log.phoneFreeMorning, { v -> vm.updateDay(date) { it.copy(phoneFreeMorning = v) } })
    Text("Три главных дела", style = sans(14), color = Palette.ink2)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(card).padding(horizontal = 14.dp, vertical = 4.dp)) {
        PriorityRow(1, log.p1, log.p1Done, { t -> vm.updateDay(date) { it.copy(p1 = t, p1Done = it.p1Done && t.isNotBlank()) } }) { d -> vm.updateDay(date) { it.copy(p1Done = d) } }
        PriorityRow(2, log.p2, log.p2Done, { t -> vm.updateDay(date) { it.copy(p2 = t, p2Done = it.p2Done && t.isNotBlank()) } }) { d -> vm.updateDay(date) { it.copy(p2Done = d) } }
        PriorityRow(3, log.p3, log.p3Done, { t -> vm.updateDay(date) { it.copy(p3 = t, p3Done = it.p3Done && t.isNotBlank()) } }) { d -> vm.updateDay(date) { it.copy(p3Done = d) } }
    }
}

/** Дело дня: отметка и текст прямо в строке. Отметить можно, только когда дело записано. */
@Composable
private fun PriorityRow(n: Int, text: String, done: Boolean, onText: (String) -> Unit, onDone: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(38.dp, 48.dp).clip(RoundedCornerShape(8.dp)).clickable(enabled = text.isNotBlank(), role = Role.Checkbox) { onDone(!done) },
            contentAlignment = Alignment.CenterStart,
        ) {
            DzenCheckbox(done)
        }
        SyncedInline(
            initial = text,
            placeholder = "Дело $n",
            onSave = onText,
            color = if (done) Palette.ink2 else Palette.ink,
            modifier = Modifier.weight(1f),
        )
    }
}

// ---------- Привычка 5: отдых по плану ----------

private enum class BreakSlot { T1, T2, M1, M2 }

@Composable
private fun BreaksContent(vm: DzenViewModel, log: DayLog, tomorrow: DayLog, today: LocalDate, now: LocalTime, card: Color) {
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
    SlotRow("Сегодня") {
        BreakSlotView(log.break1, log.break1Done, 1, true, now, card, Modifier.weight(1f), { picking = BreakSlot.T1 }, { setDone(BreakSlot.T1, it) }, { set(BreakSlot.T1, "") })
        BreakSlotView(log.break2, log.break2Done, 2, true, now, card, Modifier.weight(1f), { picking = BreakSlot.T2 }, { setDone(BreakSlot.T2, it) }, { set(BreakSlot.T2, "") })
    }
    SlotRow("Завтра") {
        BreakSlotView(tomorrow.break1, false, 1, false, now, card, Modifier.weight(1f), { picking = BreakSlot.M1 }, {}, { set(BreakSlot.M1, "") })
        BreakSlotView(tomorrow.break2, false, 2, false, now, card, Modifier.weight(1f), { picking = BreakSlot.M2 }, {}, { set(BreakSlot.M2, "") })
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
private fun SlotRow(label: String, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = sans(14), color = Palette.ink2, modifier = Modifier.width(62.dp))
        content()
    }
}

/**
 * Слот перерыва. Пустой — пунктир «+ время». Сегодняшний поставленный открывает меню: был / время / убрать.
 * Завтрашний — сразу выбор времени.
 */
@Composable
private fun BreakSlotView(
    time: String,
    done: Boolean,
    index: Int,
    isToday: Boolean,
    now: LocalTime,
    card: Color,
    modifier: Modifier,
    onPick: () -> Unit,
    onDone: (Boolean) -> Unit,
    onClear: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(16.dp)
    val empty = time.isEmpty()
    val dash = Palette.lineStrong
    val sub = when {
        empty -> if (index == 1) "первый перерыв" else "второй перерыв"
        !isToday -> "поставлено"
        done -> "был"
        else -> {
            val t = runCatching { LocalTime.parse(time) }.getOrNull()
            if (t != null && t.isAfter(now)) "через ${formatMinutes(Duration.between(now, t).toMinutes().toInt().coerceAtLeast(1))}" else "прошёл · отметить"
        }
    }
    Box(modifier) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(if (done) Palette.threadSoft else if (empty) Color.Transparent else card)
                .then(
                    if (empty) {
                        Modifier.drawBehind {
                            val w = 1.5.dp.toPx()
                            drawRoundRect(
                                dash,
                                topLeft = Offset(w / 2, w / 2),
                                size = Size(size.width - w, size.height - w),
                                cornerRadius = CornerRadius(16.dp.toPx()),
                                style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))),
                            )
                        }
                    } else {
                        Modifier
                    },
                )
                .clickable(role = Role.Button) { if (empty || !isToday) onPick() else menu = true }
                .padding(horizontal = 11.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                when {
                    empty -> Icon(Icons.Rounded.Add, contentDescription = null, tint = Palette.ink2, modifier = Modifier.size(16.dp))
                    done -> Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = Palette.thread, modifier = Modifier.size(16.dp))
                }
                Text(if (empty) "время" else time, style = sans(17, 600), color = if (empty) Palette.ink2 else Palette.ink)
            }
            Text(sub, style = sans(13), color = Palette.ink2, maxLines = 1)
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = Palette.surface) {
            MenuItem(if (done) "Не был" else "Был") { menu = false; onDone(!done) }
            MenuItem("Изменить время") { menu = false; onPick() }
            MenuItem("Убрать") { menu = false; onClear() }
        }
    }
}

// ---------- Привычка 10: правило двух минут ----------

@Composable
private fun TwoMinuteContent(vm: DzenViewModel, log: DayLog, date: LocalDate, week: Int, card: Color, minusBg: Color) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(card).padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("${log.twoMinuteCount} сделано сразу", style = sans(17, 600), color = Palette.ink)
            Text("$week за неделю", style = sans(14), color = Palette.ink2)
        }
        RoundIconButton(
            Icons.Rounded.Remove,
            "Минус один",
            { vm.updateDay(date) { it.copy(twoMinuteCount = (it.twoMinuteCount - 1).coerceAtLeast(0)) } },
            background = minusBg,
            tint = Palette.ink,
            iconSize = 24.dp,
            enabled = log.twoMinuteCount > 0,
        )
        RoundIconButton(
            Icons.Rounded.Add,
            "Плюс один",
            { vm.updateDay(date) { it.copy(twoMinuteCount = it.twoMinuteCount + 1) } },
            background = Palette.thread,
            tint = Palette.onThread,
            iconSize = 24.dp,
        )
    }
}

// ---------- Привычка 8: вечерний сброс ----------

@Composable
private fun EveningContent(vm: DzenViewModel, log: DayLog, date: LocalDate, card: Color) {
    HintText("15–20 минут. Утро определяется вечером: конкретный список на завтра помогает быстрее уснуть.", size = 14)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(card).padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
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
            fill = if (card == Palette.bg) Palette.surface else Palette.bg,
            textStyle = sans(15, lh = 1.4),
        )
        StepRow("Экраны выключены", "за 30+ минут до сна, телефон не в постели — можно отметить утром", log.screensOff) { v ->
            vm.updateDay(date) { it.copy(screensOff = v) }
        }
    }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(card).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("Тихое одобрение", style = serif(18), color = Palette.ink)
        SyncedInline(
            initial = log.quietApproval,
            placeholder = "Что сегодня было сделано хорошо — для себя",
            onSave = { t -> vm.updateDay(date) { it.copy(quietApproval = t) } },
            singleLine = false,
            textStyle = sans(15, lh = 1.4),
            modifier = Modifier.fillMaxWidth(),
        )
        Text("Для себя. Единственное одобрение, которое имеет значение.", style = sans(12), color = Palette.ink2)
    }
}

@Composable
private fun StepRow(title: String, hint: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    CheckRow(title, checked, onChange, hint = hint, textStyle = sans(15, 500), minHeight = 0.dp, boxSize = 22.dp)
}
