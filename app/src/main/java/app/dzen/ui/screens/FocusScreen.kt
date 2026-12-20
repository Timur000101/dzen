package app.dzen.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.dzen.data.Session
import app.dzen.data.SessionKind
import app.dzen.data.TimerState
import app.dzen.domain.Cycle
import app.dzen.ui.Divider
import app.dzen.ui.DzenViewModel
import app.dzen.ui.FieldBox
import app.dzen.ui.HintText
import app.dzen.ui.PageHeader
import app.dzen.ui.Palette
import app.dzen.ui.PillButton
import app.dzen.ui.PillStyle
import app.dzen.ui.RoundIconButton
import app.dzen.ui.SectionHeader
import app.dzen.ui.Sheet
import app.dzen.ui.TabPage
import app.dzen.ui.formatMinutes
import app.dzen.ui.plural
import app.dzen.ui.ruShort
import app.dzen.ui.theme.sans
import app.dzen.ui.theme.serif
import kotlinx.coroutines.delay
import java.time.LocalDate
import kotlin.math.floor
import kotlin.math.sin

private data class ModeInfo(val habit: Int, val stickName: String, val genitive: String, val about: String, val needsTask: Boolean)

private val SessionKind.info: ModeInfo
    get() = when (this) {
        SessionKind.FOCUS -> ModeInfo(
            11,
            "Одноза-\nдачность",
            "однозадачности",
            "Одна вещь перед глазами, одна вещь в голове. Телефон — из комнаты (сигнал прозвучит), все вкладки, кроме одной, закрыты.",
            true,
        )
        SessionKind.WORK -> ModeInfo(
            5,
            "Глубокая\nработа",
            "глубокой работы",
            "Блок фокуса из видео: 90 минут работы, затем 20 минут настоящего отдыха. Длину подбери под себя — жёсткой «нормы» наука не даёт.",
            true,
        )
        SessionKind.REST -> ModeInfo(
            5,
            "Отдых",
            "отдыха",
            "Настоящий отдых: прогулка, взгляд в окно, тишина. Не скроллинг. Перерывы снимают усталость — это их честная цель.",
            false,
        )
        SessionKind.SILENCE -> ModeInfo(
            12,
            "Тишина",
            "тишины",
            "Без телефона, музыки и задачи. Первые минуты будут неудобными — это ожидаемо, их нужно просто выдержать. Положи телефон экраном вниз или в другую комнату.",
            false,
        )
    }

@Composable
fun FocusScreen(vm: DzenViewModel, outer: PaddingValues) {
    val timer by vm.timer.collectAsStateWithLifecycle()
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()

    val t = timer
    if (t != null) {
        RunningTimer(vm, t, outer)
        return
    }
    TabPage(outer) {
        PageHeader("Фокус", "Одна сессия: работа, отдых или тишина")
        TimerSetup(vm)
        WeekMinutes(sessions, today)
        val recent = sessions.take(15)
        if (recent.isNotEmpty()) {
            Column(Modifier.padding(top = 8.dp)) {
                SectionHeader("Последние сессии", size = 22)
                recent.forEach { SessionRow(it) }
            }
        }
    }
}

// ---------- Выбор сессии ----------

