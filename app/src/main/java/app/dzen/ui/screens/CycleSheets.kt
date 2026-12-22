package app.dzen.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import app.dzen.ui.DzenBottomSheet
import app.dzen.ui.DzenDialog
import app.dzen.ui.FieldBox
import app.dzen.ui.Habits
import app.dzen.ui.HintText
import app.dzen.ui.LengthDots
import app.dzen.ui.Lucide
import app.dzen.ui.Nebula
import app.dzen.ui.NebulaFill
import app.dzen.ui.PillButton
import app.dzen.ui.PillStyle
import app.dzen.ui.ruDecimal
import app.dzen.ui.theme.Palette
import app.dzen.ui.theme.Slopes
import app.dzen.ui.theme.display
import app.dzen.ui.theme.sans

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
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Новая нить", style = sans(14), color = Palette.violetText)
            Text("Привычка цикла", style = display(26), color = Palette.text)
        }
        FieldBox(name, { name = it }, "Что делаю", placeholder = "Стакан воды перед каждой едой")
        FieldBox(anchor, { anchor = it }, "Якорь: после чего и где", placeholder = "После утреннего кофе, за столом")
        HintText("Формулируй как действие («делать X»), а не запрет. Якорь — конкретные момент и место.", size = 13)
        Text("Длина нити", style = sans(16, 600), color = Palette.text)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(30, 60, 90).forEach { d -> LengthCard(d, d == days, Modifier.weight(1f)) { days = d } }
        }
        HintText(Habits.cycleLengthNote, size = 13)
        PillButton(
            "Начать цикл · $days дней",
            { onStart(name.trim(), anchor.trim(), days) },
            Modifier.fillMaxWidth(),
            icon = Lucide.Play,
            enabled = name.isNotBlank(),
        )
    }
}

/** Длина цикла: точка — день. Выбранная карточка светится той же туманностью, что и цикл на «Сегодня». */
@Composable
private fun LengthCard(days: Int, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier
            .clip(shape)
            .background(Palette.well)
            .then(if (selected) Modifier.border(2.dp, Color.White, shape) else Modifier)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected },
    ) {
        if (selected) NebulaFill(Nebula.Card, Modifier.matchParentSize())
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            LengthDots(days, if (selected) Color.White else Palette.faint)
            Text("$days", style = display(26, 500, 1.0), color = Palette.text)
            Text("дней", style = sans(13), color = if (selected) Color.White else Palette.muted)
        }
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
        Text("Насколько это уже автоматически?", style = display(24), color = Palette.text)
        HintText("«$habitName» — это то, что я… 1 — совсем не согласен, 7 — полностью.")
        srbaiItems.forEachIndexed { i, item ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(item, style = sans(15, 500), color = Palette.text)
                ScoreScale(answers[i]) { v -> answers = answers.toMutableList().also { it[i] = v } }
            }
        }
        val mean = answers.average()
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Slopes.violet).padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(ruDecimal(mean), style = display(36, 500), color = Color.White)
            Text(
                "Среднее из 7. " + when {
                    mean > 4 -> "Выше середины шкалы — поведение становится привычным. Единого порога нет: решаешь ты."
                    mean == 4.0 -> "Ровно середина шкалы. Единого порога нет: решаешь ты — закрепить или дать ещё время."
                    else -> "Ниже середины — пока требует усилий. Это нормально: продли цикл, разброс сроков у людей большой."
                },
                style = sans(13, lh = 1.4),
                color = Color(0xE6FFFFFF),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton("Отмена", onDismiss, Modifier.weight(1f), style = PillStyle.RAISE)
            PillButton(
                "Сохранить",
                {
                    onSave(answers)
                    onDismiss()
                },
                Modifier.weight(1f),
                icon = Lucide.Check,
            )
        }
    }
}

/** Шкала 1–7: выбранное деление белое, до него — фиолетовые. */
@Composable
private fun ScoreScale(value: Int, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        for (i in 1..7) {
            Box(
                Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (i == value) Color.White else if (i < value) Palette.plum else Palette.raise)
                    .clickable(role = Role.RadioButton) { onChange(i) }
                    .semantics {
                        contentDescription = "$i из 7"
                        selected = i == value
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "$i",
                    style = sans(16, if (i == value) 700 else 500),
                    color = if (i == value) Palette.bg else if (i < value) Color.White else Palette.muted,
                )
            }
        }
    }
}

/** Якорь привычки: после чего и где. */
@Composable
fun AnchorDialog(initial: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(initial) }
    DzenDialog(
        title = "Якорь",
        confirmLabel = "Сохранить",
        onConfirm = {
            onSave(text.trim())
            onDismiss()
        },
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            HintText("После чего ты это делаешь? Одно и то же место и момент дня помогают привычке закрепиться.")
            FieldBox(text, { text = it }, "После чего и где", placeholder = "После утреннего кофе")
        }
    }
}
