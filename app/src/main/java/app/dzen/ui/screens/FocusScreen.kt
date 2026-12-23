package app.dzen.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.dzen.data.Session
import app.dzen.data.SessionKind
import app.dzen.data.TimerState
import app.dzen.domain.Cycle
import app.dzen.notify.Notifications
import app.dzen.ui.Dot
import app.dzen.ui.DzenViewModel
import app.dzen.ui.FieldBox
import app.dzen.ui.HintText
import app.dzen.ui.Lucide
import app.dzen.ui.Nebula
import app.dzen.ui.NebulaFill
import app.dzen.ui.PageHeader
import app.dzen.ui.PillButton
import app.dzen.ui.PillStyle
import app.dzen.ui.RoundIconButton
import app.dzen.ui.Section
import app.dzen.ui.Sheet
import app.dzen.ui.TabPage
import app.dzen.ui.formatMinutes
import app.dzen.ui.plural
import app.dzen.ui.ruShort
import app.dzen.ui.theme.Palette
import app.dzen.ui.theme.Slopes
import app.dzen.ui.theme.display
import app.dzen.ui.theme.sans
import java.time.LocalDate
import kotlin.math.sin
import kotlinx.coroutines.delay

private data class ModeInfo(
    val habit: Int,
    val stickName: String,
    val genitive: String,
    val about: String,
    val needsTask: Boolean,
    val color: Color,
)

private val SessionKind.info: ModeInfo
    get() = when (this) {
        SessionKind.FOCUS -> ModeInfo(
            11,
            "Одно\u00ADзадач\u00ADность",
            "однозадачности",
            "Одна вещь перед глазами, одна в голове. Телефон — из комнаты (сигнал прозвучит), все вкладки, кроме одной, закрыты.",
            true,
            Palette.ember,
        )
        SessionKind.WORK -> ModeInfo(
            5,
            "Глубо\u00ADкая\nработа",
            "глубокой работы",
            "Блок фокуса из видео: 90 минут работы, затем 20 минут настоящего отдыха. Длину подбери под себя — жёсткой «нормы» наука не даёт.",
            true,
            Palette.violet,
        )
        SessionKind.REST -> ModeInfo(
            5,
            "Отдых",
            "отдыха",
            "Настоящий отдых: прогулка, взгляд в окно, тишина. Не скроллинг. Перерывы снимают усталость — это их честная цель.",
            false,
            Palette.green,
        )
        SessionKind.SILENCE -> ModeInfo(
            12,
            "Тишина",
            "тишины",
            "Без телефона, музыки и задачи. Первые минуты будут неудобными — это ожидаемо, их нужно просто выдержать. Положи телефон экраном вниз или в другую комнату.",
            false,
            Palette.blue,
        )
    }

@Composable
fun FocusScreen(vm: DzenViewModel, outer: PaddingValues, onExit: (save: Boolean) -> Unit) {
    val timer by vm.timer.collectAsStateWithLifecycle()
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val lockReady = rememberLockReady()
    val context = LocalContext.current
    // Здесь, а не в TimerSetup: он исчезает сразу после старта, и ответ на запрос потерялся бы.
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.showRunningTimer()
    }

    val t = timer
    if (t != null) {
        RunningTimer(vm, t, locked = settings.focusLock && lockReady, outer, onExit)
        return
    }
    TabPage(outer, Nebula.Ember) {
        PageHeader("Фокус", "Одна сессия: работа, отдых или тишина")
        if (settings.focusLock && !lockReady) FocusLockAlert()
        TimerSetup(onTest = vm::testSignal) { kind, task, minutes ->
            vm.startTimer(kind, task, minutes)
            // Без разрешения не видно ни обратного отсчёта в шторке, ни сигнала об окончании.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !Notifications.canPost(context)) {
                askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        WeekMinutes(sessions, today)
        val recent = sessions.take(15)
        if (recent.isNotEmpty()) {
            Section("Последние сессии", gap = 8.dp) { recent.forEach { SessionRow(it) } }
        }
    }
}

// ---------- Выбор сессии ----------

