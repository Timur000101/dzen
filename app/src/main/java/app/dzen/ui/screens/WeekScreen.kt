package app.dzen.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import app.dzen.data.SessionKind
import app.dzen.data.WeeklyReview
import app.dzen.domain.Cycle
import app.dzen.domain.WeaveDay
import app.dzen.domain.WeekFacts
import app.dzen.ui.BeadColors
import app.dzen.ui.Divider
import app.dzen.ui.DzenSwitch
import app.dzen.ui.DzenViewModel
import app.dzen.ui.FieldBox
import app.dzen.ui.HintText
import app.dzen.ui.InlineField
import app.dzen.ui.PageHeader
import app.dzen.ui.Palette
import app.dzen.ui.PillButton
import app.dzen.ui.RoundIconButton
import app.dzen.ui.SectionHeader
import app.dzen.ui.Sheet
import app.dzen.ui.TabPage
import app.dzen.ui.beadColors
import app.dzen.ui.formatMinutes
import app.dzen.ui.fullBead
import app.dzen.ui.hhmm
import app.dzen.ui.hollowBead
import app.dzen.ui.ruDayOfWeek
import app.dzen.ui.ruDayOfWeekAcc
import app.dzen.ui.ruRange
import app.dzen.ui.theme.sans
import app.dzen.ui.theme.serif
import java.time.LocalDate

/** Четыре вопроса привычки 13 — дословно по смыслу из видео. */
val honestyQuestions = listOf(
    "Двигаюсь ли я к тому, что, по своим словам, хочу?",
    "Трачу ли я время на важное — или заполняю часы, чтобы чувствовать себя занятым?",
    "Избегаю ли я того, что нужно встретить?",
    "Есть ли паттерн, которого я делаю вид, что не существует?",
)

@Composable
fun WeekScreen(vm: DzenViewModel, nav: NavController, outer: PaddingValues) {
    val today by vm.today.collectAsStateWithLifecycle()
    val weekly by vm.weekly.collectAsStateWithLifecycle()
    val facts by vm.weekFacts.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val days by vm.days.collectAsStateWithLifecycle()
    val checks by vm.checks.collectAsStateWithLifecycle()
    val habit by vm.activeHabit.collectAsStateWithLifecycle()
    val weekStart = Cycle.weekStart(today)

    TabPage(outer) {
        PageHeader("Неделя", ruRange(weekStart, weekStart.plusDays(6)))
        val all = weekly ?: return@TabPage
        val existing = all.firstOrNull { it.weekStart == weekStart.toString() }
        val past = all.filter { it.weekStart != weekStart.toString() }

        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Palette.threadSoft)
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val time = hhmm(settings.weeklyHour, settings.weeklyMinute)
                Text(
                    when {
                        existing != null -> "Обзор недели сохранён"
                        today.dayOfWeek.value == settings.weeklyDay -> "Сегодня обзор · ${ruDayOfWeek(settings.weeklyDay)}, $time"
                        else -> "Обзор — в ${ruDayOfWeekAcc(settings.weeklyDay)}, $time"
                    },
                    style = sans(15, 600),
                    color = Palette.ink,
                )
                Text(
                    "20–30 минут, три вопроса · обзоров в ${today.year}: ${Cycle.reviewsInYear(all, today.year)}",
                    style = sans(12),
                    color = Palette.ink2,
                )
            }
            RoundIconButton(Icons.Outlined.EditCalendar, "Время обзора", { nav.navigate("settings") }, size = 44.dp, tint = Palette.thread)
        }

        val d = days
        val f = facts
        if (d != null && f != null) {
            Weave(Cycle.weekWeave(weekStart, today, d, checks, habit?.id), f)
        }

        key(weekStart) {
            ReviewForm(weekStart, existing, onSave = vm::saveWeekly)
        }

        if (past.isNotEmpty()) {
            Column(Modifier.padding(top = 8.dp)) {
                SectionHeader("Прошлые обзоры", size = 22)
                past.forEach { PastReview(it) }
            }
        }
    }
}

// ---------- Ткань недели ----------

private enum class Mark { FULL, HALF, EMPTY, FUTURE }

private class WeaveRow(val label: String, val marks: List<Mark>?, val numbers: List<Int?>?, val total: String)

