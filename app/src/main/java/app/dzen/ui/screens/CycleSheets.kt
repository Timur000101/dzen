package app.dzen.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.dzen.ui.DzenBottomSheet
import app.dzen.ui.FieldBox
import app.dzen.ui.Habits
import app.dzen.ui.HintText
import app.dzen.ui.MiniThread
import app.dzen.ui.Palette
import app.dzen.ui.PillButton
import app.dzen.ui.PillStyle
import app.dzen.ui.beadColors
import app.dzen.ui.fullBead
import app.dzen.ui.hollowBead
import app.dzen.ui.ruDecimal
import app.dzen.ui.theme.sans
import app.dzen.ui.theme.serif

/** Лист «Новая нить»: что делаю, якорь и длина цикла (привычка 3). */
@Composable
fun StartCycleSheet(
    initialName: String,
    initialAnchor: String,
    onStart: (name: String, anchor: String, days: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var anchor by rememberSaveable { mutableStateOf(initialAnchor) }
    var days by rememberSaveable { mutableIntStateOf(30) }
    DzenBottomSheet(onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Новая нить", style = sans(13), color = Palette.ink2)
            Text("Привычка цикла", style = serif(24), color = Palette.ink)
        }
        FieldBox(name, { name = it }, "Что делаю", placeholder = "Стакан воды перед каждой едой")
        FieldBox(anchor, { anchor = it }, "Якорь: после чего и где", placeholder = "После утреннего кофе, за столом")
        HintText("Формулируй как действие («делать X»), а не запрет. Якорь — конкретные момент и место.")
        Text("Длина нити", style = sans(15, 600), color = Palette.ink)
        Row(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(30, 60, 90).forEach { d ->
                val selected = d == days
                val shape = RoundedCornerShape(16.dp)
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(shape)
                        .background(if (selected) Palette.threadSoft else Palette.bg)
                        .then(if (selected) Modifier.border(1.5.dp, Palette.thread, shape) else Modifier)
                        .clickable(role = Role.RadioButton) { days = d }
                        .padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    MiniThread(rows = d / 30, beadColor = if (selected) Palette.thread else Palette.ink2)
                    Text("$d дней", style = sans(15, 600), color = if (selected) Palette.thread else Palette.ink)
                }
            }
        }
        HintText(Habits.cycleLengthNote, size = 12)
        PillButton("Начать цикл", { onStart(name.trim(), anchor.trim(), days) }, Modifier.fillMaxWidth(), enabled = name.isNotBlank())
    }
}

private val srbaiItems = listOf(
    "Делаю автоматически",
    "Делаю, не вспоминая об этом специально",
    "Делаю, не задумываясь",
    "Начинаю делать раньше, чем осознаю это",
)

/** Индекс автоматизма SRBAI (Gardner et al., 2012): 4 утверждения, шкала 1–7. */
@Composable
fun SrbaiSheet(habitName: String, onSave: (List<Int>) -> Unit, onDismiss: () -> Unit) {
    var answers by remember { mutableStateOf(listOf(4, 4, 4, 4)) }
    DzenBottomSheet(onDismiss) {
        Text("Насколько это уже автоматически?", style = serif(23), color = Palette.ink)
        HintText("«$habitName» — это то, что я… 1 — совсем не согласен, 7 — полностью.")
        srbaiItems.forEachIndexed { i, item ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(item, style = sans(15, 500), color = Palette.ink)
                BeadScale(answers[i]) { v -> answers = answers.toMutableList().also { it[i] = v } }
            }
        }
        val mean = answers.average()
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Palette.threadSoft).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("Среднее ${ruDecimal(mean)} из 7", style = sans(16, 600), color = Palette.ink)
            Text(
                if (mean > 4) {
                    "Выше середины шкалы — поведение становится привычным. Единого порога нет: решаешь ты."
                } else if (mean == 4.0) {
                    "Ровно середина шкалы. Единого порога нет: решаешь ты — закрепить или дать ещё время."
                } else {
                    "Ниже середины — пока требует усилий. Это нормально: продли цикл, разброс сроков у людей большой."
                },
                style = sans(13, lh = 1.4),
                color = Palette.ink,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PillButton("Отмена", onDismiss, Modifier.weight(1f), style = PillStyle.TEXT, height = 52.dp, textSize = 15, textColor = Palette.ink2)
            PillButton(
                "Сохранить",
                {
                    onSave(answers)
                    onDismiss()
                },
                Modifier.weight(1f),
                height = 52.dp,
            )
        }
    }
}

/** Шкала 1–7 бусинами на нити: выбранная — крупная заполненная бусина. */
@Composable
private fun BeadScale(value: Int, onChange: (Int) -> Unit) {
    val colors = beadColors()
    val line = Palette.line
    val ink2 = Palette.ink2
    Box(Modifier.fillMaxWidth().height(40.dp)) {
        Canvas(Modifier.fillMaxWidth().height(40.dp)) {
            val x0 = 20.dp.toPx()
            drawLine(line, Offset(x0, size.height / 2), Offset(size.width - x0, size.height / 2), 1.dp.toPx())
            val step = (size.width - 2 * x0) / 6
            for (i in 1..7) {
                val c = Offset(x0 + (i - 1) * step, size.height / 2)
                if (i == value) {
                    fullBead(c, 28.dp.toPx(), colors)
                } else {
                    hollowBead(c, 18.dp.toPx(), colors.ground, if (i < value) colors.thread else ink2, 1.2.dp.toPx())
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            for (i in 1..7) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(role = Role.RadioButton) { onChange(i) }
                        .semantics { contentDescription = "$i из 7" },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "$i",
                        style = sans(if (i == value) 13 else 10, 600),
                        color = if (i == value) Palette.onThread else Palette.ink2,
                    )
                }
            }
        }
    }
}

/** Якорь привычки: после чего и где. */
@Composable
fun AnchorDialog(initial: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Palette.surface,
        title = { Text("Якорь", style = serif(22), color = Palette.ink) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HintText("После чего ты это делаешь? Одно и то же место и момент дня помогают привычке закрепиться.")
                FieldBox(text, { text = it }, "После чего и где", placeholder = "После утреннего кофе")
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(text.trim())
                onDismiss()
            }) { Text("Сохранить", style = sans(15, 600), color = Palette.thread) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена", style = sans(15, 600), color = Palette.ink2) } },
    )
}
