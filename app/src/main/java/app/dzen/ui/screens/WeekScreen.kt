package app.dzen.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import app.dzen.data.SessionKind
import app.dzen.data.Settings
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
import app.dzen.ui.PillStyle
import app.dzen.ui.RoundIconButton
import app.dzen.ui.SectionHeader
import app.dzen.ui.Sheet
import app.dzen.ui.TabPage
import app.dzen.ui.beadColors
import app.dzen.ui.formatMinutes
import app.dzen.ui.fullBead
import app.dzen.ui.hhmm
import app.dzen.ui.hollowBead
import app.dzen.ui.plural
import app.dzen.ui.ruDayLong
import app.dzen.ui.ruDayOfWeek
import app.dzen.ui.ruDayOfWeekAcc
import app.dzen.ui.ruRange
import app.dzen.ui.theme.sans
import app.dzen.ui.theme.serif
import java.time.LocalDate
import java.time.temporal.ChronoUnit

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
    val records by vm.records.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    // Не saveable: вкладка каждый раз открывается на текущей неделе, иначе приглашение
    // «Сегодня обзор недели» могло бы привести на прошлую, где обзор не написать.
    var selectedWeek by remember { mutableStateOf<LocalDate?>(null) }
    var openDay by remember { mutableStateOf<LocalDate?>(null) }
    // Хранит черновик обзора, пока открыта другая неделя и формы нет на экране.
    val drafts = rememberSaveableStateHolder()

    val r = records
    val reviews = weekly
    val currentWeek = Cycle.weekStart(today)
    val firstWeek = remember(r, reviews, today) { if (r != null && reviews != null) Cycle.firstWeek(r, reviews, today) else currentWeek }
    val weekStart = Cycle.shownWeek(selectedWeek, firstWeek, today)
    val isCurrent = weekStart == currentWeek
    fun open(week: LocalDate) {
        selectedWeek = week.takeIf { it.isBefore(currentWeek) }
    }

    TabPage(outer) {
        PageHeader("Неделя", weekTitle(weekStart, today)) {
            if (firstWeek.isBefore(currentWeek)) {
                WeekArrow(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Предыдущая неделя", weekStart.minusWeeks(1), weekStart.isAfter(firstWeek), ::open)
                WeekArrow(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Следующая неделя", weekStart.plusWeeks(1), !isCurrent, ::open)
            }
        }
        val all = reviews ?: return@TabPage
        val existing = all.firstOrNull { it.weekStart == weekStart.toString() }

        if (isCurrent) {
            ReviewSchedule(settings, today, saved = existing != null, inYear = Cycle.reviewsInYear(all, today.year)) { nav.navigate("settings") }
        } else {
            PillButton("К текущей неделе", { open(currentWeek) }, Modifier.fillMaxWidth(), style = PillStyle.TONAL, height = 48.dp, textSize = 15)
        }

        if (r != null) {
            val week = remember(r, weekStart, today) {
                Cycle.weekWeave(weekStart, today, r.days, r.checks, r.habits, Cycle.firstRecord(r, today))
            }
            Weave(week, Cycle.weekFacts(week, r.sessions, r.env), today, onDay = { openDay = it })
        }

        if (isCurrent) {
            drafts.SaveableStateProvider(weekStart.toString()) {
                ReviewForm(weekStart, existing, onSave = vm::saveWeekly)
            }
            val past = all.filter { it.weekStart != weekStart.toString() }
            if (past.isNotEmpty()) {
                Column(Modifier.padding(top = 8.dp)) {
                    SectionHeader("Прошлые обзоры", size = 22)
                    past.forEach { PastReview(it) }
                }
            }
        } else {
            SavedReview(existing)
        }
    }

    val day = openDay
    if (day != null && r != null) {
        DayRecordSheet(remember(r, day) { Cycle.dayRecord(day, r) }, today, onDismiss = { openDay = null })
    }
}

/** «14 — 20 декабря», у прошлых недель — ещё и насколько давно; год — только если не текущий. */
private fun weekTitle(weekStart: LocalDate, today: LocalDate): String {
    val end = weekStart.plusDays(6)
    val ago = ChronoUnit.WEEKS.between(weekStart, Cycle.weekStart(today)).toInt()
    val range = ruRange(weekStart, end) + if (end.year < today.year) " ${end.year}" else ""
    return when (ago) {
        0 -> range
        1 -> "$range · прошлая неделя"
        else -> "$range · $ago ${plural(ago, "неделю", "недели", "недель")} назад"
    }
}

@Composable
private fun WeekArrow(icon: ImageVector, label: String, target: LocalDate, enabled: Boolean, onOpen: (LocalDate) -> Unit) {
    val description = if (enabled) "$label, ${ruRange(target, target.plusDays(6))}" else label
    RoundIconButton(icon, description, { onOpen(target) }, iconSize = 28.dp, tint = Palette.thread, enabled = enabled)
}

/** Плашка: когда обзор текущей недели и сохранён ли он. */
@Composable
private fun ReviewSchedule(settings: Settings, today: LocalDate, saved: Boolean, inYear: Int, onSettings: () -> Unit) {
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
                    saved -> "Обзор недели сохранён"
                    today.dayOfWeek.value == settings.weeklyDay -> "Сегодня обзор · ${ruDayOfWeek(settings.weeklyDay)}, $time"
                    else -> "Обзор — в ${ruDayOfWeekAcc(settings.weeklyDay)}, $time"
                },
                style = sans(15, 600),
                color = Palette.ink,
            )
            Text(
                "20–30 минут, три вопроса · обзоров в ${today.year}: $inYear",
                style = sans(12),
                color = Palette.ink2,
            )
        }
        RoundIconButton(Icons.Outlined.EditCalendar, "Время обзора", onSettings, size = 44.dp, tint = Palette.thread)
    }
}

