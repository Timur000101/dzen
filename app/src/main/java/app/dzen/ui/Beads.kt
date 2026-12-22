package app.dzen.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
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
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.dzen.ui.theme.Palette
import app.dzen.ui.theme.display
import app.dzen.ui.theme.sans
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Бусины — главный образ приложения (привычка 3): каждый день цикла — бусина на нити.
 * В стиле «Ночь» нить стала созвездием: отмеченные дни светятся, пропуск — пустой круг, но линия не рвётся.
 */
enum class BeadKind { DONE, MISSED, TODAY, TODAY_DONE, FUTURE }

private val BeadKind.isDone get() = this == BeadKind.DONE || this == BeadKind.TODAY_DONE
private val BeadKind.isToday get() = this == BeadKind.TODAY || this == BeadKind.TODAY_DONE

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

/** Индекс сегодняшнего дня в цикле или -1, если цикл уже пройден. */
fun todayIndex(dayNumber: Int, cycleDays: Int): Int = if (dayNumber in 1..cycleDays) dayNumber - 1 else -1

private fun describe(beads: List<BeadKind>): String =
    "Отмечено ${beads.count { it.isDone }} из ${beads.size}, пропусков ${beads.count { it == BeadKind.MISSED }}"

/** Галочка Lucide вписана в квадрат [size] с центром [c]. */
fun DrawScope.checkMark(c: Offset, size: Float, color: Color) {
    val u = size / 24
    val p = Path().apply {
        moveTo(c.x + 8 * u, c.y - 6 * u)
        lineTo(c.x - 3 * u, c.y + 5 * u)
        lineTo(c.x - 8 * u, c.y)
    }
    drawPath(p, color, style = Stroke(2.4f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** Кисть свечения с центром в нуле: одна на все бусины, рисуется со сдвигом. */
private fun DrawScope.glowBrush(bead: Float, alpha: Float, spread: Dp): Pair<Brush, Float> {
    val r = bead / 2 + spread.toPx()
    val edge = bead / 2 / r
    return Brush.radialGradient(
        edge * 0.8f to Color.White.copy(alpha = alpha),
        1f to Color.White.copy(alpha = 0f),
        center = Offset.Zero,
        radius = r,
    ) to r
}

private fun DrawScope.glow(c: Offset, glow: Pair<Brush, Float>) =
    translate(c.x, c.y) { drawCircle(glow.first, glow.second, Offset.Zero) }

private fun DrawScope.hollowBead(c: Offset, d: Float, fill: Color, stroke: Color, width: Float) {
    drawCircle(fill, d / 2, c)
    drawCircle(stroke, d / 2 - width / 2, c, style = Stroke(width))
}

private const val PER_ROW = 10

// Отклонение каждой бусины от строки, dp. Числа из макета, для длинных циклов повторяются каждые 30 дней.
private val threadJitter = intArrayOf(
    0, -6, 5, -3, 7, -5, 4, -7, 3, -2,
    6, -4, 5, -6, 2, -5, 6, -3, 4, -6,
    3, -5, 6, -2, 5, -6, 3, -4, 6, 0,
)

/**
 * Нить цикла созвездием: змейка по 10 дней в ряд. Пройденное — сплошная линия, впереди — пунктир.
 * Высота растёт с длиной цикла: 30 дней — три ряда, 90 — девять.
 */
@Composable
fun CycleThread(beads: List<BeadKind>, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val rows = (beads.size + PER_ROW - 1) / PER_ROW
    Canvas(modifier.fillMaxWidth().height((54 + 52 * (rows - 1).coerceAtLeast(0)).dp).semantics { contentDescription = describe(beads) }) {
        if (beads.isEmpty()) return@Canvas
        val pad = 20.dp.toPx()
        val step = (size.width - 2 * pad) / (PER_ROW - 1)
        fun pos(i: Int): Offset {
            val row = i / PER_ROW
            val col = i % PER_ROW
            val x = if (row % 2 == 1) size.width - pad - col * step else pad + col * step
            return Offset(x, pad + (row * 52 + threadJitter[i % threadJitter.size]).dp.toPx())
        }

        // Последний прожитый день: до него линия сплошная.
        val last = beads.indexOfLast { it != BeadKind.FUTURE }.coerceAtLeast(0)
        fun line(from: Int, to: Int) = Path().apply {
            pos(from).let { moveTo(it.x, it.y) }
            for (i in from + 1..to) pos(i).let { lineTo(it.x, it.y) }
        }
        if (last < beads.lastIndex) {
            val dash = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 4.dp.toPx()))
            drawPath(line(last, beads.lastIndex), Color(0x4DFFFFFF), style = Stroke(1.25.dp.toPx(), join = StrokeJoin.Round, pathEffect = dash))
        }
        drawPath(line(0, last), Color(0xB3FFFFFF), style = Stroke(1.5.dp.toPx(), join = StrokeJoin.Round))

        val bead = 20.dp.toPx()
        val big = 28.dp.toPx()
        val soft = glowBrush(bead, 0.42f, 9.dp)
        beads.forEachIndexed { i, kind ->
            val p = pos(i)
            when (kind) {
                BeadKind.DONE -> {
                    glow(p, soft)
                    drawCircle(Color.White, bead / 2, p)
                    checkMark(p, 12.dp.toPx(), Palette.beadHole)
                }
                BeadKind.MISSED -> hollowBead(p, bead, Palette.beadHole, Color.White, 1.5.dp.toPx())
                BeadKind.FUTURE -> drawCircle(Color(0x80FFFFFF), 3.dp.toPx(), p)
                BeadKind.TODAY, BeadKind.TODAY_DONE -> {
                    drawCircle(Color(0x2EFFFFFF), 20.dp.toPx(), p)
                    glow(p, glowBrush(big, 0.5f, 12.dp))
                    if (kind == BeadKind.TODAY_DONE) {
                        drawCircle(Color.White, big / 2, p)
                        checkMark(p, 16.dp.toPx(), Palette.beadHole)
                    } else {
                        hollowBead(p, big, Palette.beadHole, Color.White, 2.5.dp.toPx())
                        val n = measurer.measure("${i + 1}", sans(12, 700).copy(color = Color.White))
                        drawText(n, topLeft = Offset(p.x - n.size.width / 2f, p.y - n.size.height / 2f))
                    }
                }
            }
            if (kind.isToday || i == 0 || i == beads.lastIndex) {
                val style = if (kind.isToday) sans(12, 600).copy(color = Color.White) else sans(12, 500).copy(color = Color(0xCCFFFFFF))
                val label = measurer.measure(if (kind.isToday) "сегодня" else "${i + 1}", style)
                val gap = if (kind.isToday) 21 else if (kind == BeadKind.FUTURE) 10 else 14
                // Подпись крайней бусины не должна вылезать за карточку.
                val x = (p.x - label.size.width / 2f).coerceIn(0f, (size.width - label.size.width).coerceAtLeast(0f))
                drawText(label, topLeft = Offset(x, p.y + gap.dp.toPx()))
            }
        }
    }
}

private val ringJitter = intArrayOf(
    -2, 2, -5, 3, -6, 0, -7, 1, -4, 3, -6, 1, -7, 2, -4,
    3, -5, 0, -6, 3, -5, 2, -7, 0, -6, 1, -4, 3, -6, 1,
)

/** Замкнутое созвездие в конце цикла. Для 60 и 90 дней бусины мельче, чтобы не слипались. */
@Composable
fun BeadRing(beads: List<BeadKind>, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.size(270.dp).semantics { contentDescription = describe(beads) }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(270.dp)) {
            if (beads.isEmpty()) return@Canvas
            val scale = min(1f, 30f / beads.size * 1.25f)
            val points = beads.indices.map { i ->
                val a = Math.toRadians(-90.0 + 360.0 * i / beads.size)
                val r = (119 + ringJitter[i % ringJitter.size] * scale).dp.toPx()
                center + Offset(r * cos(a).toFloat(), r * sin(a).toFloat())
            }
            val path = Path().apply {
                points.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
                close()
            }
            drawPath(path, Color(0xB3FFFFFF), style = Stroke(1.5.dp.toPx(), join = StrokeJoin.Round))
            val d = 16.dp.toPx() * scale
            val glow = glowBrush(d, 0.5f, 10.dp * scale)
            beads.forEachIndexed { i, kind ->
                if (kind.isDone) {
                    glow(points[i], glow)
                    drawCircle(Color.White, d / 2, points[i])
                } else {
                    hollowBead(points[i], d, Nebula.Card.ground, Color.White, 1.5.dp.toPx() * scale)
                }
            }
        }
        content()
    }
}

