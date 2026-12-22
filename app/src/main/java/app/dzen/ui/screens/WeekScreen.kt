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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import app.dzen.R
import app.dzen.data.SessionKind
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
import app.dzen.ui.ruDayOfWeek
import app.dzen.ui.ruDayOfWeekAcc
import app.dzen.ui.ruDow
import app.dzen.ui.ruRange
import app.dzen.ui.theme.Palette
import app.dzen.ui.theme.Slopes
import app.dzen.ui.theme.sans
import java.time.LocalDate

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
    val facts by vm.weekFacts.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val days by vm.days.collectAsStateWithLifecycle()
    val checks by vm.checks.collectAsStateWithLifecycle()
    val habit by vm.activeHabit.collectAsStateWithLifecycle()
    val weekStart = Cycle.weekStart(today)

    TabPage(outer, Nebula.Week) {
        PageHeader("Неделя", ruRange(weekStart, weekStart.plusDays(6)))
        val all = weekly ?: return@TabPage
        val existing = all.firstOrNull { it.weekStart == weekStart.toString() }
        val past = all.filter { it.weekStart != weekStart.toString() }

        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Slopes.blue).padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                val time = hhmm(settings.weeklyHour, settings.weeklyMinute)
                Text(
                    when {
                        existing != null -> "Обзор недели сохранён"
                        today.dayOfWeek.value == settings.weeklyDay -> "Обзор сегодня в $time"
                        else -> "Обзор — в ${ruDayOfWeekAcc(settings.weeklyDay)}, $time"
                    },
                    style = sans(18, 600),
                    color = Color.White,
                )
                Text("20–30 минут · обзоров в ${today.year}: ${Cycle.reviewsInYear(all, today.year)}", style = sans(13, lh = 1.4), color = Palette.onColor)
            }
            RoundIconButton(Lucide.CalendarClock, "Время обзора", { nav.navigate("settings") }, iconSize = 22.dp, background = Color.White, tint = Palette.bg)
        }

        val d = days
        val f = facts
        if (d != null && f != null) {
            Section("Ткань недели", "из записей") { Weave(Cycle.weekWeave(weekStart, today, d, checks, habit?.id), f) }
        }

        key(weekStart) {
            ReviewForm(weekStart, existing, onSave = vm::saveWeekly)
        }

        if (past.isNotEmpty()) {
            var showAll by rememberSaveable { mutableStateOf(false) }
            val shown = if (showAll) past else past.take(PAST_SHOWN)
            Section("Прошлые обзоры", if (shown.size < past.size) "${shown.size} из ${past.size}" else "${past.size}", gap = 8.dp) {
                shown.forEach { PastReview(it) }
                if (shown.size < past.size) PillButton("Показать все", { showAll = true }, Modifier.fillMaxWidth(), style = PillStyle.CARD, height = 52.dp)
            }
        }
    }
}

// ---------- Ткань недели ----------

private sealed interface Mark {
    /** Доля клетки, которая закрашена: 1 — сделано, 0,5 — один перерыв из двух, 0 — нет. */
    data class Fill(val part: Float) : Mark
    data class Count(val n: Int) : Mark
    data object Future : Mark
}

private class WeaveRow(val label: String, val color: Color, val total: String, val marks: List<Mark>) {
    /** Для TalkBack: итог и каждый прошедший день, раз клетки сами ничего не говорят. */
    fun describe(week: List<WeaveDay>): String {
        val days = week.zip(marks).mapNotNull { (day, mark) ->
            val value = when (mark) {
                is Mark.Count -> "${mark.n}"
                is Mark.Fill -> if (mark.part >= 1f) "да" else if (mark.part > 0f) "наполовину" else "нет"
                Mark.Future -> return@mapNotNull null
            }
            "${ruDayOfWeek(day.date.dayOfWeek.value)} — $value"
        }
        return "${label.replace("\u00AD", "")}: ${total.replace("/", " из ")}. ${days.joinToString(", ")}"
    }
}

@Composable
private fun Weave(week: List<WeaveDay>, f: WeekFacts) {
    val elapsed = f.daysElapsed
    fun marks(pick: (WeaveDay) -> Mark) = week.map { if (it.future) Mark.Future else pick(it) }
    fun flags(pick: (WeaveDay) -> Boolean) = marks { Mark.Fill(if (pick(it)) 1f else 0f) }
    val rows = listOf(
        WeaveRow("Утро без телефона", Palette.blue, "${f.phoneFreeMornings}/$elapsed", flags { it.phoneFree }),
        WeaveRow("Три дела", Palette.blue, "${f.prioritiesSet}/$elapsed", flags { it.priorities }),
        WeaveRow("Привычка цикла", Palette.violet, "${f.cycleDays}/$elapsed", flags { it.cycle }),
        WeaveRow("Перерывы", Palette.green, "${f.breaksTaken}", marks { Mark.Fill(it.breaks / 2f) }),
        WeaveRow("Двух\u00ADминутки", Palette.yellow, "${f.twoMinute}", marks { Mark.Count(it.twoMinute) }),
        WeaveRow("Вечерний сброс", Palette.pink, "${f.eveningResets}/$elapsed", flags { it.reset }),
        WeaveRow("Экраны до сна", Palette.pink, "${f.screensOff}/$elapsed", flags { it.screensOff }),
    )
    Sheet(padding = PaddingValues(14.dp), gap = 7.dp) {
        BoxWithConstraints {
            // На узком экране ужимаются клетки, а не подписи.
            val cell = ((maxWidth - TOTAL - GAP * 8 - 76.dp) / 7).coerceIn(18.dp, 28.dp)
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(GAP)) {
                    Spacer(Modifier.weight(1f))
                    week.forEach { day ->
                        Column(Modifier.width(cell), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(ruDow(day.date), style = sans(11), color = Palette.muted)
                            Text("${day.date.dayOfMonth}", style = sans(13, 600), color = Palette.text)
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
        }
        val timers = listOf(SessionKind.FOCUS to "задача", SessionKind.WORK to "глубокая", SessionKind.REST to "отдых", SessionKind.SILENCE to "тишина")
        val noTimer = timers.all { (f.minutes[it.first] ?: 0) == 0 }
        HintText(
            "Половина клетки — один перерыв из двух. Изменений среды: ${f.envChanges}." + if (noTimer) " Таймер на этой неделе не запускался." else "",
            Modifier.padding(top = 8.dp),
            size = 13,
        )
        if (!noTimer) {
            TimerTotals(timers.map { (kind, label) -> shortMinutes(f.minutes[kind] ?: 0) to label })
        }
    }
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
            Mark.Future -> Unit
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
        if (open) {
            PastAnswer("Сработало", r.worked)
            PastAnswer("Не сработало", r.didnt)
            if (r.honestyIndex in honestyQuestions.indices) PastAnswer(honestyQuestions[r.honestyIndex], r.honestyNote.ifBlank { "Без записи" })
            if (r.soloWalk) HintText("Была прогулка в одиночестве", Modifier.padding(top = 6.dp), size = 13)
        }
    }
}

@Composable
private fun PastAnswer(label: String, text: String) {
    if (text.isBlank()) return
    Text(label, style = sans(13), color = Palette.muted, modifier = Modifier.padding(top = 6.dp))
    Text(text, style = sans(15, lh = 1.4), color = Palette.body)
}
