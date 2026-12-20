@file:OptIn(ExperimentalLayoutApi::class)

package app.dzen.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import app.dzen.data.DailyReview
import app.dzen.data.HourEntry
import app.dzen.data.TimeCategory
import app.dzen.domain.Discipline
import app.dzen.domain.Ring
import app.dzen.ui.ColorDot
import app.dzen.ui.DzenScaffold
import app.dzen.ui.DzenViewModel
import app.dzen.ui.HintText
import app.dzen.ui.RingCard
import app.dzen.ui.SectionTitle
import app.dzen.ui.StatRow
import app.dzen.ui.formatMinutes
import app.dzen.ui.gapLabel
import app.dzen.ui.info
import app.dzen.ui.ruDayLong
import app.dzen.ui.ruShort
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt

private const val ERASER = "ERASER"

@Composable
fun EarthScreen(vm: DzenViewModel, nav: NavController) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    DzenScaffold(title = "Земля", subtitle = "Увидеть, где ты стоишь") { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            TabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.background) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Разборы") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Аудит часов") })
            }
            when (tab) {
                0 -> ReviewsTab(vm, nav)
                else -> HourAuditTab(vm)
            }
        }
    }
}

// ---------------- Разборы ----------------

@Composable
private fun ReviewsTab(vm: DzenViewModel, nav: NavController) {
    val today by vm.today.collectAsStateWithLifecycle()
    val reviews by vm.reviews.collectAsStateWithLifecycle()
    val done = remember(reviews) { reviews.filter { it.reviewedAt != null } }
    val last30 = remember(done, today) {
        val from = today.minusDays(29).toString()
        done.count { it.date >= from }
    }
    fun avgGap(fromBack: Long, toBack: Long): Double? {
        val from = today.minusDays(toBack).toString()
        val to = today.minusDays(fromBack).toString()
        val window = done.filter { it.date in from..to }
        return if (window.isEmpty()) null else window.map { Discipline.gapMinutes(it) }.average()
    }
    val recent = avgGap(0, 6)
    val previous = avgGap(7, 13)

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { RingCard(Ring.EARTH) }
        item {
            Button(onClick = { nav.navigate("review/$today") }, modifier = Modifier.fillMaxWidth()) {
                Text("Разбор за сегодня")
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatRow(
                        "$last30/30" to "разборов\nза 30 дней",
                        (recent?.let { "${it.roundToInt()}" } ?: "—") to "средний разрыв,\nмин (7 дн.)",
                        (previous?.let { "${it.roundToInt()}" } ?: "—") to "неделей\nраньше",
                    )
                    GapChart(done, today)
                    HintText("Видео предлагает 30 дней подряд записывать план, факт и разрыв. Записанный разрыв сам по себе не закрывается — его закрывают конкретные планы «если–то» (вкладка «Огонь»).")
                }
            }
        }
        if (done.isEmpty()) {
            item { HintText("Пока нет ни одного разбора. Начни сегодня вечером — это две минуты.") }
        }
        items(done, key = { it.date }) { r -> ReviewRow(r) { nav.navigate("review/${r.date}") } }
    }
}

@Composable
private fun GapChart(done: List<DailyReview>, today: LocalDate) {
    val days = (29L downTo 0L).map { today.minusDays(it) }
    val byDate = done.associateBy { it.date }
    val gaps = days.map { d -> byDate[d.toString()]?.let { Discipline.gapMinutes(it) } }
    val maxAbs = (gaps.filterNotNull().maxOfOrNull { abs(it) } ?: 0).coerceAtLeast(10)
    val gapColor = Ring.FIRE.info.color
    val surplusColor = Ring.WATER.info.color
    val axis = MaterialTheme.colorScheme.outlineVariant
    Column {
        Canvas(Modifier.fillMaxWidth().height(110.dp)) {
            val slot = size.width / days.size
            val mid = size.height / 2
            drawLine(axis, Offset(0f, mid), Offset(size.width, mid), strokeWidth = 1.dp.toPx())
            gaps.forEachIndexed { i, g ->
                val cx = slot * i + slot / 2
                if (g == null) {
                    drawCircle(axis, radius = 1.5.dp.toPx(), center = Offset(cx, mid))
                    return@forEachIndexed
                }
                val h = (abs(g).toFloat() / maxAbs) * (mid - 4.dp.toPx())
                val left = slot * i + slot * 0.2f
                val w = slot * 0.6f
                when {
                    g > 0 -> drawRect(gapColor, Offset(left, mid - h), Size(w, h))
                    g < 0 -> drawRect(surplusColor, Offset(left, mid), Size(w, h))
                    else -> drawCircle(surplusColor, radius = 2.5.dp.toPx(), center = Offset(cx, mid))
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ColorDot(gapColor); Spacer(Modifier.width(4.dp)); HintText("не сделано из плана")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                ColorDot(surplusColor); Spacer(Modifier.width(4.dp)); HintText("сверх плана")
            }
        }
    }
}

@Composable
private fun ReviewRow(r: DailyReview, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(ruDayLong(LocalDate.parse(r.date)), style = MaterialTheme.typography.titleSmall)
            Text(
                "План ${formatMinutes(r.plannedMinutes)} · Факт ${formatMinutes(r.actualMinutes)} · ${gapLabel(Discipline.gapMinutes(r))}",
                style = MaterialTheme.typography.bodyMedium,
            )
            if (r.intention.isNotBlank()) HintText("Намерение: ${r.intention}")
            if (r.gap.isNotBlank()) {
                Text("«${r.gap}»", style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic)
            }
        }
    }
}

