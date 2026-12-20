package app.dzen.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import app.dzen.data.Habit
import app.dzen.data.HabitOutcome
import app.dzen.domain.CycleStatus
import app.dzen.ui.Divider
import app.dzen.ui.DzenViewModel
import app.dzen.ui.Habits
import app.dzen.ui.ImageAccuracy
import app.dzen.ui.Palette
import app.dzen.ui.PillButton
import app.dzen.ui.PillStyle
import app.dzen.ui.RoundIconButton
import app.dzen.ui.TabPage
import app.dzen.ui.Tag
import app.dzen.ui.Verdict
import app.dzen.ui.VerdictBead
import app.dzen.ui.VideoHabit
import app.dzen.ui.navigateTab
import app.dzen.ui.plural
import app.dzen.ui.ruDecimal
import app.dzen.ui.ruShort
import app.dzen.ui.theme.sans
import app.dzen.ui.theme.serif
import java.time.LocalDate
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun HabitsScreen(vm: DzenViewModel, nav: NavController, outer: PaddingValues) {
    val habits by vm.habits.collectAsStateWithLifecycle()
    val checks by vm.checks.collectAsStateWithLifecycle()
    val automaticity by vm.automaticity.collectAsStateWithLifecycle()
    val cycle by vm.cycle.collectAsStateWithLifecycle()
    var starting by remember { mutableStateOf<VideoHabit?>(null) }
    var startingCustom by remember { mutableStateOf(false) }
    var openHabit by rememberSaveable { mutableIntStateOf(-1) }

    TabPage(outer) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("13", style = serif(44, 500, 1.0), color = Palette.ink)
                Text("привычек из видео — и что о них известно", style = sans(14), color = Palette.ink2)
            }
            RoundIconButton(Icons.Outlined.Settings, "Настройки", { nav.navigate("settings") }, size = 44.dp)
        }

        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Palette.surface).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(Habits.howTo, style = sans(15, lh = 1.45), color = Palette.ink)
            CurrentCycle(cycle, onCustom = { startingCustom = true }, onOpen = { nav.navigateTab("day") })
        }

        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Verdict.entries.forEach { v ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    VerdictBead(v, 14.dp)
                    Text(v.label, style = sans(12), color = Palette.ink2)
                }
            }
        }

        Column(Modifier.fillMaxWidth()) {
            Habits.all.forEachIndexed { i, h ->
                HabitString(
                    h = h,
                    first = i == 0,
                    last = i == Habits.all.lastIndex,
                    expanded = openHabit == h.n,
                    onToggle = { openHabit = if (openHabit == h.n) -1 else h.n },
                    activeName = cycle?.habit?.name,
                    onStart = { starting = h },
                )
            }
        }

        val closed = habits.filter { it.closedDate != null }.reversed()
        if (closed.isNotEmpty()) {
            Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Пройденные циклы", style = serif(22), color = Palette.ink)
                closed.forEach { h ->
                    PastCycle(h, checks.count { it.habitId == h.id }, automaticity.lastOrNull { it.habitId == h.id }?.score())
                }
            }
        }

        Myths()
        Collapsible("Общая мысль видео", "меняться тихо, сибуи, пустое пространство, своё одобрение") {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Palette.surface).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Habits.principles.forEach { (title, text) ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(title, style = sans(15, 600), color = Palette.ink)
                        Text(text, style = sans(14, lh = 1.45), color = Palette.ink)
                    }
                }
            }
        }
        val n = Habits.sources.size
        Collapsible("Источники", "$n ${plural(n, "ссылка", "ссылки", "ссылок")}: исследования, словари, видео") { Sources() }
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