@Composable
private fun TimerSetup(onTest: (SessionKind) -> Unit, onStart: (SessionKind, String, Int) -> Unit) {
    var kind by rememberSaveable { mutableStateOf(SessionKind.FOCUS) }
    var minutes by rememberSaveable { mutableIntStateOf(SessionKind.FOCUS.defaultMinutes) }
    var task by rememberSaveable { mutableStateOf("") }
    val info = kind.info

    Sheet(radius = 28.dp, padding = PaddingValues(14.dp), gap = 16.dp) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SessionKind.entries.forEach { k ->
                val selected = k == kind
                Stick(
                    minutes = if (selected) minutes else k.defaultMinutes,
                    name = k.info.stickName,
                    selected = selected,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = {
                        kind = k
                        minutes = k.defaultMinutes
                    },
                )
            }
        }
        Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("${kind.title} · привычка ${info.habit}", style = sans(14, 600), color = Palette.emberText)
            Text(info.about, style = sans(15, lh = 1.45), color = Palette.soft)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Длина", style = sans(15), color = Palette.muted, modifier = Modifier.weight(1f))
            RoundIconButton(
                Lucide.Minus,
                "Меньше",
                { minutes = (minutes - 5).coerceAtLeast(5) },
                size = 44.dp,
                background = Palette.raise,
                enabled = minutes > 5,
            )
            Text("$minutes мин", style = display(22), color = Palette.text, textAlign = TextAlign.Center, modifier = Modifier.width(98.dp))
            RoundIconButton(
                Lucide.Plus,
                "Больше",
                { minutes = (minutes + 5).coerceAtMost(180) },
                size = 44.dp,
                background = Palette.raise,
                enabled = minutes < 180,
            )
        }
        if (info.needsTask) {
            FieldBox(task, { task = it }, "Одна задача", placeholder = "Например: черновик главы 3", singleLine = true)
        }
        PillButton(
            "Начать · $minutes ${plural(minutes, "минута", "минуты", "минут")}",
            { onStart(kind, if (info.needsTask) task.trim() else "", minutes) },
            Modifier.fillMaxWidth(),
            icon = Lucide.Play,
            enabled = !info.needsTask || task.isNotBlank(),
        )
        // ВРЕМЕННО: убрать, когда сигнал проверен на телефоне.
        PillButton("Проверить звук · 10 секунд", { onTest(kind) }, Modifier.fillMaxWidth(), style = PillStyle.RAISE, height = 52.dp, icon = Lucide.Bell)
    }
}

/** Палочка благовония: её длина показывает длину сессии. */
@Composable
private fun Stick(minutes: Int, name: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .heightIn(min = 300.dp)
            .clip(RoundedCornerShape(20.dp))
            .then(if (selected) Modifier.background(Slopes.ember) else Modifier.background(Palette.well))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = "${name.replace("\u00AD", "").replace("\n", " ")}, $minutes мин" }
            .padding(start = 4.dp, end = 4.dp, top = 16.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Bottom),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(Modifier.size(10.dp)) {
                if (selected) {
                    val r = 17.dp.toPx()
                    drawCircle(Brush.radialGradient(0.2f to Palette.emberText.copy(alpha = 0.7f), 1f to Palette.emberText.copy(alpha = 0f), center = center, radius = r), r)
                }
                drawCircle(if (selected) Color(0xFFFFE3CC) else Palette.faint)
            }
            Box(
                Modifier
                    // 1,9 dp на минуту, но не выше 171: иначе подпись «Глубокая работа» не помещается.
                    .size(5.dp, (minutes * 1.9f).coerceIn(12f, 171f).dp)
                    .background(if (selected) Color.White else Palette.ring, RoundedCornerShape(1.dp)),
            )
            Box(Modifier.size(40.dp, 5.dp).background(if (selected) Color(0x66FFFFFF) else Color(0xFF3A3A3A), RoundedCornerShape(3.dp)))
        }
        Text("$minutes", style = display(28, 500), color = Palette.text)
        Text(
            name,
            // Название из одного слова переносится по мягким переносам, в том числе при крупном шрифте.
            style = sans(12, if (selected) 600 else 400).copy(hyphens = Hyphens.Auto),
            color = if (selected) Color.White else Palette.muted,
            textAlign = TextAlign.Center,
            minLines = 2,
        )
    }
}

// ---------- Идёт сессия ----------

