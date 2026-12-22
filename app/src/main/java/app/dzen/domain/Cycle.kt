package app.dzen.domain

import app.dzen.data.DayLog
import app.dzen.data.EnvChange
import app.dzen.data.Habit
import app.dzen.data.HabitCheck
import app.dzen.data.Session
import app.dzen.data.SessionKind
import app.dzen.data.WeeklyReview
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/** Факты недели — не таблица, а несколько чисел, чтобы обзор опирался на данные, а не на ощущения. */
data class WeekFacts(
    val daysElapsed: Int,
    val phoneFreeMornings: Int,
    val prioritiesSet: Int,
    val eveningResets: Int,
    val screensOff: Int,
    val cycleDays: Int,
    val breaksTaken: Int,
    val twoMinute: Int,
    val minutes: Map<SessionKind, Int>,
    val envChanges: Int,
)

/** Состояние текущего цикла «одна привычка — 30 дней» (привычка 3). */
data class CycleStatus(
    val habit: Habit,
    /** День цикла, начиная с 1. */
    val dayNumber: Int,
    val doneDays: Int,
    val doneToday: Boolean,
    val missedYesterday: Boolean,
    /** Сколько раз возвращался после пропуска — важнее непрерывной серии. */
    val returns: Int,
    /** Дни цикла по порядку: true — отмечен, false — пропущен, null — ещё не наступил / сегодня без отметки. */
    val days: List<Boolean?>,
    /** Достигнут последний день цикла — можно решать, что дальше. */
    val reachedEnd: Boolean,
) {
    /**
     * Пора решать: закрепить или продлить. В последний день цикла сначала даём отметить сам день,
     * поэтому решение появляется после отметки или на следующий день.
     */
    val decisionDue: Boolean get() = dayNumber > habit.cycleDays || (reachedEnd && doneToday)

    /** Сколько дней цикла осталось после сегодняшнего. */
    val daysAhead: Int get() = (habit.cycleDays - dayNumber).coerceAtLeast(0)
}

/** Часть дня: от неё зависит, какие станции дня уже пройдены и что раскрыто. */
enum class DayPhase { MORNING, DAY, EVENING }

/** Один день в «ткани недели»: что из записей было сделано. [future] — день ещё не наступил. */
data class WeaveDay(
    val date: LocalDate,
    val future: Boolean,
    val phoneFree: Boolean,
    val priorities: Boolean,
    val cycle: Boolean,
    /** Перерывов по плану: 0, 1 или 2 (привычка 5). */
    val breaks: Int,
    val twoMinute: Int,
    val reset: Boolean,
    val screensOff: Boolean,
)

object Cycle {
    /** Конец «первого часа» (привычка 1) — после него утро считается прошедшим. */
    val MORNING_END: LocalTime = LocalTime.of(9, 0)

    fun dayPhase(now: LocalTime, evening: LocalTime): DayPhase = when {
        now.isBefore(MORNING_END) -> DayPhase.MORNING
        now.isBefore(evening) -> DayPhase.DAY
        else -> DayPhase.EVENING
    }

    /** Семь дней недели с [weekStart] для «ткани недели»: дни после [today] помечены как будущие. */
    fun weekWeave(
        weekStart: LocalDate,
        today: LocalDate,
        days: List<DayLog>,
        checks: List<HabitCheck>,
        habitId: Long?,
    ): List<WeaveDay> {
        val byDate = days.associateBy { it.date }
        val checked = checks.filter { it.habitId == habitId }.map { it.date }.toSet()
        return (0L until 7L).map { i ->
            val date = weekStart.plusDays(i)
            val key = date.toString()
            val log = byDate[key] ?: DayLog(key)
            WeaveDay(
                date = date,
                future = date.isAfter(today),
                phoneFree = log.phoneFreeMorning,
                priorities = listOf(log.p1, log.p2, log.p3).all(String::isNotBlank),
                cycle = habitId != null && key in checked,
                breaks = (if (log.break1Done) 1 else 0) + (if (log.break2Done) 1 else 0),
                twoMinute = log.twoMinuteCount,
                reset = log.resetPhysical && log.resetDump,
                screensOff = log.screensOff,
            )
        }
    }