/** Пройденный цикл в истории: кольцо из бусин по дням и число отмеченных в центре. */
@Composable
fun MiniRing(beads: List<BeadKind>, done: Int, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier.size(76.dp).semantics { contentDescription = describe(beads) }) {
        val r = 34.dp.toPx()
        drawCircle(Color(0x40FFFFFF), r, style = Stroke(1.dp.toPx()))
        val scale = min(1f, 30f / beads.size.coerceAtLeast(1))
        beads.forEachIndexed { i, kind ->
            val a = Math.toRadians(-90.0 + 360.0 * i / beads.size)
            val p = center + Offset(r * cos(a).toFloat(), r * sin(a).toFloat())
            if (kind.isDone) {
                drawCircle(Palette.violetText, 3.dp.toPx() * scale, p)
            } else {
                hollowBead(p, 5.dp.toPx() * scale, Palette.card, Color(0x80FFFFFF), 1.dp.toPx() * scale)
            }
        }
        val n = measurer.measure("$done", display(20, 500, 1.0).copy(color = Palette.text))
        drawText(n, topLeft = Offset(center.x - n.size.width / 2f, center.y - n.size.height / 2f))
    }
}

/** Дни цикла плитками, по 15 в ряд: компактный вид на экране «13». */
@Composable
fun DayGrid(beads: List<BeadKind>, modifier: Modifier = Modifier) {
    val perRow = 15
    val rows = (beads.size + perRow - 1) / perRow
    Canvas(modifier.fillMaxWidth().height((rows * 23 - 5).coerceAtLeast(0).dp).semantics { contentDescription = describe(beads) }) {
        val gap = 5.dp.toPx()
        val cell = Size((size.width - gap * (perRow - 1)) / perRow, 18.dp.toPx())
        val radius = CornerRadius(6.dp.toPx())
        beads.forEachIndexed { i, kind ->
            val at = Offset(i % perRow * (cell.width + gap), i / perRow * (cell.height + gap))
            if (kind.isToday) {
                // Сегодня — контур, а отмеченное сегодня — тот же контур с заливкой внутри.
                val w = 2.dp.toPx()
                drawRoundRect(Color.White, at + Offset(w / 2, w / 2), Size(cell.width - w, cell.height - w), CornerRadius(5.dp.toPx()), style = Stroke(w))
                if (kind.isDone) {
                    val inset = 2 * w
                    drawRoundRect(Color.White, at + Offset(inset, inset), Size(cell.width - 2 * inset, cell.height - 2 * inset), CornerRadius(2.dp.toPx()))
                }
            } else {
                val color = when (kind) {
                    BeadKind.MISSED -> Palette.shade
                    BeadKind.FUTURE -> Color(0x26FFFFFF)
                    else -> Color.White
                }
                drawRoundRect(color, at, cell, radius)
            }
        }
    }
}

/** Точки для выбора длины цикла: каждая точка — день, по 15 в ряд. */
@Composable
fun LengthDots(days: Int, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(54.dp)) {
        val d = 4.dp.toPx()
        val dx = min(6.dp.toPx(), (size.width - d) / 14)
        for (i in 0 until days) drawCircle(color, d / 2, Offset(d / 2 + i % 15 * dx, d / 2 + i / 15 * 9.dp.toPx()))
    }
}
