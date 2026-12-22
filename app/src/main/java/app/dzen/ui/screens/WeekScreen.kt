package app.dzen.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import app.dzen.R
import app.dzen.data.SessionKind
import app.dzen.data.Settings
import app.dzen.data.WeeklyReview
import app.dzen.domain.Cycle
import app.dzen.domain.WeaveDay
import app.dzen.domain.WeekFacts
import app.dzen.ui.Dot
import app.dzen.ui.DzenCheckbox
import app.dzen.ui.DzenSwitch
import app.dzen.ui.DzenViewModel
import app.dzen.ui.FieldBox
import app.dzen.ui.HintText
import app.dzen.ui.InlineField
import app.dzen.ui.Lucide
import app.dzen.ui.Nebula
import app.dzen.ui.PageHeader
import app.dzen.ui.PillButton
import app.dzen.ui.PillStyle
import app.dzen.ui.RoundIconButton
import app.dzen.ui.Section
import app.dzen.ui.Sheet
import app.dzen.ui.TabPage
import app.dzen.ui.hhmm
import app.dzen.ui.plural
import app.dzen.ui.ruDayLong
import app.dzen.ui.ruDayOfWeek
import app.dzen.ui.ruDayOfWeekAcc
import app.dzen.ui.ruDow
import app.dzen.ui.ruRange
import app.dzen.ui.theme.Palette
import app.dzen.ui.theme.Slopes
import app.dzen.ui.theme.sans
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Четыре вопроса привычки 13 — дословно по смыслу из видео. */
val honestyQuestions = listOf(
    "Двигаюсь ли я к тому, что, по своим словам, хочу?",
    "Трачу ли я время на важное — или заполняю часы, чтобы чувствовать себя занятым?",
    "Избегаю ли я того, что нужно встретить?",
    "Есть ли паттерн, которого я делаю вид, что не существует?",
)

/** Сколько прошлых обзоров видно сразу: последние месяцы, остальное — по кнопке. */
private const val PAST_SHOWN = 3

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

    TabPage(outer, Nebula.Week) {
        PageHeader("Неделя", weekTitle(weekStart, today)) {
            if (firstWeek.isBefore(currentWeek)) {
                WeekArrow(Lucide.ChevronLeft, "Предыдущая неделя", weekStart.minusWeeks(1), weekStart.isAfter(firstWeek), ::open)
                WeekArrow(Lucide.ChevronRight, "Следующая неделя", weekStart.plusWeeks(1), !isCurrent, ::open)
            }
        }
        val all = reviews ?: return@TabPage
        val existing = all.firstOrNull { it.weekStart == weekStart.toString() }

        if (isCurrent) {
            ReviewSchedule(settings, today, saved = existing != null, inYear = Cycle.reviewsInYear(all, today.year)) { nav.navigate("settings") }
        } else {
            PillButton("К текущей неделе", { open(currentWeek) }, Modifier.fillMaxWidth(), style = PillStyle.RAISE, height = 48.dp)
        }

        if (r != null) {
            val week = remember(r, weekStart, today) {
                Cycle.weekWeave(weekStart, today, r.days, r.checks, r.habits, Cycle.firstRecord(r, today))
            }
            Section("Ткань недели", "из записей") {
                Weave(week, Cycle.weekFacts(week, r.sessions, r.env), today, onDay = { openDay = it })
            }
        }

        if (isCurrent) {
            drafts.SaveableStateProvider(weekStart.toString()) {
                ReviewForm(weekStart, existing, onSave = vm::saveWeekly)
            }
            val past = all.filter { it.weekStart != weekStart.toString() }
            if (past.isNotEmpty()) {
                var showAll by rememberSaveable { mutableStateOf(false) }
                val shown = if (showAll) past else past.take(PAST_SHOWN)
                Section("Прошлые обзоры", if (shown.size < past.size) "${shown.size} из ${past.size}" else "${past.size}", gap = 8.dp) {
                    shown.forEach { PastReview(it) }
                    if (shown.size < past.size) PillButton("Показать все", { showAll = true }, Modifier.fillMaxWidth(), style = PillStyle.CARD, height = 52.dp)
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
    RoundIconButton(icon, description, { onOpen(target) }, size = 40.dp, background = Color(0x14FFFFFF), enabled = enabled)
}

/** Плашка: когда обзор текущей недели и сохранён ли он. */
@Composable
private fun ReviewSchedule(settings: Settings, today: LocalDate, saved: Boolean, inYear: Int, onSettings: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Slopes.blue).padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            val time = hhmm(settings.weeklyHour, settings.weeklyMinute)
            Text(
                when {
                    saved -> "Обзор недели сохранён"
                    today.dayOfWeek.value == settings.weeklyDay -> "Обзор сегодня в $time"
                    else -> "Обзор — в ${ruDayOfWeekAcc(settings.weeklyDay)}, $time"
                },
                style = sans(18, 600),
                color = Color.White,
            )
            Text("20–30 минут · обзоров в ${today.year}: $inYear", style = sans(13, lh = 1.4), color = Palette.onColor)
        }
        RoundIconButton(Lucide.CalendarClock, "Время обзора", onSettings, iconSize = 22.dp, background = Color.White, tint = Palette.bg)
    }
}

