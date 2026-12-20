package app.dzen.domain

import app.dzen.data.DailyReview
import app.dzen.data.FireEntry
import app.dzen.data.HourEntry
import app.dzen.data.Practice
import app.dzen.data.PracticeLog
import app.dzen.data.TimeCategory
import app.dzen.data.WindEntry
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.ceil
import kotlin.math.roundToInt

enum class Ring { EARTH, WATER, FIRE, WIND, VOID }

/** День полосы постоянства: сколько минут и выполнен ли пол. */
data class FloorDay(val date: LocalDate, val minutes: Int, val met: Boolean)

sealed interface FloorSuggestion {
    /** Пол стабильно выполняется с запасом — течение подняло тебя выше. */
    data class Raise(val to: Int) : FloorSuggestion

    /** Пол не держится в реальной жизни — он выше реального «сосуда». */
    data class Lower(val to: Int) : FloorSuggestion
}

data class PracticeStats(
    val practice: Practice,
    val todayMinutes: Int,
    val metToday: Boolean,
    val missedYesterday: Boolean,
    val missedTwoInRow: Boolean,
    val currentRun: Int,
    val bestRun: Int,
    val totalDaysMet: Int,
    val totalMinutes: Int,
    /** Сколько раз практика возобновлялась после пропуска. Возвращение важнее непрерывной серии. */
    val returns: Int,
    val last14Met: Int,
    /** Сколько завершённых дней из последних 14 вообще учитывается (практика могла начаться недавно). */
    val last14Count: Int,
    val avgMinutesLast14: Double,
    /** Главная метрика постоянства: дни с выполненным полом за последние 4 недели (без сегодня). */
    val last28Met: Int,
    val last28Count: Int,
    /** Последние 30 дней, включая сегодня; null — день до начала практики. */
    val strip: List<FloorDay?>,
    val suggestion: FloorSuggestion?,
)

data class Diagnosis(val ring: Ring, val reason: String, val action: String)

data class LongTerm(
    val daysPractised: Int,
    val totalMinutes: Int,
    val returns: Int,
    val reviewsDone: Int,
    val fireDone: Int,
    val fireTotal: Int,
    val windMonths: Int,
    /** Средний разрыв (план − факт, мин) в первых и последних 14 разборах; null — данных мало. */
    val firstGapAvg: Double?,
    val recentGapAvg: Double?,
    /** Средние минуты практики в день: первые и последние 30 дней; null — данных мало. */
    val firstMinutesAvg: Double?,
    val recentMinutesAvg: Double?,
)

object Discipline {

    fun minutesByDate(logs: List<PracticeLog>, practiceId: Long): Map<LocalDate, Int> =
        logs.filter { it.practiceId == practiceId }
            .groupBy({ LocalDate.parse(it.date) }, { it.minutes })
            .mapValues { (_, v) -> v.sum() }

    fun practiceStats(practice: Practice, logs: List<PracticeLog>, today: LocalDate): PracticeStats {
        val byDate = minutesByDate(logs, practice.id)
        val created = LocalDate.parse(practice.createdDate)
        val earliestLog = byDate.keys.minOrNull()
        // Отметки задним числом раньше даты создания тоже считаются.
        val start = if (earliestLog != null && earliestLog.isBefore(created)) earliestLog else created
        val floor = practice.floorMinutes.coerceAtLeast(1)

        fun minutes(d: LocalDate) = byDate[d] ?: 0
        fun met(d: LocalDate) = minutes(d) >= floor
        fun inRange(d: LocalDate) = !d.isBefore(start)

        val metToday = met(today)
        val yesterday = today.minusDays(1)
        val missedYesterday = inRange(yesterday) && !met(yesterday)
        val dayBefore = today.minusDays(2)
        val missedTwoInRow = missedYesterday && inRange(dayBefore) && !met(dayBefore)

        // Текущая серия: сегодня (если пол уже выполнен) или вчера и назад.
        var currentRun = 0
        var d = if (metToday) today else yesterday
        while (inRange(d) && met(d)) {
            currentRun++
            d = d.minusDays(1)
        }

        // Полный проход по истории. Сегодняшний невыполненный день ещё не закончен — не считаем его пропуском.
        var bestRun = 0
        var run = 0
        var returns = 0
        var totalDaysMet = 0
        var hadMet = false
        var prevMet = true
        var cur = start
        while (!cur.isAfter(today)) {
            val m = met(cur)
            if (cur == today && !m) break
            if (m) {
                if (hadMet && !prevMet) returns++
                run++
                totalDaysMet++
                hadMet = true
            } else {
                run = 0
            }
            bestRun = maxOf(bestRun, run)
            prevMet = m
            cur = cur.plusDays(1)
        }

        val last14 = (1L..14L).map { today.minusDays(it) }.filter { inRange(it) }
        val last14Met = last14.count { met(it) }
        val avg14 = if (last14.isEmpty()) 0.0 else last14.sumOf { minutes(it) }.toDouble() / last14.size
        val last28 = (1L..28L).map { today.minusDays(it) }.filter { inRange(it) }

        val strip = (29L downTo 0L).map { back ->
            val day = today.minusDays(back)
            if (!inRange(day)) null else FloorDay(day, minutes(day), met(day))
        }

        return PracticeStats(
            practice = practice,
            todayMinutes = minutes(today),
            metToday = metToday,
            missedYesterday = missedYesterday,
            missedTwoInRow = missedTwoInRow,
            currentRun = currentRun,
            bestRun = bestRun,
            totalDaysMet = totalDaysMet,
            totalMinutes = byDate.values.sum(),
            returns = returns,
            last14Met = last14Met,
            last14Count = last14.size,
            avgMinutesLast14 = avg14,
            last28Met = last28.count { met(it) },
            last28Count = last28.size,
            strip = strip,
            suggestion = suggestFloor(floor, last14Met, last14.size, avg14),
        )
    }

