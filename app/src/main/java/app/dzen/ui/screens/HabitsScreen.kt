package app.dzen.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import app.dzen.data.Habit
import app.dzen.data.HabitCheck
import app.dzen.data.HabitOutcome
import app.dzen.domain.Cycle
import app.dzen.domain.CycleStatus
import app.dzen.ui.DayGrid
import app.dzen.ui.Divider
import app.dzen.ui.DzenViewModel
import app.dzen.ui.Habits
import app.dzen.ui.HintText
import app.dzen.ui.Lucide
import app.dzen.ui.MiniRing
import app.dzen.ui.Nebula
import app.dzen.ui.Orb
import app.dzen.ui.PageHeader
import app.dzen.ui.PillButton
import app.dzen.ui.PillStyle
import app.dzen.ui.Section
import app.dzen.ui.SettingsButton
import app.dzen.ui.Sheet
import app.dzen.ui.TabPage
import app.dzen.ui.Tag
import app.dzen.ui.VideoHabit
import app.dzen.ui.cycleBeads
import app.dzen.ui.navigateTab
import app.dzen.ui.ruDecimal
import app.dzen.ui.ruMonthName
import app.dzen.ui.ruRange
import app.dzen.ui.theme.Palette
import app.dzen.ui.theme.display
import app.dzen.ui.theme.sans
import app.dzen.ui.todayIndex
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun HabitsScreen(vm: DzenViewModel, nav: NavController, outer: PaddingValues) {
    val habits by vm.habits.collectAsStateWithLifecycle()
    val checks by vm.checks.collectAsStateWithLifecycle()
    val automaticity by vm.automaticity.collectAsStateWithLifecycle()
    val cycle by vm.cycle.collectAsStateWithLifecycle()
    var starting by remember { mutableStateOf<VideoHabit?>(null) }
    var startingCustom by remember { mutableStateOf(false) }
    var openHabit by rememberSaveable { mutableIntStateOf(-1) }

    TabPage(outer, Nebula.Violet) {
        PageHeader("13 привычек") { SettingsButton { nav.navigate("settings") } }
        val c = cycle
        if (c != null) {
            CurrentCycle(c) { nav.navigateTab("day") }
        } else {
            NoCycle { startingCustom = true }
            HintText(Habits.howTo)
        }

        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Habits.all.forEach { h ->
                HabitCard(
                    h = h,
                    expanded = openHabit == h.n,
                    onToggle = { openHabit = if (openHabit == h.n) -1 else h.n },
                    activeName = c?.habit?.name,
                    onStart = { starting = h },
                )
            }
        }

        val closed = habits.filter { it.closedDate != null }.reversed()
        if (closed.isNotEmpty()) {
            Section("Пройденные циклы", "${closed.size}", gap = 8.dp) {
                closed.forEach { h -> PastCycle(h, checks, automaticity.lastOrNull { it.habitId == h.id }?.score()) }
            }
        }

        FoldedSection("Чего приложение не утверждает", "${Habits.myths.size}") { Myths() }
        FoldedSection("Общая мысль видео", null) {
            Sheet {
                Habits.principles.forEach { (title, text) ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(title, style = sans(16, 600), color = Palette.text)
                        Text(text, style = sans(15, lh = 1.45), color = Palette.body)
                    }
                }
            }
        }
        FoldedSection("Источники", "${Habits.sources.size}") { Sources() }
    }

    starting?.let { h ->
        StartCycleSheet(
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
        StartCycleSheet(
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

/** Справочный раздел внизу страницы: свёрнут, пока не понадобится. */
@Composable
private fun FoldedSection(title: String, hint: String?, content: @Composable ColumnScope.() -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    Section(title, hint, open, { open = !open }, content = content)
}

/** Идущий цикл: дни плитками. Нажатие ведёт на «Сегодня». */
@Composable
private fun CurrentCycle(c: CycleStatus, onOpen: () -> Unit) {
    val days = c.habit.cycleDays
    Sheet(
        Modifier.clip(RoundedCornerShape(28.dp)).clickable(role = Role.Button, onClick = onOpen),
        nebula = Nebula.Card,
        radius = 28.dp,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Сейчас в цикле", style = sans(13), color = Palette.onColor)
                Text(c.habit.name, style = display(20, lh = 1.3), color = Color.White)
            }
            Text("${minOf(c.dayNumber, days)} / $days", style = display(28, 500), color = Color.White, maxLines = 1, softWrap = false)
        }
        DayGrid(cycleBeads(c.days, todayIndex(c.dayNumber, days), c.doneToday))
    }
}

@Composable
private fun NoCycle(onCustom: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Palette.card)
            .clickable(role = Role.Button, onClick = onCustom)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Orb(Lucide.Orbit, Palette.violet, size = 48.dp, iconSize = 22.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Цикла сейчас нет · своя привычка", style = sans(16, 600), color = Palette.text)
            Text("или выбери одну из 13 ниже", style = sans(13), color = Palette.muted)
        }
    }
}