// ---------- Ткань недели ----------

private sealed interface Mark {
    /** Доля клетки, которая закрашена: 1 — сделано, 0,5 — один перерыв из двух, 0 — нет. */
    data class Fill(val part: Float) : Mark
    data class Count(val n: Int) : Mark
    data object Future : Mark
    /** Отмечать было нечего: цикл не шёл или записей ещё не было. Это не пропуск. */
    data object None : Mark
}

private class WeaveRow(val label: String, val color: Color, val total: String, val marks: List<Mark>) {
    /** Для TalkBack: итог и каждый прошедший день, раз клетки сами ничего не говорят. */
    fun describe(week: List<WeaveDay>): String {
        val days = week.zip(marks).mapNotNull { (day, mark) ->
            val value = when (mark) {
                is Mark.Count -> "${mark.n}"
                is Mark.Fill -> if (mark.part >= 1f) "да" else if (mark.part > 0f) "наполовину" else "нет"
                Mark.Future, Mark.None -> return@mapNotNull null
            }
            "${ruDayOfWeek(day.date.dayOfWeek.value)} — $value"
        }
        val name = label.replace("\u00AD", "")
        return if (days.isEmpty()) "$name: отмечать было нечего" else "$name: ${total.replace("/", " из ")}. ${days.joinToString(", ")}"
    }
}