// ---------- Ткань недели ----------

/** NONE — только нить без бусины: отмечать было нечего, и это не пропуск. */
private enum class Mark { FULL, HALF, EMPTY, FUTURE, NONE }

private class WeaveRow(val label: String, val marks: List<Mark>?, val numbers: List<Int?>?, val total: String)

@Composable
private fun Weave(week: List<WeaveDay>, f: WeekFacts, today: LocalDate, onDay: (LocalDate) -> Unit) {
    fun marks(pick: (WeaveDay) -> Mark) = week.map { if (it.future) Mark.FUTURE else if (it.before) Mark.NONE else pick(it) }
    fun mark(done: Boolean) = if (done) Mark.FULL else Mark.EMPTY
    fun total(n: Int, of: Int) = if (of == 0) "—" else "$n/$of"
    val rows = listOf(
        WeaveRow("Утро без телефона", marks { mark(it.phoneFree) }, null, total(f.phoneFreeMornings, f.daysElapsed)),
        WeaveRow("Три дела", marks { mark(it.priorities) }, null, total(f.prioritiesSet, f.daysElapsed)),
        WeaveRow("Привычка цикла", marks { it.cycle?.let(::mark) ?: Mark.NONE }, null, total(f.cycleDays, f.cycleElapsed)),
        WeaveRow(
            "Перерывы",
            marks {
                when {
                    it.breaks >= 2 -> Mark.FULL
                    it.breaks == 1 -> Mark.HALF
                    else -> Mark.EMPTY
                }
            },
            null,
            "${f.breaksTaken}",
        ),
        WeaveRow("Двухминутки", null, week.map { if (it.counted) it.twoMinute else null }, "${f.twoMinute}"),
        WeaveRow("Вечерний сброс", marks { mark(it.reset) }, null, total(f.eveningResets, f.daysElapsed)),
        WeaveRow("Экраны до сна", marks { mark(it.screensOff) }, null, total(f.screensOff, f.daysElapsed)),
    )
    val colors = beadColors()
    val thread = Palette.thread

    Sheet(padding = PaddingValues(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 16.dp), gap = 4.dp) {
        SectionHeader("Ткань недели", Modifier.padding(bottom = 8.dp), size = 22, hint = "из записей, не по ощущениям")
        Box {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // Подписи дней для TalkBack — на нажимаемых столбцах ниже.
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 4.dp).drawBehind { weft(thread) }.clearAndSetSemantics {},
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.width(LABEL))
                    val letters = listOf("П", "В", "С", "Ч", "П", "С", "В")
                    week.forEachIndexed { i, day ->
                        Column(Modifier.width(CELL), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(letters[i], style = sans(11, 600), color = if (day.future) Palette.ink2 else Palette.thread)
                            Text("${day.date.dayOfMonth}", style = sans(10), color = if (day.future) Palette.ink2 else Palette.thread)
                        }
                    }
                }
                rows.forEach { row ->
                    Row(
                        Modifier.fillMaxWidth().height(32.dp).then(if (row.marks != null) Modifier.drawBehind { weft(thread) } else Modifier)
                            .semantics(mergeDescendants = true) { contentDescription = "${row.label}: ${if (row.total == "—") "отмечать было нечего" else row.total}" },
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
            }
            // Ячейка дня уже пальца, поэтому нажимается весь столбец, а не только число.
            Row(Modifier.matchParentSize().padding(start = LABEL)) {
                week.forEach { day ->
                    val label = ruDayLong(day.date) + if (day.date == today) ", сегодня" else ""
                    Box(
                        Modifier.width(CELL).fillMaxHeight().then(
                            if (day.future) {
                                Modifier
                            } else {
                                Modifier
                                    .clip(RoundedCornerShape(CELL / 2))
                                    .clickable(onClickLabel = "открыть записи дня", role = Role.Button) { onDay(day.date) }
                                    .semantics { contentDescription = label }
                            },
                        ),
                    )
                }
            }
        }
        val line = Palette.line
        Column(
            Modifier.fillMaxWidth().drawBehind { drawLine(line, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx()) }.padding(top = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Привычку могли начать заново под тем же именем — тогда называем её один раз.
            val names = f.habits.map { "«${it.name}»" }.distinct()
            if (names.isNotEmpty()) {
                Text(
                    (if (names.size == 1) "Привычка цикла: " else "Привычки цикла: ") + names.joinToString(", затем "),
                    style = sans(13, lh = 1.4),
                    color = Palette.ink,
                )
            }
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
            if (week.any { !it.future && (it.before || it.cycle == null) }) {
                HintText("Нить без бусины — цикл не шёл или записей ещё не было", size = 12)
            }
            HintText("Нажми на день, чтобы увидеть его записи", size = 12)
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
            Mark.NONE -> Unit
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
                ReviewDetails(r)
            }
        }
        Divider()
    }
}