/** Плашка цикла в «Как пользоваться»: идущий цикл или приглашение начать свой. */
@Composable
private fun CurrentCycle(c: CycleStatus?, onCustom: () -> Unit, onOpen: () -> Unit) {
    val thread = Palette.thread
    val bg = Palette.bg
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Palette.threadSoft)
            .clickable(role = Role.Button, onClick = if (c == null) onCustom else onOpen)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (c == null) {
            Canvas(Modifier.size(18.dp)) {
                val w = 1.5.dp.toPx()
                drawCircle(bg, radius = size.minDimension / 2 - w / 2)
                drawCircle(
                    thread,
                    radius = size.minDimension / 2 - w / 2,
                    style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))),
                )
            }
        } else {
            Box(Modifier.size(36.dp).clip(CircleShape).background(Palette.thread), contentAlignment = Alignment.Center) {
                Text("${minOf(c.dayNumber, c.habit.cycleDays)}", style = serif(15, 600), color = Palette.onThread)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (c == null) {
                Text("Цикла сейчас нет · своя привычка", style = sans(14, 600), color = Palette.ink)
                Text("или выбери одну из 13 ниже", style = sans(12), color = Palette.ink2)
            } else {
                Text(c.habit.name, style = sans(14, 600), color = Palette.ink)
                Text("сейчас в цикле · день ${minOf(c.dayNumber, c.habit.cycleDays)} из ${c.habit.cycleDays}", style = sans(12), color = Palette.ink2)
            }
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = Palette.thread, modifier = Modifier.size(22.dp))
    }
}

/** Привычка на нити: бусина-вердикт, номер, название; раскрывается в карточку. */
@Composable
private fun HabitString(
    h: VideoHabit,
    first: Boolean,
    last: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit,
    activeName: String?,
    onStart: () -> Unit,
) {
    val thread = Palette.thread
    Row(
        Modifier.fillMaxWidth().drawBehind {
            val x = 14.dp.toPx()
            val w = 1.4.dp.toPx()
            val top = 15.dp.toPx()
            val bottom = top + 22.dp.toPx()
            if (!first) drawLine(thread, Offset(x, 0f), Offset(x, top), w)
            if (!last) drawLine(thread, Offset(x, bottom), Offset(x, size.height), w)
        },
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.width(28.dp).padding(top = 15.dp), contentAlignment = Alignment.TopCenter) {
            VerdictBead(h.verdict, 22.dp)
        }
        Column(
            Modifier.weight(1f).animateContentSize().padding(top = 12.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onToggle)
                    .semantics { stateDescription = "${h.verdict.label}, " + if (expanded) "раскрыто" else "свёрнуто" },
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${h.n}", style = serif(17), color = Palette.ink2)
                        Text(h.title, style = sans(17, if (expanded) 600 else 500), color = Palette.ink)
                    }
                    Text("${h.time} · ${h.where}", style = sans(12), color = Palette.ink2)
                }
                Icon(
                    if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = Palette.ink2,
                    modifier = Modifier.size(20.dp),
                )
            }
            if (expanded) {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Palette.surface).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Block("Видео говорит", h.video)
                    Block("Что делать", h.practice)
                    Block("Что говорят исследования", h.evidence) {
                        Tag(h.verdict.label, leading = { VerdictBead(h.verdict, 10.dp) })
                    }
                    Block("Японский образ: ${h.metaphor}", h.metaphorNote) {
                        Tag(h.accuracy.label, outlined = true, leading = { VerdictBead(h.accuracy.asVerdict(), 10.dp, ground = Palette.surface) })
                    }
                    if (activeName == null) {
                        PillButton("Сделать привычкой цикла", onStart, Modifier.fillMaxWidth(), height = 50.dp, textSize = 15)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(25.dp)).border(1.2.dp, Palette.line, RoundedCornerShape(25.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("Сделать привычкой цикла", style = sans(15, 500), color = Palette.ink2)
                            }
                            Text("Одна за раз: начать можно, когда закончится цикл «$activeName».", style = sans(12, lh = 1.35), color = Palette.ink2)
                        }
                    }
                }
            }
        }
    }
}

/** Точность японского образа той же бусиной, что и вердикт исследований. */
private fun ImageAccuracy.asVerdict(): Verdict = when (this) {
    ImageAccuracy.TRUE -> Verdict.GOOD
    ImageAccuracy.PARTLY -> Verdict.PARTLY
    else -> Verdict.WEAK
}

@Composable
private fun Block(title: String, text: String, chip: (@Composable () -> Unit)? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = sans(12, 600), color = Palette.ink2, modifier = Modifier.weight(1f, fill = false))
            chip?.invoke()
        }
        Text(text, style = sans(14, lh = 1.45), color = Palette.ink)
    }
}