    /**
     * Поднять пол — только если 14 из 14 дней выполнены и в среднем делаешь ≥ 1,5× пола
     * (практика «сама тянет вперёд»). Снизить — если за ≥ 7 дней пол держался меньше чем в половине дней.
     */
    fun suggestFloor(floor: Int, met: Int, count: Int, avg: Double): FloorSuggestion? {
        if (count >= 14 && met == count && avg >= floor * 1.5) {
            val to = roundUpTo5(maxOf(floor + 5, ceil(floor * 1.25).toInt()))
            return FloorSuggestion.Raise(to)
        }
        if (count >= 7 && met.toDouble() / count < 0.5) {
            val to = if (floor >= 10) maxOf(5, roundDownTo5(floor / 2)) else maxOf(1, floor / 2)
            return if (to < floor) FloorSuggestion.Lower(to) else null
        }
        return null
    }

    private fun roundUpTo5(v: Int) = ((v + 4) / 5) * 5
    private fun roundDownTo5(v: Int) = (v / 5) * 5

    /** Дни, когда вёлся хоть какой-то учёт: разбор, журнал часов или отметка практики. */
    fun trackedDates(
        reviews: List<DailyReview>,
        hours: List<HourEntry>,
        logs: List<PracticeLog>,
    ): Set<LocalDate> = buildSet {
        reviews.filter { it.reviewedAt != null }.forEach { add(LocalDate.parse(it.date)) }
        hours.forEach { add(LocalDate.parse(it.date)) }
        logs.forEach { add(LocalDate.parse(it.date)) }
    }

    /**
     * «Враг, который приходит, когда побеждаешь»: был устойчивый период учёта
     * (≥ 18 из 28 дней, 15–42 дня назад), а за последнюю неделю — не больше 3 дней.
     */
    fun windRelapse(today: LocalDate, tracked: Set<LocalDate>): Boolean {
        val before = (15L..42L).count { today.minusDays(it) in tracked }
        val recent = (1L..7L).count { today.minusDays(it) in tracked }
        return before >= 18 && recent <= 3
    }

