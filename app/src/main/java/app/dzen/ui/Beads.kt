package app.dzen.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.dzen.ui.theme.Sans
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Бусины — главный образ приложения (привычка 3): каждый день цикла — бусина на нити.
 * Пропуск оставляет пустую бусину, но нить не рвётся; возвращение после пропуска отмечено узелком.
 */
enum class BeadKind { DONE, MISSED, TODAY, TODAY_DONE, FUTURE }

@Immutable
data class BeadColors(val thread: Color, val threadHi: Color, val ground: Color, val muted: Color, val check: Color)

@Composable
fun beadColors(ground: Color = Palette.surface): BeadColors =
    BeadColors(Palette.thread, Palette.threadHi, ground, Palette.ink2, Palette.onThread)

/** Заполненная бусина: блик сверху слева, как в макете. */
fun DrawScope.fullBead(c: Offset, d: Float, colors: BeadColors) {
    val brush = Brush.radialGradient(
        0f to colors.threadHi,
        0.55f to colors.thread,
        center = Offset(c.x - d / 2 + d * 0.34f, c.y - d / 2 + d * 0.30f),
        radius = d * 0.65f,
    )
    drawCircle(brush, radius = d / 2, center = c)
}

fun DrawScope.checkMark(c: Offset, d: Float, color: Color, width: Float = 2.dp.toPx()) {
    val q = d * 0.26f
    val p = Path().apply {
        moveTo(c.x - q, c.y + 0.05f * d)
        lineTo(c.x - q * 0.25f, c.y + q * 0.8f)
        lineTo(c.x + q * 1.1f, c.y - q * 0.75f)
    }
    drawPath(p, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

fun DrawScope.hollowBead(c: Offset, d: Float, fill: Color, stroke: Color, width: Float, dashed: Boolean = false) {
    drawCircle(fill, radius = d / 2, center = c)
    drawCircle(
        stroke,
        radius = d / 2 - width / 2,
        center = c,
        style = Stroke(width, pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx())) else null),
    )
}

/** Узелок на месте возвращения после пропуска. */
fun DrawScope.knot(c: Offset, colors: BeadColors, w: Float = 6.dp.toPx(), h: Float = 12.dp.toPx(), stroke: Float = 1.6.dp.toPx()) {
    for (deg in listOf(45f, -45f)) {
        rotate(deg, pivot = c) {
            val tl = Offset(c.x - w / 2, c.y - h / 2)
            drawOval(colors.ground, tl, Size(w, h))
            drawOval(colors.thread, tl, Size(w, h), style = Stroke(stroke))
        }
    }
}

/** Бусина вердикта «что говорят исследования»: полная, наполовину или пустая. */
fun DrawScope.verdictBead(c: Offset, d: Float, verdict: Verdict, colors: BeadColors) {
    when (verdict) {
        Verdict.GOOD -> fullBead(c, d, colors)
        Verdict.PARTLY -> {
            drawCircle(colors.ground, d / 2, c)
            drawArc(colors.thread, 90f, 180f, true, Offset(c.x - d / 2, c.y - d / 2), Size(d, d))
            val w = 1.5.dp.toPx()
            drawCircle(colors.thread, d / 2 - w / 2, c, style = Stroke(w))
        }
        Verdict.WEAK -> hollowBead(c, d, colors.ground, colors.thread, 1.5.dp.toPx())
    }
}

@Composable
fun VerdictBead(verdict: Verdict, size: Dp, modifier: Modifier = Modifier, ground: Color = Palette.bg) {
    val colors = beadColors(ground)
    Canvas(modifier.size(size)) { verdictBead(center, this.size.minDimension, verdict, colors) }
}

/** Одна бусина как значок: в легенде, на кнопке «отмечено», на станции дня. */
@Composable
fun BeadGlyph(kind: BeadKind, size: Dp, modifier: Modifier = Modifier, ground: Color = Palette.surface, check: Boolean = true) {
    val colors = beadColors(ground)
    Canvas(modifier.size(size)) {
        val d = this.size.minDimension
        when (kind) {
            BeadKind.DONE, BeadKind.TODAY_DONE -> {
                fullBead(center, d, colors)
                if (check) checkMark(center, d, colors.check, 1.6.dp.toPx())
            }
            BeadKind.MISSED -> hollowBead(center, d, colors.ground, colors.thread, 1.5.dp.toPx())
            BeadKind.TODAY -> hollowBead(center, d, colors.ground, colors.thread, 1.5.dp.toPx(), dashed = true)
            BeadKind.FUTURE -> drawCircle(colors.muted.copy(alpha = 0.4f), d * 0.16f, center)
        }
    }
}

