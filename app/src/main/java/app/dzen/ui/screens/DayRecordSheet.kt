package app.dzen.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import app.dzen.data.EnvChange
import app.dzen.data.Session
import app.dzen.domain.DayCycle
import app.dzen.domain.DayRecord
import app.dzen.ui.DzenBottomSheet
import app.dzen.ui.GroupLabel
import app.dzen.ui.HintText
import app.dzen.ui.formatMinutes
import app.dzen.ui.ruDayLong
import app.dzen.ui.theme.Palette
import app.dzen.ui.theme.display
import app.dzen.ui.theme.sans
import java.time.LocalDate

/** Записи одного дня из «ткани недели». Только просмотр: ни полей, ни отметок здесь нет. */
@Composable
fun DayRecordSheet(record: DayRecord, today: LocalDate, onDismiss: () -> Unit) {
    val log = record.log
    val isToday = record.date == today
    DzenBottomSheet(onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(if (isToday) "Записи за сегодня" else "Записи дня", style = sans(13), color = Palette.muted)
            val year = if (record.date.year < today.year) " ${record.date.year}" else ""
            Text(ruDayLong(record.date) + year, style = display(24), color = Palette.text)
        }
        if (record.isEmpty) {
            HintText(if (isToday) "Пока ничего не отмечено." else "Отметок за этот день нет.", size = 15)
            if (record.cycles.isNotEmpty()) CycleGroup(record.cycles)
            return@DzenBottomSheet
        }

        Group("Утро") { MarkLine("Первые 30 минут без телефона", log.phoneFreeMorning, Palette.blue) }
        Group("Три дела") {
            val deeds = listOf(log.p1 to log.p1Done, log.p2 to log.p2Done, log.p3 to log.p3Done).filter { it.first.isNotBlank() }
            if (deeds.isEmpty()) HintText("Не записаны")
            deeds.forEach { (text, done) -> MarkLine(text, done, Palette.blue, on = "сделано", off = "не отмечено") }
        }
        CycleGroup(record.cycles)
        Group("Перерывы") {
            val breaks = listOf(log.break1 to log.break1Done, log.break2 to log.break2Done).filter { it.first.isNotEmpty() || it.second }
            if (breaks.isEmpty()) HintText("Не поставлены")
            breaks.forEach { (time, done) -> MarkLine(time.ifEmpty { "Без времени" }, done, Palette.green, on = "был", off = "не отмечен") }
        }
        Group("Двухминутки") {
            if (log.twoMinuteCount == 0) HintText("Не отмечены") else BodyText("${log.twoMinuteCount} сделано сразу")
        }
        Group("Таймер") {
            if (record.sessions.isEmpty()) HintText("Сессий не было")
            record.sessions.forEach { SessionLine(it) }
        }
        // Среду меняют изредка, поэтому без записей группы нет: иначе «не менялась» стояло бы почти в каждом дне.
        if (record.env.isNotEmpty()) Group("Среда") { record.env.forEach { EnvLine(it) } }
        Group("Вечерний сброс") {
            MarkLine("Порядок вокруг", log.resetPhysical, Palette.pink)
            MarkLine("Выгрузка из головы", log.resetDump, Palette.pink)
            if (log.dumpText.isNotBlank()) BodyText(log.dumpText)
        }
        Group("Экраны до сна") { MarkLine("Экраны выключены", log.screensOff, Palette.pink) }
        Group("Тихое одобрение") {
            if (log.quietApproval.isBlank()) HintText("Не записано") else BodyText(log.quietApproval)
        }
    }
}

@Composable
private fun CycleGroup(cycles: List<DayCycle>) {
    Group("Привычка цикла") {
        if (cycles.isEmpty()) HintText("Цикл в этот день не шёл")
        cycles.forEach { MarkLine(it.habit.name, it.done, Palette.violet) }
    }
}

@Composable
private fun Group(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        GroupLabel(title)
        content()
    }
}

@Composable
private fun BodyText(text: String) = Text(text, style = sans(15, lh = 1.4), color = Palette.text)

/** Строка записи: точка цвета раздела, как клетка в ткани, а не отметка — чтобы не казалось, что её можно нажать. */
@Composable
private fun MarkLine(text: String, done: Boolean, color: Color, on: String = "отмечено", off: String = "не отмечено") {
    val state = if (done) on else off
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) { stateDescription = state },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier.padding(top = 5.dp).size(12.dp)
                .then(if (done) Modifier.background(color, CircleShape) else Modifier.border(1.5.dp, Palette.ring, CircleShape)),
        )
        Text(text, style = sans(15, lh = 1.4), color = Palette.text, modifier = Modifier.weight(1f))
    }
}

/** Изменение среды в том же виде, что и на вкладке «Система». */
@Composable
private fun EnvLine(e: EnvChange) {
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        BodyText(e.change.ifBlank { e.obstacle })
        val was = if (e.obstacle.isNotBlank() && e.change.isNotBlank()) " · было: ${e.obstacle}" else ""
        Text(e.kind.title.lowercase() + was, style = sans(12, lh = 1.3), color = Palette.muted)
    }
}

@Composable
private fun SessionLine(s: Session) {
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            BodyText(s.task.ifBlank { s.kind.title })
            if (s.task.isNotBlank()) Text(s.kind.title.lowercase(), style = sans(12), color = Palette.muted)
        }
        Text(formatMinutes(s.actualMinutes), style = sans(15, 500), color = Palette.text)
    }
}