@Composable
private fun TimerSetup(vm: DzenViewModel) {
    var kind by rememberSaveable { mutableStateOf(SessionKind.FOCUS) }
    var minutes by rememberSaveable { mutableIntStateOf(SessionKind.FOCUS.defaultMinutes) }
    var task by rememberSaveable { mutableStateOf("") }
    val info = kind.info

    Sheet(padding = PaddingValues(horizontal = 12.dp, vertical = 18.dp), gap = 16.dp) {
        Row(Modifier.fillMaxWidth().height(300.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            SessionKind.entries.forEach { k ->
                val selected = k == kind
                val m = if (selected) minutes else k.defaultMinutes
                Stick(
                    minutes = m,
                    name = k.info.stickName,
                    selected = selected,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        kind = k
                        minutes = k.defaultMinutes
                    },
                )
            }
        }
        Column(Modifier.padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("${kind.title} · привычка ${info.habit}", style = sans(13, 600), color = Palette.thread)
            Text(info.about, style = sans(15, lh = 1.45), color = Palette.ink)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Длина", style = sans(15), color = Palette.ink2)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                RoundIconButton(
                    Icons.Rounded.Remove,
                    "Меньше",
                    { minutes = (minutes - 5).coerceAtLeast(5) },
                    size = 44.dp,
                    background = Palette.bg,
                    tint = Palette.ink,
                    enabled = minutes > 5,
                )
                Text("$minutes мин", style = serif(22), color = Palette.ink, textAlign = TextAlign.Center, modifier = Modifier.width(86.dp))
                RoundIconButton(
                    Icons.Rounded.Add,
                    "Больше",
                    { minutes = (minutes + 5).coerceAtMost(180) },
                    size = 44.dp,
                    background = Palette.bg,
                    tint = Palette.ink,
                    enabled = minutes < 180,
                )
            }
        }
        if (info.needsTask) {
            FieldBox(task, { task = it }, "Одна задача", placeholder = "Например: черновик главы 3", singleLine = true)
        }
        PillButton(
            "Начать · $minutes ${plural(minutes, "минута", "минуты", "минут")}",
            { vm.startTimer(kind, if (info.needsTask) task.trim() else "", minutes) },
            Modifier.fillMaxWidth(),
            height = 58.dp,
            textSize = 17,
            icon = Icons.Outlined.LocalFireDepartment,
            enabled = !info.needsTask || task.isNotBlank(),
        )
    }
}

/** Палочка благовония: её длина показывает длину сессии. */
@Composable
private fun Stick(minutes: Int, name: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) Palette.threadSoft else Color.Transparent)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = "${name.replace("-\n", "").replace("\n", " ")}, $minutes мин" }
            .padding(horizontal = 4.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Bottom),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(if (selected) Palette.ink else Palette.line))
            Box(
                Modifier
                    // 2 dp на минуту, но не выше 180: иначе подпись «Глубокая работа» не помещается.
                    .size(5.dp, (minutes * 2f).coerceIn(12f, 180f).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (selected) Palette.ink else Palette.ink2),
            )
            Box(Modifier.size(44.dp, 6.dp).clip(RoundedCornerShape(3.dp)).background(Palette.sunken))
        }
        Text("$minutes", style = serif(26, lh = 1.1), color = if (selected) Palette.thread else Palette.ink)
        Text(
            name,
            style = sans(12, if (selected) 600 else 400, lh = 1.25),
            color = if (selected) Palette.thread else Palette.ink2,
            textAlign = TextAlign.Center,
        )
    }
}

// ---------- Идёт сессия ----------