/** Дни цикла в бусины. [days] — из CycleStatus: true — отмечен, false — пропуск, null — сегодня или впереди. */
fun cycleBeads(days: List<Boolean?>, todayIndex: Int, doneToday: Boolean): List<BeadKind> =
    days.mapIndexed { i, d ->
        when {
            i == todayIndex -> if (doneToday) BeadKind.TODAY_DONE else BeadKind.TODAY
            d == true -> BeadKind.DONE
            d == false -> BeadKind.MISSED
            else -> BeadKind.FUTURE
        }
    }

/**
 * Нить цикла змейкой по [perRow] бусин в ряд — порт scripts/thread.js из макета.
 * Высота растёт с длиной цикла: 30 дней — три ряда, 90 — девять.
 */
@Composable
fun CycleThread(
    beads: List<BeadKind>,
    modifier: Modifier = Modifier,
    bead: Dp = 22.dp,
    perRow: Int = 10,
    labelSize: Int = 14,
    todayLabel: String = "сегодня",
    ground: Color = Palette.surface,
) {
    val colors = beadColors(ground)
    val measurer = rememberTextMeasurer()
    val muted = Palette.ink2
    val n = beads.size
    val rows = max(1, ceil(n / perRow.toFloat()).toInt())
    val lab = (labelSize + 8).dp
    val rowStep = bead * 2.1f
    val height = bead * 1.6f + lab + rowStep * (rows - 1)
    val labelStyle = remember(labelSize, muted) { TextStyle(fontFamily = Sans, fontSize = labelSize.sp, color = muted, textAlign = TextAlign.Center) }
    val todayStyle = labelStyle.copy(color = colors.thread, fontWeight = FontWeight.SemiBold)

    Canvas(modifier.fillMaxWidth().height(height)) {
        if (n == 0) return@Canvas
        val b = bead.toPx()
        val w = size.width
        val rh = if (rows > 1) rowStep.toPx() else 0f
        val rr = max(rh / 2, b * 0.8f)
        val left = rr + b * 0.2f
        val right = w - rr - b * 0.2f
        val step = (right - left) / (perRow - 1)
        val top = b * 0.8f
        fun pos(i: Int): Offset {
            val r = i / perRow
            val c = i % perRow
            val x = if (r % 2 == 1) right - c * step else left + c * step
            return Offset(x, top + r * rh)
        }

        // Нить: прямые по рядам, на поворотах — дуга.
        val path = Path()
        for (i in 0 until n) {
            val p = pos(i)
            if (i == 0) {
                path.moveTo(p.x - b, p.y)
                path.lineTo(p.x, p.y)
                continue
            }
            val prev = pos(i - 1)
            if (prev.y != p.y) {
                val k = rr * 1.35f
                val s = if (((i - 1) / perRow) % 2 == 1) -1f else 1f
                path.cubicTo(prev.x + s * k, prev.y, p.x + s * k, p.y, p.x, p.y)
            } else {
                path.lineTo(p.x, p.y)
            }
        }
        val last = pos(n - 1)
        val lastReversed = ((n - 1) / perRow) % 2 == 1
        path.lineTo(last.x + if (lastReversed) -b else b, last.y)
        drawPath(path, colors.thread, style = Stroke(1.4.dp.toPx()))

        var had = false
        var prevDone = true
        beads.forEachIndexed { i, kind ->
            val p = pos(i)
            val done = kind == BeadKind.DONE || kind == BeadKind.TODAY_DONE
            if (done && had && !prevDone) {
                val q = pos(i - 1)
                val turn = q.y != p.y
                val sg = if (((i - 1) / perRow) % 2 == 1) -1f else 1f
                val k = if (turn) Offset(p.x + sg * rr, (p.y + q.y) / 2) else Offset((p.x + q.x) / 2, p.y)
                knot(k, colors)
            }
            if (kind == BeadKind.DONE) had = true
            if (kind == BeadKind.DONE || kind == BeadKind.MISSED) prevDone = kind == BeadKind.DONE

            val big = kind == BeadKind.TODAY || kind == BeadKind.TODAY_DONE
            val s = when {
                big -> b * 1.55f
                kind == BeadKind.FUTURE -> b * 0.32f
                else -> b
            }
            when (kind) {
                BeadKind.DONE, BeadKind.TODAY_DONE -> {
                    fullBead(p, s, colors)
                    checkMark(p, s, colors.check)
                }
                BeadKind.MISSED -> hollowBead(p, s, colors.ground, colors.thread, 1.5.dp.toPx())
                BeadKind.TODAY -> hollowBead(p, s, colors.ground, colors.thread, 2.dp.toPx(), dashed = true)
                BeadKind.FUTURE -> drawCircle(colors.muted.copy(alpha = 0.4f), s / 2, p)
            }
            if (i == 0 || i == n - 1 || big) {
                val text = if (big) todayLabel else "${i + 1}"
                val style = if (big) todayStyle else labelStyle
                val layout = measurer.measure(text, style)
                drawText(layout, topLeft = Offset(p.x - layout.size.width / 2f, p.y + s / 2 + 4.dp.toPx()))
            }
        }
    }
}