@Composable
private fun Weave(week: List<WeaveDay>, f: WeekFacts, today: LocalDate, onDay: (LocalDate) -> Unit) {
    fun marks(pick: (WeaveDay) -> Mark) = week.map { if (it.future) Mark.Future else if (it.before) Mark.None else pick(it) }
    fun flag(done: Boolean) = Mark.Fill(if (done) 1f else 0f)
    fun total(n: Int, of: Int) = if (of == 0) "—" else "$n/$of"
    val rows = listOf(
        WeaveRow("Утро без телефона", Palette.blue, total(f.phoneFreeMornings, f.daysElapsed), marks { flag(it.phoneFree) }),
        WeaveRow("Три дела", Palette.blue, total(f.prioritiesSet, f.daysElapsed), marks { flag(it.priorities) }),
        WeaveRow("Привычка цикла", Palette.violet, total(f.cycleDays, f.cycleElapsed), marks { it.cycle?.let(::flag) ?: Mark.None }),
        WeaveRow("Перерывы", Palette.green, "${f.breaksTaken}", marks { Mark.Fill(it.breaks / 2f) }),
        WeaveRow("Двух\u00ADминутки", Palette.yellow, "${f.twoMinute}", marks { Mark.Count(it.twoMinute) }),
        WeaveRow("Вечерний сброс", Palette.pink, total(f.eveningResets, f.daysElapsed), marks { flag(it.reset) }),
        WeaveRow("Экраны до сна", Palette.pink, total(f.screensOff, f.daysElapsed), marks { flag(it.screensOff) }),
    )
    Sheet(padding = PaddingValues(14.dp), gap = 7.dp) {
        BoxWithConstraints {
            // На узком экране ужимаются клетки, а не подписи.
            val cell = ((maxWidth - TOTAL - GAP * 8 - 76.dp) / 7).coerceIn(18.dp, 28.dp)
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                // Подписи дней для TalkBack — на нажимаемых столбцах ниже.
                Row(Modifier.fillMaxWidth().clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(GAP)) {
                    Spacer(Modifier.weight(1f))
                    week.forEach { day ->
                        Column(Modifier.width(cell), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(ruDow(day.date), style = sans(11), color = Palette.muted)
                            Text(
                                "${day.date.dayOfMonth}",
                                style = sans(13, 600),
                                color = if (day.future) Palette.faint else Palette.text,
                                maxLines = 1,
                                softWrap = false,
                                // При крупном шрифте число шире клетки: пусть выступает в промежуток, а не переносится.
                                modifier = Modifier.wrapContentWidth(unbounded = true),
                            )
                        }
                    }
                    Spacer(Modifier.width(TOTAL))
                }
                rows.forEach { row ->
                    Row(
                        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = row.describe(week) },
                        horizontalArrangement = Arrangement.spacedBy(GAP),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(row.label, style = sans(12, lh = 1.2).copy(hyphens = Hyphens.Auto), color = Palette.body, modifier = Modifier.weight(1f))
                        row.marks.forEach { WeaveCell(it, row.color, cell) }
                        Text(row.total, style = sans(13, 600), color = Palette.text, textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.width(TOTAL))
                    }
                }
            }
            // Клетка дня уже пальца, поэтому нажимается весь столбец вместе с промежутками.
            Row(Modifier.matchParentSize()) {
                Spacer(Modifier.weight(1f))
                week.forEach { day -> DayColumn(day, today, cell + GAP, onDay) }
                Spacer(Modifier.width(TOTAL + GAP / 2))
            }
        }
        val timers = listOf(SessionKind.FOCUS to "задача", SessionKind.WORK to "глубокая", SessionKind.REST to "отдых", SessionKind.SILENCE to "тишина")
        val noTimer = timers.all { (f.minutes[it.first] ?: 0) == 0 }
        // Привычку могли начать заново под тем же именем — тогда называем её один раз.
        val names = f.habits.map { "«${it.name}»" }.distinct()
        if (names.isNotEmpty()) {
            Text(
                (if (names.size == 1) "Привычка цикла: " else "Привычки цикла: ") + names.joinToString(", затем "),
                style = sans(14, lh = 1.4),
                color = Palette.body,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        HintText(
            listOfNotNull(
                "Половина клетки — один перерыв из двух.",
                "Нет клетки — цикл не шёл или записей ещё не было.".takeIf { week.any { !it.future && (it.before || it.cycle == null) } },
                "Изменений среды: ${f.envChanges}.",
                "Таймер не запускался.".takeIf { noTimer },
                "Нажми на день, чтобы увидеть его записи.",
            ).joinToString(" "),
            Modifier.padding(top = if (names.isEmpty()) 8.dp else 0.dp),
            size = 13,
        )
        if (!noTimer) {
            TimerTotals(timers.map { (kind, label) -> shortMinutes(f.minutes[kind] ?: 0) to label })
        }
    }
}

/** Столбец дня поверх ткани: открывает записи дня. День впереди только назван, открывать в нём нечего. */
@Composable
private fun DayColumn(day: WeaveDay, today: LocalDate, width: Dp, onDay: (LocalDate) -> Unit) {
    val label = ruDayLong(day.date) + if (day.date == today) ", сегодня" else if (day.future) ", ещё впереди" else ""
    val open = if (day.future) {
        Modifier
    } else {
        Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClickLabel = "открыть записи дня", role = Role.Button) { onDay(day.date) }
    }
    Box(Modifier.width(width).fillMaxHeight().then(open).semantics { contentDescription = label })
}