@Composable
private fun RunningTimer(vm: DzenViewModel, t: TimerState, outer: PaddingValues) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(t.startedAt) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    val total = t.plannedMinutes * 60_000L
    val left = (t.endsAt - now).coerceAtLeast(0)
    val finished = left == 0L
    val info = t.kind.info
    val work = t.kind == SessionKind.WORK || t.kind == SessionKind.FOCUS

    Column(
        Modifier
            .fillMaxSize()
            .padding(outer)
            .consumeWindowInsets(outer)
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Фокус", style = serif(32), color = Palette.ink)
            Row(
                Modifier.clip(RoundedCornerShape(18.dp)).background(Palette.emberSoft).padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(Palette.ember))
                Text(
                    "${t.kind.title} · " + if (finished) "готово" else "привычка ${info.habit}",
                    style = sans(13, 500),
                    color = Palette.ink,
                )
            }
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            val elapsedMin = (total - left).toFloat() / 60_000f
            IncenseTimer(t.plannedMinutes, elapsedMin, Modifier.width(150.dp).fillMaxHeight())
            Column(
                Modifier.weight(1f).fillMaxHeight().padding(bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
            ) {
                if (finished) {
                    Text("Время\nвышло", style = serif(52, 400, 1.05).copy(letterSpacing = (-1).sp), color = Palette.ink)
                    Text(
                        "${t.plannedMinutes} ${plural(t.plannedMinutes, "минута", "минуты", "минут")} ${info.genitive}",
                        style = sans(14),
                        color = Palette.ink2,
                    )
                } else {
                    val sec = (left + 999) / 1000
                    Text(
                        "%d:%02d".format(sec / 60, sec % 60),
                        style = serif(68, 400, 1.1).copy(letterSpacing = (-1).sp),
                        color = Palette.ink,
                    )
                    Text("осталось из ${t.plannedMinutes} ${plural(t.plannedMinutes, "минуты", "минут", "минут")}", style = sans(14), color = Palette.ink2)
                }
                Box(Modifier.size(40.dp, 1.4.dp).background(Palette.line))
                if (t.task.isNotBlank()) {
                    Text("Одна задача", style = sans(12), color = Palette.ink2)
                    Text(t.task, style = serif(21, 500, 1.2), color = Palette.ink)
                }
                HintText(
                    when {
                        finished && work -> "Запиши сессию. После рабочего блока — настоящий отдых: прогулка, окно, тишина."
                        finished -> "Запиши сессию: в неделе будет видно, сколько было отдыха и тишины."
                        t.kind == SessionKind.SILENCE -> "Отложи телефон. Сигнал прозвучит по окончании."
                        else -> "Сигнал прозвучит по окончании — можно убрать телефон. Таймер идёт и при закрытом приложении."
                    },
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (finished) {
                PillButton("Записать ${formatMinutes(t.plannedMinutes)}", { vm.finishTimer(save = true) }, Modifier.fillMaxWidth())
                if (work) {
                    PillButton(
                        "Записать и отдохнуть 20 минут",
                        {
                            vm.finishTimer(save = true)
                            vm.startTimer(SessionKind.REST, "", SessionKind.REST.defaultMinutes)
                        },
                        Modifier.fillMaxWidth(),
                        style = PillStyle.OUTLINE,
                    )
                }
            } else {
                val done = Cycle.sessionMinutes(t.startedAt, t.plannedMinutes, now)
                PillButton(
                    if (done > 0) "Закончить и записать ${formatMinutes(done)}" else "Закончить и записать",
                    { vm.finishTimer(save = true) },
                    Modifier.fillMaxWidth(),
                    style = PillStyle.OUTLINE,
                    enabled = done > 0,
                )
            }
            PillButton(
                "Отменить без записи",
                { vm.finishTimer(save = false) },
                Modifier.fillMaxWidth(),
                style = PillStyle.TEXT,
                height = if (finished) 44.dp else 48.dp,
                textSize = 15,
                textColor = Palette.ink2,
            )
        }
    }
}

/**
 * Таймер-благовоние: палочка сгорает сверху вниз, слева шкала минут.
 * Порт скрипта incense.js из макета: те же пропорции и отступы.
 */