/** Привычка из видео: в списке — имя и суть, внутри — практика, исследования и японский образ. */
@Composable
private fun HabitCard(h: VideoHabit, expanded: Boolean, onToggle: () -> Unit, activeName: String?, onStart: () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Palette.card)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onToggle)
                .semantics { stateDescription = if (expanded) "раскрыто" else "свёрнуто" }
                .padding(start = 12.dp, top = 12.dp, end = 14.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Orb(h.icon, h.color)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(h.short, style = sans(16, 600), color = Palette.text)
                Text(h.gist, style = sans(13), color = Palette.muted)
            }
            Text("${h.n}", style = display(20, 400), color = Palette.faint)
        }
        if (expanded) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                HintText("«${h.title}» · ${h.time} в видео\n${h.where}", size = 13)
                Block("Видео говорит", h.video)
                Block("Что делать", h.practice)
                Block("Что говорят исследования", h.evidence) { Tag(h.verdict.label, h.verdict.color) }
                Block("Японский образ: ${h.metaphor}", h.metaphorNote) { Tag(h.accuracy.label, h.accuracy.color) }
                PillButton("Сделать привычкой цикла", onStart, Modifier.fillMaxWidth(), height = 52.dp, icon = Lucide.Play, enabled = activeName == null)
                if (activeName != null) HintText("Одна за раз: начать можно, когда закончится цикл «$activeName».", size = 13)
            }
        }
    }
}

@Composable
private fun Block(title: String, text: String, tag: (@Composable () -> Unit)? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = sans(13, 600), color = Palette.muted, modifier = Modifier.weight(1f, fill = false))
            tag?.invoke()
        }
        Text(text, style = sans(15, lh = 1.45), color = Palette.body)
    }
}

@Composable
private fun PastCycle(h: Habit, checks: List<HabitCheck>, score: Double?) {
    val start = LocalDate.parse(h.startDate)
    val end = h.closedDate?.let(LocalDate::parse) ?: start
    val status = Cycle.status(h, checks, end)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Palette.card).padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MiniRing(cycleBeads(status.days, todayIndex = -1, doneToday = false), status.doneDays)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(h.name, style = sans(17, 600), color = Palette.text)
            val period = if (YearMonth.from(start) == YearMonth.from(end)) ruMonthName(start) else ruRange(start, end, short = true)
            Text("$period · ${status.doneDays} из ${h.cycleDays}", style = sans(13), color = Palette.muted)
            val verdict = listOfNotNull(
                when (h.outcome) {
                    HabitOutcome.ADOPTED -> "Закрепилась"
                    HabitOutcome.DROPPED -> "Не подошла"
                    null -> null
                },
                score?.let { "автоматизм ${ruDecimal(it)} из 7" },
            )
            if (verdict.isNotEmpty()) {
                Text(
                    verdict.joinToString(" · "),
                    style = sans(13, 600),
                    color = if (h.outcome == HabitOutcome.ADOPTED) Palette.green else Palette.muted,
                )
            }
        }
    }
}

/** Утверждения видео, которые не подтвердились: первые три сразу, остальные по кнопке. */
@Composable
private fun Myths() {
    val n = Habits.myths.size
    var all by rememberSaveable { mutableStateOf(false) }
    HintText("Утверждения видео, которые не подтвердились.")
    Sheet {
        (if (all) Habits.myths else Habits.myths.take(3)).forEachIndexed { i, (claim, fact) ->
            if (i > 0) Divider()
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(claim, style = sans(14), color = Palette.muted)
                Text(fact, style = sans(15, lh = 1.45), color = Palette.body)
            }
        }
        if (!all && n > 3) {
            PillButton("Ещё ${n - 3}", { all = true }, Modifier.fillMaxWidth(), style = PillStyle.RAISE, height = 48.dp, icon = Lucide.ChevronDown)
        }
    }
}

@Composable
private fun Sources() {
    val uri = LocalUriHandler.current
    Sheet(padding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), gap = 0.dp) {
        Habits.sources.forEachIndexed { i, (label, url) ->
            if (i > 0) Divider()
            Text(
                label,
                style = sans(14, lh = 1.4),
                color = Palette.violetText,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { runCatching { uri.openUri(url) } }
                    .padding(vertical = 12.dp),
            )
        }
    }
}