/** Минуты по режимам: четыре плитки в ряд, а если текст в них не помещается — по две. */
@Composable
private fun TimerTotals(tiles: List<Pair<String, String>>) {
    val measurer = rememberTextMeasurer()
    val value = sans(15, 600)
    val caption = sans(12)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val inner = with(LocalDensity.current) { ((maxWidth - 6.dp * 3) / 4 - 10.dp * 2).toPx() }
        val fits = tiles.all { (v, c) -> measurer.measure(v, value).size.width <= inner && measurer.measure(c, caption).size.width <= inner }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            tiles.chunked(if (fits) 4 else 2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { (v, c) ->
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Palette.well).padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            Text(v, style = value, color = Palette.text, maxLines = 1)
                            Text(c, style = caption, color = Palette.muted, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

private val GAP = 5.dp
private val TOTAL = 32.dp

/** «2 ч 45» — без «мин», чтобы четыре плитки помещались в ряд. */
private fun shortMinutes(m: Int): String = when {
    m == 0 -> "—"
    m < 60 -> "$m мин"
    m % 60 == 0 -> "${m / 60} ч"
    else -> "${m / 60} ч ${m % 60}"
}

@Composable
private fun WeaveCell(mark: Mark, color: Color, size: Dp) {
    if (mark is Mark.None) {
        Spacer(Modifier.size(size))
        return
    }
    if (mark is Mark.Future) {
        Box(Modifier.size(size), contentAlignment = Alignment.Center) { Dot(Color(0xFF3A3A3A), 4.dp) }
        return
    }
    Box(Modifier.size(size).clip(RoundedCornerShape(percent = 32)).background(Palette.raise), contentAlignment = Alignment.CenterStart) {
        when (mark) {
            is Mark.Fill -> if (mark.part > 0f) Box(Modifier.fillMaxWidth(mark.part.coerceAtMost(1f)).fillMaxHeight().background(color))
            is Mark.Count -> if (mark.n > 0) {
                // Чем больше двухминуток, тем ярче клетка; с пяти — полная яркость.
                val alpha = listOf(0.3f, 0.5f, 0.65f, 0.8f, 1f)[(mark.n - 1).coerceAtMost(4)]
                Box(Modifier.fillMaxWidth().fillMaxHeight().background(color.copy(alpha = alpha)), contentAlignment = Alignment.Center) {
                    Text("${mark.n}", style = sans(13, 600), color = if (mark.n >= 2) Palette.bg else Color.White, maxLines = 1)
                }
            }
            Mark.Future, Mark.None -> Unit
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

    Section("Три вопроса", "привычка 7", gap = 8.dp) {
        HintText("Цель — следующий шаг, а не самокопание.")
        FieldBox(worked, { v -> edit { worked = v } }, "Что сработало", fill = Palette.card)
        FieldBox(didnt, { v -> edit { didnt = v } }, "Что не сработало", fill = Palette.card)
        FieldBox(adjust, { v -> edit { adjust = v } }, "Что скорректирую", placeholder = "Напиши один шаг", fill = Palette.card)
    }

    Section("Честность в тишине", "привычка 13", gap = 8.dp) {
        HintText("Выбери один вопрос и посиди с ним, не торопясь. Думай конкретно: что происходит и какой следующий шаг.")
        honestyQuestions.forEachIndexed { i, q ->
            val selected = honesty == i
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .then(if (selected) Modifier.background(Slopes.rose) else Modifier.background(Palette.card))
                    .selectable(selected = selected, role = Role.RadioButton) { edit { honesty = if (selected) -1 else i } }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    DzenCheckbox(selected)
                    Text(q, style = sans(16, 500), color = Palette.text, modifier = Modifier.weight(1f))
                }
                if (selected) {
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Palette.shade).padding(horizontal = 14.dp, vertical = 12.dp)) {
                        InlineField(
                            honestyNote,
                            { v -> edit { honestyNote = v } },
                            "Если хочется — одна строка",
                            Modifier.fillMaxWidth(),
                            textStyle = sans(15, lh = 1.4),
                            singleLine = false,
                        )
                    }
                }
            }
        }
    }

    WalkCard(walk) { v -> edit { walk = v } }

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
            icon = Lucide.Check,
        )
        if (saved) Text("Обзор сохранён", style = sans(13, 500), color = Palette.green)
    }
}