@Composable
private fun IncenseTimer(totalMinutes: Int, elapsedMinutes: Float, modifier: Modifier) {
    val ash = Palette.ink2
    val stick = Palette.ink
    val ember = Palette.ember
    val dish = Palette.sunken
    val measurer = rememberTextMeasurer()
    val labelStyle = sans(11).copy(color = ash, textAlign = TextAlign.End)
    Canvas(modifier.semantics { contentDescription = "Прошло ${elapsedMinutes.toInt()} из $totalMinutes минут" }) {
        val tot = totalMinutes.coerceAtLeast(1).toFloat()
        val el = elapsedMinutes.coerceIn(0f, tot)
        val u = 1.dp.toPx()
        val cx = size.width * 0.62f
        val y0 = 56 * u
        val y1 = size.height - 34 * u
        val len = y1 - y0
        val ey = y0 + len * el / tot

        var m = 0
        while (m <= totalMinutes) {
            val y = y0 + len * m / tot
            val major = m % 15 == 0
            val w = (if (major) 10 else 5) * u
            drawRect(
                ash.copy(alpha = if (m < el) 0x55 / 255f else 0xAA / 255f),
                topLeft = Offset(cx - 14 * u - w, y - 0.6f * u),
                size = Size(w, 1.2f * u),
            )
            if (major) {
                val layout = measurer.measure("$m", labelStyle)
                drawText(layout, topLeft = Offset(cx - 30 * u - layout.size.width, y - 7 * u))
            }
            m += 5
        }
        if (el > 0) {
            val n = maxOf(2, floor((ey - y0) / (6 * u)).toInt())
            for (i in 0 until n) {
                val y = y0 + (ey - y0 - 6 * u) * i / n
                val x = cx + sin(i * 1.7f) * 1.2f * u
                drawLine(ash.copy(alpha = 0x88 / 255f), Offset(x, y), Offset(x, y + 2.6f * u), 2 * u, StrokeCap.Round)
            }
        }
        drawRoundRect(stick, Offset(cx - 2.5f * u, ey), Size(5 * u, y1 - ey + 12 * u), CornerRadius(2 * u))
        val smoke = Path().apply {
            val top = ey - 4 * u
            moveTo(cx, top)
            for (i in 1..8) {
                val y = top - top * i / 8
                quadraticTo(
                    cx + (if (i % 2 == 1) 9 else -9) * (0.4f + i * 0.12f) * u,
                    y + top / 16,
                    cx + sin(i.toFloat()) * i * 1.3f * u,
                    y,
                )
            }
        }
        drawPath(smoke, ash.copy(alpha = 0x40 / 255f), style = Stroke(1.2f * u, cap = StrokeCap.Round))
        drawCircle(
            Brush.radialGradient(listOf(ember.copy(alpha = 0xAA / 255f), ember.copy(alpha = 0f)), center = Offset(cx, ey), radius = 22 * u),
            radius = 22 * u,
            center = Offset(cx, ey),
        )
        drawCircle(ember, radius = 4 * u, center = Offset(cx, ey))
        drawOval(dish, Offset(cx - 46 * u, y1 + 8 * u), Size(92 * u, 18 * u))
        drawOval(ash.copy(alpha = 0x55 / 255f), Offset(cx - 46 * u, y1 + 8 * u), Size(92 * u, 18 * u), style = Stroke(u))
    }
}

// ---------- Итоги ----------

@Composable
private fun WeekMinutes(sessions: List<Session>, today: LocalDate) {
    val m = Cycle.minutesLast7(sessions, today)
    val total = m.values.sum()
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader("7 дней", size = 22, hint = if (total > 0) "всего ${formatMinutes(total)}" else null)
        if (total == 0) {
            HintText("Пока ни одной сессии.", size = 14)
        } else {
            val max = m.values.max().coerceAtLeast(1)
            SessionKind.entries.forEach { k ->
                val v = m[k] ?: 0
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(k.title, style = sans(14), color = Palette.ink)
                        Text(if (v == 0) "—" else formatMinutes(v), style = sans(14, 600), color = Palette.ink)
                    }
                    Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(Palette.sunken)) {
                        if (v > 0) {
                            Box(Modifier.fillMaxWidth(v.toFloat() / max).height(5.dp).clip(RoundedCornerShape(3.dp)).background(Palette.ink2))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionRow(s: Session) {
    Column {
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(s.task.ifBlank { s.kind.title }, style = sans(15), color = Palette.ink)
                Text("${ruShort(LocalDate.parse(s.date))} · ${s.kind.title.lowercase()}", style = sans(12), color = Palette.ink2)
            }
            Text(formatMinutes(s.actualMinutes), style = sans(15, 500), color = Palette.ink)
        }
        Divider()
    }
}