/**
 * Замкнутая нить в конце цикла: бусины по кругу от верхней точки, узел сверху.
 * Размер бусин уменьшается для длинных циклов, чтобы 60 и 90 дней тоже помещались.
 */
@Composable
fun BeadRing(beads: List<BeadKind>, modifier: Modifier = Modifier, ringSize: Dp = 232.dp, content: @Composable () -> Unit = {}) {
    val colors = beadColors()
    Box(modifier.size(ringSize), contentAlignment = androidx.compose.ui.Alignment.Center) {
        Canvas(Modifier.size(ringSize)) {
            val c = center
            val r = 96.dp.toPx() * size.minDimension / 232.dp.toPx()
            drawCircle(colors.thread, r, c, style = Stroke(1.4.dp.toPx()))
            val n = beads.size.coerceAtLeast(1)
            val scale = if (n <= 30) 1f else 30f / n * 1.4f
            val full = 15.dp.toPx() * scale.coerceAtMost(1f)
            val empty = 12.dp.toPx() * scale.coerceAtMost(1f)
            beads.forEachIndexed { i, kind ->
                val a = Math.toRadians(-90.0 + 360.0 * i / n)
                val p = Offset(c.x + r * cos(a).toFloat(), c.y + r * sin(a).toFloat())
                when (kind) {
                    BeadKind.DONE, BeadKind.TODAY_DONE -> fullBead(p, full, colors)
                    else -> hollowBead(p, empty, colors.ground, colors.thread, 1.4.dp.toPx())
                }
            }
            knot(Offset(c.x, c.y - r - 14.dp.toPx()), colors, 8.dp.toPx(), 16.dp.toPx(), 2.dp.toPx())
        }
        content()
    }
}

/** Мини-нить для выбора длины цикла: [rows] рядов по 10 бусин. */
@Composable
fun MiniThread(rows: Int, beadColor: Color, modifier: Modifier = Modifier) {
    val thread = Palette.thread
    Canvas(modifier.fillMaxWidth().height((rows * 6 + (rows - 1) * 5).dp)) {
        val d = 5.dp.toPx()
        val rowH = 6.dp.toPx()
        val gap = 5.dp.toPx()
        for (r in 0 until rows) {
            val y = r * (rowH + gap) + rowH / 2
            drawLine(thread, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            val step = (size.width - d) / 9
            for (i in 0 until 10) drawCircle(beadColor, d / 2, Offset(d / 2 + i * step, y))
        }
    }
}

/** Индекс сегодняшнего дня в цикле или -1, если цикл уже пройден. */
fun todayIndex(dayNumber: Int, cycleDays: Int): Int = if (dayNumber in 1..cycleDays) dayNumber - 1 else -1