/** Обзор целиком, кроме корректировки: она в списке прошлых обзоров видна и в свёрнутой строке. */
@Composable
private fun ReviewDetails(r: WeeklyReview) {
    val body = sans(15, lh = 1.35)
    if (r.worked.isNotBlank()) Text("Сработало: ${r.worked}", style = body, color = Palette.ink)
    if (r.didnt.isNotBlank()) Text("Не сработало: ${r.didnt}", style = body, color = Palette.ink)
    if (r.honestyIndex in honestyQuestions.indices) {
        HintText("Вопрос: ${honestyQuestions[r.honestyIndex]}")
        if (r.honestyNote.isNotBlank()) Text(r.honestyNote, style = body, color = Palette.ink)
    }
    if (r.soloWalk) HintText("Была прогулка в одиночестве")
}

/** Обзор открытой прошлой недели — только для чтения. */
@Composable
private fun SavedReview(r: WeeklyReview?) {
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader("Обзор недели", size = 22)
        if (r == null) {
            HintText("Обзор за эту неделю не сохранён.", size = 14)
        } else {
            Sheet(gap = 8.dp) {
                val blank = r.worked.isBlank() && r.didnt.isBlank() && r.adjust.isBlank() && r.honestyIndex !in honestyQuestions.indices && !r.soloWalk
                if (blank) HintText("Обзор сохранён без текста.", size = 14)
                if (r.adjust.isNotBlank()) Text("Корректировка: ${r.adjust}", style = sans(15, lh = 1.35), color = Palette.ink)
                ReviewDetails(r)
            }
        }
    }
}