    /**
     * Последние [count] дней цикла, сегодня — последний: полоса над карточкой цикла.
     * true — отмечен, false — пропуск, null — до начала цикла или сегодня без отметки.
     */
    fun lastDays(status: CycleStatus, today: LocalDate, count: Int = 7): List<Pair<LocalDate, Boolean?>> =
        (count - 1 downTo 0).map { back ->
            today.minusDays(back.toLong()) to status.days.getOrNull(status.dayNumber - 1 - back)
        }

    fun activeHabit(habits: List<Habit>): Habit? = habits.lastOrNull { it.closedDate == null }

    fun status(habit: Habit, checks: List<HabitCheck>, today: LocalDate): CycleStatus {
        val start = LocalDate.parse(habit.startDate)
        val done = checks.filter { it.habitId == habit.id }.map { LocalDate.parse(it.date) }.toSet()
        val dayNumber = (ChronoUnit.DAYS.between(start, today) + 1).toInt().coerceAtLeast(1)
        val days = (0 until habit.cycleDays).map { i ->
            val d = start.plusDays(i.toLong())
            when {
                d.isAfter(today) -> null
                d in done -> true
                d == today -> null
                else -> false
            }
        }
        var returns = 0
        var hadDone = false
        var prevDone = true
        var d = start
        while (!d.isAfter(today)) {
            val isDone = d in done
            if (d == today && !isDone) break
            if (isDone && hadDone && !prevDone) returns++
            if (isDone) hadDone = true
            prevDone = isDone
            d = d.plusDays(1)
        }
        val yesterday = today.minusDays(1)
        return CycleStatus(
            habit = habit,
            dayNumber = dayNumber,
            doneDays = done.count { !it.isBefore(start) && !it.isAfter(today) },
            doneToday = today in done,
            missedYesterday = !yesterday.isBefore(start) && yesterday !in done,
            returns = returns,
            days = days,
            reachedEnd = dayNumber >= habit.cycleDays,
        )
    }

    /** Понедельник недели, к которой относится дата. Ключ еженедельного обзора. */
    fun weekStart(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    fun reviewsInYear(reviews: List<WeeklyReview>, year: Int): Int =
        reviews.count { LocalDate.parse(it.weekStart).year == year }

    /** Минуты по режимам таймера за последние 7 дней, включая сегодня. */
    fun minutesLast7(sessions: List<Session>, today: LocalDate): Map<SessionKind, Int> {
        val from = today.minusDays(6).toString()
        val to = today.toString()
        return sessions.filter { it.date in from..to }
            .groupBy { it.kind }
            .mapValues { (_, v) -> v.sumOf { it.actualMinutes } }
    }

    /** Факты недели, начинающейся с [weekStart], по сегодняшний день включительно. */
    fun weekFacts(
        weekStart: LocalDate,
        today: LocalDate,
        days: List<DayLog>,
        checks: List<HabitCheck>,
        habitId: Long?,
        sessions: List<Session>,
        env: List<EnvChange>,
    ): WeekFacts {
        val end = minOf(weekStart.plusDays(6), today)
        val from = weekStart.toString()
        val to = end.toString()
        val week = days.filter { it.date in from..to }
        return WeekFacts(
            daysElapsed = (ChronoUnit.DAYS.between(weekStart, end) + 1).toInt().coerceIn(0, 7),
            phoneFreeMornings = week.count { it.phoneFreeMorning },
            prioritiesSet = week.count { listOf(it.p1, it.p2, it.p3).all(String::isNotBlank) },
            eveningResets = week.count { it.resetPhysical && it.resetDump },
            screensOff = week.count { it.screensOff },
            cycleDays = if (habitId == null) 0 else checks.count { it.habitId == habitId && it.date in from..to },
            breaksTaken = week.sumOf { (if (it.break1Done) 1 else 0) + (if (it.break2Done) 1 else 0) },
            twoMinute = week.sumOf { it.twoMinuteCount },
            minutes = sessions.filter { it.date in from..to }.groupBy { it.kind }.mapValues { (_, v) -> v.sumOf { it.actualMinutes } },
            envChanges = env.count { it.date in from..to },
        )
    }

    /** Сколько минут записать по таймеру: не больше плана, округление до минуты. */
    fun sessionMinutes(startedAt: Long, plannedMinutes: Int, now: Long): Int {
        val elapsed = ((now - startedAt + 30_000L) / 60_000L).toInt().coerceAtLeast(0)
        return minOf(elapsed, plannedMinutes)
    }
}