@Composable
private fun PastCycle(h: Habit, doneDays: Int, score: Double?) {
    val thread = Palette.thread
    val ink2 = Palette.ink2
    val bg = Palette.bg
    val adopted = h.outcome == HabitOutcome.ADOPTED
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Palette.surface).padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Кольцо из восьми бусин: заполнено столько, какая доля дней цикла отмечена.
        val filled = (8f * doneDays / h.cycleDays.coerceAtLeast(1)).roundToInt().coerceIn(0, 8)
        Canvas(Modifier.size(30.dp)) {
            val r = size.minDimension / 2 - 3.dp.toPx()
            val c = center
            val w = 1.4.dp.toPx()
            drawCircle(
                if (adopted) thread else ink2,
                radius = r,
                style = Stroke(w, pathEffect = if (adopted) null else PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))),
            )
            for (i in 0 until 8) {
                val a = Math.toRadians(-90.0 + i * 45.0)
                val p = Offset(c.x + r * cos(a).toFloat(), c.y + r * sin(a).toFloat())
                val br = 3.dp.toPx()
                drawCircle(if (i < filled) thread else bg, radius = br, center = p)
                drawCircle(thread, radius = br - 0.5.dp.toPx(), center = p, style = Stroke(1.dp.toPx()))
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(h.name, style = sans(15, 600), color = Palette.ink)
            val period = "${ruShort(LocalDate.parse(h.startDate))} — ${h.closedDate?.let { ruShort(LocalDate.parse(it)) }.orEmpty()}"
            val outcome = when (h.outcome) {
                HabitOutcome.ADOPTED -> "закрепилась"
                HabitOutcome.DROPPED -> "не подошла"
                null -> null
            }
            Text(
                listOfNotNull(
                    period,
                    "$doneDays из ${h.cycleDays} ${plural(h.cycleDays, "дня", "дней", "дней")}",
                    score?.let { "автоматизм ${ruDecimal(it)} / 7" },
                    outcome,
                ).joinToString(" · "),
                style = sans(12, lh = 1.35),
                color = Palette.ink2,
            )
        }
    }
}

/** Раздел, который сворачивается: заголовок Lora 22 и короткое описание. */
@Composable
private fun Collapsible(
    title: String,
    subtitle: String,
    initiallyOpen: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(initiallyOpen) }
    Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { open = !open }
                .semantics { stateDescription = if (open) "раскрыто" else "свёрнуто" },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = serif(22), color = Palette.ink)
                Text(subtitle, style = sans(12), color = Palette.ink2)
            }
            Icon(
                if (open) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = Palette.ink2,
                modifier = Modifier.size(22.dp),
            )
        }
        if (open) content()
    }
}

/** Чего приложение не утверждает: первые три сразу, остальные по кнопке. */
@Composable
private fun Myths() {
    val n = Habits.myths.size
    Collapsible(
        "Чего приложение не утверждает",
        "$n ${plural(n, "утверждение", "утверждения", "утверждений")} видео, которые не подтвердились",
        initiallyOpen = true,
    ) {
        var all by rememberSaveable { mutableStateOf(false) }
        val shown = if (all) Habits.myths else Habits.myths.take(3)
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Palette.surface)
                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 14.dp),
        ) {
            shown.forEach { (claim, fact) ->
                Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(claim, style = sans(14), color = Palette.ink2)
                    Text(fact, style = sans(14, lh = 1.4), color = Palette.ink)
                }
                Divider()
            }
            if (!all && n > 3) {
                Text(
                    "Ещё ${n - 3} — показать все",
                    style = sans(14, 600),
                    color = Palette.thread,
                    modifier = Modifier.padding(top = 12.dp).clickable(role = Role.Button) { all = true },
                )
            }
        }
    }
}

@Composable
private fun Sources() {
    val uri = LocalUriHandler.current
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Palette.surface).padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Habits.sources.forEachIndexed { i, (label, url) ->
            if (i > 0) Divider()
            Text(
                label,
                style = sans(13, lh = 1.4),
                color = Palette.thread,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { runCatching { uri.openUri(url) } }
                    .padding(vertical = 10.dp),
            )
        }
    }
}