@Composable
private fun RunningTimer(vm: DzenViewModel, t: TimerState, locked: Boolean, outer: PaddingValues, onExit: (save: Boolean) -> Unit) {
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
    val work = Cycle.isWork(t.kind)
    // Рабочую сессию раньше времени не закончить одним нажатием: сначала прозвучит фраза.
    val stop = { save: Boolean -> if (Cycle.guardsFocus(t, System.currentTimeMillis())) onExit(save) else vm.finishTimer(save) }

    Box(Modifier.fillMaxSize().background(Palette.bg)) {
        NebulaFill(Nebula.Ember, Modifier.fillMaxWidth().height(560.dp))
        Column(
            Modifier
                .fillMaxSize()
                .padding(outer)
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PageHeader("Фокус") {
                Row(
                    Modifier.clip(CircleShape).background(Color(0x1AFFFFFF)).heightIn(min = 36.dp).padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Dot(info.color)
                    Text(t.kind.title + if (finished) " · готово" else "", style = sans(14, 500), color = Palette.text)
                }
            }
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                IncenseTimer(t.plannedMinutes, (total - left) / 60_000f, Modifier.width(150.dp).fillMaxHeight())
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (finished) {
                        Text("Время вышло", style = sans(46, 500, 1.05).copy(letterSpacing = (-1.6).sp), color = Palette.text)
                        Text(
                            "${t.plannedMinutes} ${plural(t.plannedMinutes, "минута", "минуты", "минут")} ${info.genitive}",
                            style = sans(15),
                            color = Palette.soft,
                        )
                    } else {
                        val sec = (left + 999) / 1000
                        Countdown("%d:%02d".format(sec / 60, sec % 60))
                        Text("осталось из ${t.plannedMinutes} ${plural(t.plannedMinutes, "минуты", "минут", "минут")}", style = sans(15), color = Palette.soft)
                    }
                    Spacer(Modifier.height(10.dp))
                    if (t.task.isNotBlank()) {
                        Text("Одна задача", style = sans(13), color = Palette.muted)
                        Text(t.task, style = display(22, lh = 1.35), color = Palette.text)
                    }
                    HintText(
                        when {
                            finished && work -> "Запиши сессию. После рабочего блока — настоящий отдых: прогулка, окно, тишина."
                            finished -> "Запиши сессию: в неделе будет видно, сколько было отдыха и тишины."
                            work && locked -> "Другие приложения закрыты до конца сессии. Сигнал прозвучит по окончании."
                            t.kind == SessionKind.SILENCE -> "Отложи телефон. Сигнал прозвучит по окончании."
                            else -> "Сигнал прозвучит по окончании — можно убрать телефон. Таймер идёт и при закрытом приложении."
                        },
                    )
                }
            }
            if (finished) {
                PillButton("Записать ${formatMinutes(t.plannedMinutes)}", { vm.finishTimer(save = true) }, Modifier.fillMaxWidth(), icon = Lucide.Check)
                if (work) {
                    PillButton(
                        "Записать и отдохнуть 20 минут",
                        {
                            vm.finishTimer(save = true)
                            vm.startTimer(SessionKind.REST, "", SessionKind.REST.defaultMinutes)
                        },
                        Modifier.fillMaxWidth(),
                        style = PillStyle.GLASS,
                        brush = Slopes.green,
                        height = 52.dp,
                        icon = Lucide.Leaf,
                    )
                }
            } else {
                val done = Cycle.sessionMinutes(t.startedAt, t.plannedMinutes, now)
                PillButton(
                    if (done > 0) "Закончить и записать ${formatMinutes(done)}" else "Закончить и записать",
                    { stop(true) },
                    Modifier.fillMaxWidth(),
                    icon = Lucide.Square,
                    enabled = done > 0,
                )
            }
            PillButton("Отменить без записи", { stop(false) }, Modifier.fillMaxWidth(), style = PillStyle.CARD, height = 52.dp)
        }
    }
}

/**
 * Таймер-благовоние: палочка сгорает сверху вниз, слева шкала минут, от уголька поднимается дым.
 * Размеры — из макета: шкала начинается на 80 dp, чтобы дыму было куда подниматься.
 */