@Composable
private fun Weave(week: List<WeaveDay>, f: WeekFacts) {
    val elapsed = f.daysElapsed
    fun marks(pick: (WeaveDay) -> Boolean) = week.map { if (it.future) Mark.FUTURE else if (pick(it)) Mark.FULL else Mark.EMPTY }
    val rows = listOf(
        WeaveRow("Утро без телефона", marks { it.phoneFree }, null, "${f.phoneFreeMornings}/$elapsed"),
        WeaveRow("Три дела", marks { it.priorities }, null, "${f.prioritiesSet}/$elapsed"),
        WeaveRow("Привычка цикла", marks { it.cycle }, null, "${f.cycleDays}/$elapsed"),
        WeaveRow(
            "Перерывы",
            week.map {
                when {
                    it.future -> Mark.FUTURE
                    it.breaks >= 2 -> Mark.FULL
                    it.breaks == 1 -> Mark.HALF
                    else -> Mark.EMPTY
                }
            },
            null,
            "${f.breaksTaken}",
        ),
        WeaveRow("Двухминутки", null, week.map { if (it.future) null else it.twoMinute }, "${f.twoMinute}"),
        WeaveRow("Вечерний сброс", marks { it.reset }, null, "${f.eveningResets}/$elapsed"),
        WeaveRow("Экраны до сна", marks { it.screensOff }, null, "${f.screensOff}/$elapsed"),
    )
    val colors = beadColors()
    val thread = Palette.thread

    Sheet(padding = PaddingValues(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 16.dp), gap = 4.dp) {
        SectionHeader("Ткань недели", Modifier.padding(bottom = 8.dp), size = 22, hint = "из записей, не по ощущениям")
        Row(Modifier.fillMaxWidth().padding(bottom = 4.dp).drawBehind { weft(thread) }, verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(LABEL))
            val letters = listOf("П", "В", "С", "Ч", "П", "С", "В")
            week.forEachIndexed { i, day ->
                Column(Modifier.width(CELL), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(letters[i], style = sans(11, 600), color = Palette.ink2)
                    Text("${day.date.dayOfMonth}", style = sans(10), color = Palette.ink2)
                }
            }
        }
        rows.forEach { row ->
            Row(
                Modifier.fillMaxWidth().height(32.dp).then(if (row.marks != null) Modifier.drawBehind { weft(thread) } else Modifier)
                    .semantics(mergeDescendants = true) { contentDescription = "${row.label}: ${row.total}" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(row.label, style = sans(12.5f), color = Palette.ink, modifier = Modifier.width(LABEL), maxLines = 1)
                if (row.marks != null) {
                    row.marks.forEach { MarkCell(it, colors) }
                } else {
                    row.numbers.orEmpty().forEach { n ->
                        Box(Modifier.width(CELL).height(32.dp), contentAlignment = Alignment.Center) {
                            Text(
                                when (n) {
                                    null -> ""
                                    0 -> "·"
                                    else -> "$n"
                                },
                                style = sans(13, 600),
                                color = if (n != null && n > 0) Palette.thread else Palette.ink2,
                            )
                        }
                    }
                }
                Text(row.total, style = sans(12, 600), color = Palette.ink2, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
            }
        }
        val line = Palette.line
        Column(
            Modifier.fillMaxWidth().drawBehind { drawLine(line, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx()) }.padding(top = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val timer = SessionKind.entries.mapNotNull { k -> f.minutes[k]?.takeIf { it > 0 }?.let { "${k.title.lowercase()} ${formatMinutes(it)}" } }
            Text(
                if (timer.isEmpty()) "Таймер: сессий не было" else "Таймер: " + timer.joinToString(" · "),
                style = sans(13, lh = 1.4),
                color = Palette.ink,
            )
            Text(
                "Изменений среды: ${f.envChanges} · перерывы: полная бусина — оба, половина — один",
                style = sans(12, lh = 1.4),
                color = Palette.ink2,
            )
        }
    }
}

private val LABEL = 118.dp
private val CELL = 26.dp

/** Уток — нить, протянутая через ячейки дней. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.weft(color: androidx.compose.ui.graphics.Color) {
    val x0 = LABEL.toPx() + 6.dp.toPx()
    val x1 = LABEL.toPx() + CELL.toPx() * 7 - 6.dp.toPx()
    val y = size.height / 2
    drawLine(color, Offset(x0, y), Offset(x1, y), 1.dp.toPx())
}

@Composable
private fun MarkCell(mark: Mark, colors: BeadColors) {
    val ink2 = Palette.ink2
    val line = Palette.line
    Canvas(Modifier.width(CELL).height(32.dp)) {
        val c = Offset(size.width / 2, size.height / 2)
        when (mark) {
            Mark.FULL -> fullBead(c, 15.dp.toPx(), colors)
            Mark.EMPTY -> hollowBead(c, 11.dp.toPx(), colors.ground, ink2, 1.1.dp.toPx())
            Mark.HALF -> {
                val d = 15.dp.toPx()
                hollowBead(c, d, colors.ground, colors.thread, 1.3.dp.toPx())
                drawArc(colors.thread, 90f, 180f, useCenter = true, topLeft = Offset(c.x - d / 2, c.y - d / 2), size = Size(d, d))
            }
            Mark.FUTURE -> drawCircle(line, radius = 2.dp.toPx(), center = c)
        }
    }
}

// ---------- Обзор (привычки 7, 12, 13) ----------

@Composable
private fun ReviewForm(weekStart: LocalDate, existing: WeeklyReview?, onSave: (WeeklyReview) -> Unit) {
    var worked by rememberSaveable { mutableStateOf(existing?.worked.orEmpty()) }
    var didnt by rememberSaveable { mutableStateOf(existing?.didnt.orEmpty()) }
    var adjust by rememberSaveable { mutableStateOf(existing?.adjust.orEmpty()) }
    var honesty by rememberSaveable { mutableIntStateOf(existing?.honestyIndex ?: -1) }
    var honestyNote by rememberSaveable { mutableStateOf(existing?.honestyNote.orEmpty()) }
    var walk by rememberSaveable { mutableStateOf(existing?.soloWalk ?: false) }
    var saved by remember { mutableStateOf(false) }
    fun edit(block: () -> Unit) {
        block()
        saved = false
    }

    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader("Три вопроса", size = 22, hint = "привычка 7")
        HintText("Цель — следующий шаг, а не самокопание.")
        val fieldStyle = sans(15, lh = 1.4)
        FieldBox(worked, { v -> edit { worked = v } }, "Что сработало", minLines = 2, fill = Palette.surface, textStyle = fieldStyle)
        FieldBox(didnt, { v -> edit { didnt = v } }, "Что не сработало", minLines = 2, fill = Palette.surface, textStyle = fieldStyle)
        FieldBox(adjust, { v -> edit { adjust = v } }, "Что скорректирую", minLines = 2, fill = Palette.surface, textStyle = fieldStyle)
    }

    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader("Честность в тишине", size = 22, hint = "привычка 13")
        HintText(
            "Выбери один вопрос и посиди с ним, не торопясь. Думай конкретно: что происходит и какой следующий шаг, а не бесконечное «почему». " +
                "Записывать не обязательно.",
        )
        val colors = beadColors(Palette.surface)
        val selectedColors = beadColors(Palette.threadSoft)
        val ink2 = Palette.ink2
        honestyQuestions.forEachIndexed { i, q ->
            val selected = honesty == i
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (selected) Palette.threadSoft else Palette.surface)
                    .selectable(selected = selected, role = Role.RadioButton) { edit { honesty = if (selected) -1 else i } }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Canvas(Modifier.padding(top = 2.dp).size(16.dp)) {
                        val c = Offset(size.width / 2, size.height / 2)
                        if (selected) fullBead(c, size.width, selectedColors) else hollowBead(c, size.width - 1.3.dp.toPx(), colors.ground, ink2, 1.3.dp.toPx())
                    }
                    Text(q, style = sans(15, if (selected) 500 else 400, lh = 1.35), color = Palette.ink, modifier = Modifier.weight(1f))
                }
                if (selected) {
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Palette.surface).padding(horizontal = 12.dp, vertical = 10.dp)) {
                        InlineField(
                            honestyNote,
                            { v -> edit { honestyNote = v } },
                            "Если хочется — одна строка",
                            Modifier.fillMaxWidth(),
                            textStyle = sans(14),
                        )
                    }
                }
            }
        }
    }

    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Palette.surface)
            .clickable(role = Role.Switch) { edit { walk = !walk } }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Была прогулка в одиночестве", style = sans(15, 500), color = Palette.ink)
            Text("привычка 12 · без наушников, в примере — около двух часов", style = sans(12, lh = 1.3), color = Palette.ink2)
        }
        DzenSwitch(walk, { v -> edit { walk = v } })
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        PillButton(
            if (existing != null) "Обновить обзор" else "Сохранить обзор",
            {
                onSave(
                    WeeklyReview(
                        weekStart = weekStart.toString(),
                        worked = worked.trim(),
                        didnt = didnt.trim(),
                        adjust = adjust.trim(),
                        honestyIndex = honesty,
                        honestyNote = if (honesty >= 0) honestyNote.trim() else "",
                        soloWalk = walk,
                        createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                    ),
                )
                saved = true
            },
            Modifier.fillMaxWidth(),
            height = 58.dp,
            textSize = 17,
        )
        if (saved) Text("Обзор сохранён", style = sans(13, 500), color = Palette.thread)
    }
}

@Composable
private fun PastReview(r: WeeklyReview) {
    var open by remember { mutableStateOf(false) }
    val start = LocalDate.parse(r.weekStart)
    Column(Modifier.fillMaxWidth().clickable { open = !open }) {
        Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(ruRange(start, start.plusDays(6), short = true), style = sans(12), color = Palette.ink2)
            val body = sans(15, lh = 1.35)
            if (r.adjust.isNotBlank()) Text("Корректировка: ${r.adjust}", style = body, color = Palette.ink, maxLines = if (open) Int.MAX_VALUE else 2)
            if (open) {
                if (r.worked.isNotBlank()) Text("Сработало: ${r.worked}", style = body, color = Palette.ink)
                if (r.didnt.isNotBlank()) Text("Не сработало: ${r.didnt}", style = body, color = Palette.ink)
                if (r.honestyIndex in honestyQuestions.indices) {
                    HintText("Вопрос: ${honestyQuestions[r.honestyIndex]}")
                    if (r.honestyNote.isNotBlank()) Text(r.honestyNote, style = body, color = Palette.ink)
                }
                if (r.soloWalk) HintText("Была прогулка в одиночестве")
            }
        }
        Divider()
    }
}