    /** Эвристика «в каком кольце ты сейчас». Это подсказка по данным, а не диагноз. */
    fun diagnose(
        today: LocalDate,
        stats: List<PracticeStats>,
        tracked: Set<LocalDate>,
        fire: List<FireEntry>,
        wind: List<WindEntry>,
    ): Diagnosis {
        if (windRelapse(today, tracked)) {
            return Diagnosis(
                Ring.WIND,
                "Ритм был, а за последнюю неделю учёт почти затих. Это и есть ветер: расслабление приходит именно после успехов.",
                "Сегодня — только пол и вечерний разбор. Ничего не наверстывай: срыв — ещё не рецидив, просто вернись.",
            )
        }
        if (stats.isEmpty()) {
            return Diagnosis(
                Ring.EARTH,
                "Пока нет ни одной практики с минимумом — мерить нечего.",
                "Добавь одну практику с «полом» на вкладке «Вода» и начни вечерний разбор.",
            )
        }
        val tracked7 = (1L..7L).count { today.minusDays(it) in tracked }
        if (tracked7 < 4) {
            return Diagnosis(
                Ring.EARTH,
                "Учёт вёлся $tracked7 из последних 7 дней. Без цифр остаётся только история о себе.",
                "Сегодня вечером запиши план, факт и разрыв. И отметь, как на самом деле прошли часы дня.",
            )
        }
        val considered = stats.filter { it.last14Count >= 3 }
        val metSum = considered.sumOf { it.last14Met }
        val countSum = considered.sumOf { it.last14Count }
        val rate = if (countSum == 0) 1.0 else metSum.toDouble() / countSum
        if (rate < 0.8) {
            return Diagnosis(
                Ring.WATER,
                "Пол выполнен в ${(rate * 100).roundToInt()}% дней за две недели. Значит, он выше твоего реального «сосуда».",
                "Снизь минимум до уровня, который выдержит худший день, — и держи его без исключений.",
            )
        }
        val overdue = fire.count { !it.done && LocalDate.parse(it.taskDate).isBefore(today) }
        if (overdue >= 2) {
            return Diagnosis(
                Ring.FIRE,
                "$overdue задачи из журнала огня просрочены: огонь записан, но не направлен.",
                "Выбери одну и сделай её сегодня — или переформулируй под реальный день.",
            )
        }
        val daysMet = stats.maxOf { it.totalDaysMet }
        val month = YearMonth.from(today).toString()
        return when {
            daysMet < 14 -> Diagnosis(
                Ring.WATER,
                "Практика держится, но ей всего $daysMet дн. Сначала — постоянство.",
                "Не повышай планку. Просто не опускайся ниже пола.",
            )
            daysMet < 60 -> Diagnosis(
                Ring.FIRE,
                "Ритм есть: $daysMet дн. с выполненным полом — это подтверждение твоей приверженности. Теперь — точность.",
                "Когда приходят раздражение или зависть — назови их, запиши конкретную причину и сделай из неё план «если–то» на завтра.",
            )
            daysMet < 180 -> Diagnosis(
                Ring.WIND,
                "$daysMet дн. практики — середина пути, самое опасное место: построенное начинает казаться прибытием.",
                if (wind.none { it.month == month }) {
                    "Проведи ритуал ветра этого месяца: найди того, кто на 1–2 шага впереди, и попроси обратную связь о работе."
                } else {
                    "Ритуал месяца сделан. Не бросай учёт — особенно когда кажется, что он уже не нужен."
                },
            )
            else -> Diagnosis(
                Ring.VOID,
                "$daysMet дн. практики. Она становится частью того, кто ты есть.",
                "Проверь автоматизм на вкладке «Путь»: конкретное действие в стабильном контексте становится привычнее. Путь при этом не заканчивается — продолжай возвращаться.",
            )
        }
    }

    fun hoursByCategory(
        entries: List<HourEntry>,
        from: LocalDate,
        to: LocalDate,
    ): Map<TimeCategory, Int> {
        val f = from.toString()
        val t = to.toString()
        return entries.filter { it.date >= f && it.date <= t }
            .groupingBy { it.category }
            .eachCount()
    }

    /** План − факт в минутах. Отрицательное значение — сделал больше плана. */
    fun gapMinutes(r: DailyReview): Int = r.plannedMinutes - r.actualMinutes

    fun longTerm(
        allStats: List<PracticeStats>,
        logs: List<PracticeLog>,
        reviews: List<DailyReview>,
        fire: List<FireEntry>,
        wind: List<WindEntry>,
        today: LocalDate,
    ): LongTerm {
        val minutesPerDay = logs.groupBy { LocalDate.parse(it.date) }.mapValues { (_, v) -> v.sumOf { it.minutes } }
        val done = reviews.filter { it.reviewedAt != null }.sortedBy { it.date }

        val (firstGap, recentGap) = if (done.size >= 28) {
            done.take(14).map { gapMinutes(it) }.average() to done.takeLast(14).map { gapMinutes(it) }.average()
        } else {
            null to null
        }

        val firstDay = minutesPerDay.keys.minOrNull()
        val (firstMin, recentMin) = if (firstDay != null && !firstDay.plusDays(59).isAfter(today)) {
            val first = (0L until 30L).sumOf { minutesPerDay[firstDay.plusDays(it)] ?: 0 } / 30.0
            val recent = (0L until 30L).sumOf { minutesPerDay[today.minusDays(it)] ?: 0 } / 30.0
            first to recent
        } else {
            null to null
        }

        return LongTerm(
            daysPractised = minutesPerDay.count { it.value > 0 },
            totalMinutes = minutesPerDay.values.sum(),
            returns = allStats.sumOf { it.returns },
            reviewsDone = done.size,
            fireDone = fire.count { it.done },
            fireTotal = fire.size,
            windMonths = wind.map { it.month }.distinct().size,
            firstGapAvg = firstGap,
            recentGapAvg = recentGap,
            firstMinutesAvg = firstMin,
            recentMinutesAvg = recentMin,
        )
    }
}