@Composable
private fun IncenseTimer(totalMinutes: Int, elapsedMinutes: Float, modifier: Modifier) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier.semantics { contentDescription = "Прошло ${elapsedMinutes.toInt()} из $totalMinutes минут" }) {
        val tot = totalMinutes.coerceAtLeast(1).toFloat()
        val u = 1.dp.toPx()
        val cx = 96 * u
        val y0 = 80 * u
        val y1 = size.height - 26 * u
        val ey = y0 + (y1 - y0) * elapsedMinutes.coerceIn(0f, tot) / tot
        val ember = Offset(cx, ey)

        // Шкала каждые 5 минут, подписи каждые 15; у длинных сессий реже, чтобы подписи не слипались.
        val label = if (totalMinutes > 120) 30 else 15
        for (m in 0..totalMinutes step 5) {
            val y = y0 + (y1 - y0) * m / tot
            val major = m % label == 0
            val w = (if (major) 14 else 8) * u
            drawRect(if (major) Palette.muted else Color(0xFF5C5C5C), Offset(60 * u - w, y - 0.75f * u), Size(w, 1.5f * u))
            if (major) {
                val text = measurer.measure("$m", sans(13).copy(color = Palette.muted))
                drawText(text, topLeft = Offset(18 * u, y - text.size.height / 2f))
            }
        }

        drawCircle(
            Brush.radialGradient(0f to Color(0x99FF7A2D), 0.35f to Color(0x33FF5A14), 1f to Color(0x00FF5A14), center = ember, radius = 90 * u),
            90 * u,
            ember,
        )
        // Дым: две встречные волны, которые расходятся кверху.
        fun smoke(k: Float) = Path().apply {
            moveTo(cx, ey)
            for (i in 1..40) {
                val s = i / 40f
                lineTo(cx + k * (3 + 20 * s) * sin(8.98f * s) * u, ey - (ey - 4 * u) * s)
            }
        }
        val main = smoke(1f)
        fun trail(path: Path, width: Float, color: Long) =
            drawPath(path, Color(color), style = Stroke(width * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
        trail(main, 14f, 0x0AFFFFFF)
        trail(main, 5f, 0x1FFFFFFF)
        trail(smoke(-0.7f), 3f, 0x1AFFFFFF)
        trail(main, 1.5f, 0x73FFFFFF)

        drawRect(Color(0x26FFFFFF), Offset(cx - u, y0), Size(2 * u, ey - y0))
        drawOval(Palette.raise, Offset(cx - 46 * u, y1 - 8 * u), Size(92 * u, 18 * u))
        drawOval(Color(0x33FFFFFF), Offset(cx - 46 * u, y1 - 8 * u), Size(92 * u, 18 * u), style = Stroke(u))
        if (y1 > ey) {
            drawRoundRect(
                Brush.verticalGradient(listOf(Palette.emberText, Color(0xFF6B5A52)), startY = ey, endY = y1),
                Offset(cx - 3 * u, ey),
                Size(6 * u, y1 - ey),
                CornerRadius(2 * u),
            )
        }
        val r = 22 * u
        drawCircle(Brush.radialGradient(0.25f to Color(0xE6FF7A2D), 1f to Color(0x00FF7A2D), center = ember, radius = r), r, ember)
        drawCircle(Color(0xFFFFD0A8), 7 * u, ember)
    }
}

/** Остаток времени: 76 sp по макету, а если рядом с палочкой столько не помещается — мельче. */
@Composable
internal fun Countdown(text: String) {
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        fun style(size: Int) = sans(size, 300, 1.0).copy(letterSpacing = (-0.046).em)
        // Меряем нули, а не сами цифры, чтобы размер не прыгал каждую секунду. Запас — на цифры шире нуля.
        val template = text.replace(Regex("\\d"), "0")
        val room = constraints.maxWidth * 0.95f
        val density = LocalDensity.current
        val size = remember(template, room, density) {
            (76 downTo 28 step 2).firstOrNull { measurer.measure(template, style(it), softWrap = false, maxLines = 1).size.width <= room } ?: 28
        }
        Text(text, style = style(size), color = Palette.text, maxLines = 1, softWrap = false)
    }
}

// ---------- Итоги ----------

@Composable
private fun WeekMinutes(sessions: List<Session>, today: LocalDate) {
    val m = Cycle.minutesLast7(sessions, today)
    val total = m.values.sum()
    Section("7 дней", if (total > 0) "всего ${formatMinutes(total)}" else null) {
        Sheet(padding = PaddingValues(18.dp)) {
            if (total == 0) {
                HintText("Пока ни одной сессии.")
            } else {
                // Порядок макета: сначала работа, потом тишина и отдых.
                val order = listOf(SessionKind.FOCUS, SessionKind.WORK, SessionKind.SILENCE, SessionKind.REST)
                Row(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(7.dp)), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    order.filter { (m[it] ?: 0) > 0 }.forEach { k ->
                        Box(Modifier.weight(m.getValue(k).toFloat()).fillMaxHeight().background(k.info.color, RoundedCornerShape(2.dp)))
                    }
                }
                order.forEach { k ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Dot(k.info.color, 10.dp)
                        Text(k.title, style = sans(15), color = Palette.text, modifier = Modifier.weight(1f))
                        Text(m[k]?.takeIf { it > 0 }?.let(::formatMinutes) ?: "—", style = sans(15, 600), color = Palette.text)
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionRow(s: Session) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Palette.card).padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(s.task.ifBlank { s.kind.title }, style = sans(16, 500), color = Palette.text)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Dot(s.kind.info.color)
                Text("${ruShort(LocalDate.parse(s.date))} · ${s.kind.title.lowercase()}", style = sans(13), color = Palette.muted)
            }
        }
        Text("${s.actualMinutes}м", style = sans(16, 500), color = Palette.soft)
    }
}