// ---------------- Аудит часов ----------------

@Composable
private fun HourAuditTab(vm: DzenViewModel) {
    val today by vm.today.collectAsStateWithLifecycle()
    val hours by vm.hours.collectAsStateWithLifecycle()
    var dateStr by rememberSaveable { mutableStateOf(today.toString()) }
    var brush by rememberSaveable { mutableStateOf(TimeCategory.PRACTICE.name) }
    val day = LocalDate.parse(dateStr)
    val dayEntries = remember(hours, dateStr) {
        hours.filter { it.date == dateStr }.associate { it.hour to it.category }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            HintText(
                "По желанию. Отмечай час за часом, как он прошёл на самом деле, а не как планировал. " +
                    "Дневник за один день точнее, чем оценка «обычной недели» задним числом. Достаточно 1–2 недель аудита, " +
                    "потом — раз в месяц для проверки.",
            )
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { dateStr = day.minusDays(1).toString() }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Предыдущий день")
                }
                Text(
                    if (day == today) "Сегодня" else ruDayLong(day),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { dateStr = day.plusDays(1).toString() }, enabled = day.isBefore(today)) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Следующий день")
                }
            }
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                TimeCategory.entries.forEach { c ->
                    FilterChip(
                        selected = brush == c.name,
                        onClick = { brush = c.name },
                        label = { Text(c.title) },
                        leadingIcon = { ColorDot(Color(c.argb)) },
                    )
                }
                FilterChip(selected = brush == ERASER, onClick = { brush = ERASER }, label = { Text("Ластик") })
            }
        }
        item {
            val selected = TimeCategory.entries.firstOrNull { it.name == brush }
            HintText(selected?.hint ?: "Нажимай на часы, чтобы стереть отметку.")
        }
        item {
            HourGrid(dayEntries) { h ->
                val cat = TimeCategory.entries.firstOrNull { it.name == brush }
                val newValue = if (cat == null || dayEntries[h] == cat) null else cat
                vm.setHour(day, h, newValue)
            }
        }
        item { DaySummary(dayEntries) }
        item { WeekSummary(hours, day) }
    }
}

@Composable
private fun HourGrid(entries: Map<Int, TimeCategory>, onTap: (Int) -> Unit) {
    val empty = MaterialTheme.colorScheme.surfaceVariant
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (row in 0 until 6) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (col in 0 until 4) {
                    val h = row * 4 + col
                    val cat = entries[h]
                    Box(
                        Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(cat?.let { Color(it.argb) } ?: empty)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                            .clickable { onTap(h) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "%02d:00".format(h),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (cat != null) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (cat != null) {
                                Text(cat.short, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DaySummary(entries: Map<Int, TimeCategory>) {
    val counts = entries.values.groupingBy { it }.eachCount()
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("День в цифрах", style = MaterialTheme.typography.titleSmall)
            Row(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(4.dp))) {
                TimeCategory.entries.forEach { c ->
                    val n = counts[c] ?: 0
                    if (n > 0) Box(Modifier.weight(n.toFloat()).fillMaxSize().background(Color(c.argb)))
                }
                val unmarked = 24 - entries.size
                if (unmarked > 0) {
                    Box(Modifier.weight(unmarked.toFloat()).fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant))
                }
            }
            TimeCategory.entries.filter { (counts[it] ?: 0) > 0 }.forEach { c ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ColorDot(Color(c.argb))
                    Spacer(Modifier.width(8.dp))
                    Text(c.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text("${counts[c]} ч", style = MaterialTheme.typography.bodyMedium)
                }
            }
            HintText("Не размечено: ${24 - entries.size} ч")
        }
    }
}

@Composable
private fun WeekSummary(all: List<HourEntry>, end: LocalDate) {
    val from = end.minusDays(6)
    val counts = remember(all, end) { Discipline.hoursByCategory(all, from, end) }
    val marked = counts.values.sum()
    val max = (counts.values.maxOrNull() ?: 1).coerceAtLeast(1)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Неделя: ${ruShort(from)} — ${ruShort(end)}", style = MaterialTheme.typography.titleSmall)
            if (marked == 0) {
                HintText("За эту неделю нет отметок.")
            } else {
                TimeCategory.entries.forEach { c ->
                    val n = counts[c] ?: 0
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(c.title, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(120.dp))
                        Box(Modifier.weight(1f).height(10.dp)) {
                            if (n > 0) {
                                Box(
                                    Modifier
                                        .fillMaxWidth(n.toFloat() / max)
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color(c.argb)),
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("$n ч", style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(36.dp), textAlign = TextAlign.End)
                    }
                }
                val practice = counts[TimeCategory.PRACTICE] ?: 0
                val avoid = counts[TimeCategory.AVOIDANCE] ?: 0
                val talk = counts[TimeCategory.TALK] ?: 0
                Text(
                    "Практика $practice ч · избегание $avoid ч · разговоры о пути $talk ч. Размечено $marked из 168 ч.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}