/** Прогулка в одиночестве (привычка 12). Нажимается вся карточка. */
@Composable
private fun WalkCard(walk: Boolean, onChange: (Boolean) -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(28.dp)).toggleable(walk, role = Role.Switch, onValueChange = onChange),
        contentAlignment = Alignment.BottomStart,
    ) {
        Image(painterResource(R.drawable.evening_walk), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
        Row(
            Modifier.fillMaxWidth().background(Brush.verticalGradient(0f to Palette.bg.copy(alpha = 0f), 0.6f to Palette.bg.copy(alpha = 0.9f))).padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Была прогулка в одиночестве", style = sans(16, 600), color = Color.White)
                Text("привычка 12 · без наушников, в примере — около двух часов", style = sans(13), color = Palette.onColor)
            }
            DzenSwitch(walk, onChange)
        }
    }
}

@Composable
private fun PastReview(r: WeeklyReview) {
    var open by remember { mutableStateOf(false) }
    val start = LocalDate.parse(r.weekStart)
    val body = sans(16, 500)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Palette.card).clickable { open = !open }.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            ruRange(start, start.plusDays(6), short = true) + if (r.adjust.isNotBlank()) " · корректировка" else "",
            style = sans(13),
            color = Palette.muted,
        )
        if (r.adjust.isNotBlank()) {
            Text(r.adjust, style = body, color = Palette.text, maxLines = if (open) Int.MAX_VALUE else 2)
        } else if (!open) {
            Text(r.worked.ifBlank { r.didnt }.ifBlank { "Без записей" }, style = body, color = Palette.text, maxLines = 2)
        }
        if (open) ReviewDetails(r)
    }
}

/** Обзор целиком, кроме корректировки: она в списке прошлых обзоров видна и в свёрнутой строке. */
@Composable
private fun ReviewDetails(r: WeeklyReview) {
    PastAnswer("Сработало", r.worked)
    PastAnswer("Не сработало", r.didnt)
    if (r.honestyIndex in honestyQuestions.indices) PastAnswer(honestyQuestions[r.honestyIndex], r.honestyNote.ifBlank { "Без записи" })
    if (r.soloWalk) HintText("Была прогулка в одиночестве", Modifier.padding(top = 6.dp), size = 13)
}

/** Обзор открытой прошлой недели — только для чтения. */
@Composable
private fun SavedReview(r: WeeklyReview?) {
    Section("Обзор недели", "привычка 7", gap = 8.dp) {
        if (r == null) {
            HintText("Обзор за эту неделю не сохранён.")
        } else {
            Sheet(radius = 20.dp, gap = 3.dp) {
                val blank = r.worked.isBlank() && r.didnt.isBlank() && r.adjust.isBlank() && r.honestyIndex !in honestyQuestions.indices && !r.soloWalk
                if (blank) HintText("Обзор сохранён без текста.")
                PastAnswer("Корректировка", r.adjust)
                ReviewDetails(r)
            }
        }
    }
}

@Composable
private fun PastAnswer(label: String, text: String) {
    if (text.isBlank()) return
    Text(label, style = sans(13), color = Palette.muted, modifier = Modifier.padding(top = 6.dp))
    Text(text, style = sans(15, lh = 1.4), color = Palette.body)
}
