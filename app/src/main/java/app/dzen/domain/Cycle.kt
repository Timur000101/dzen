package app.dzen.domain

import app.dzen.data.DayLog
import app.dzen.data.EnvChange
import app.dzen.data.Habit
import app.dzen.data.HabitCheck
import app.dzen.data.Session
import app.dzen.data.SessionKind
import app.dzen.data.TimerState
import app.dzen.data.WeeklyReview
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.random.Random

/** Факты недели — не таблица, а несколько чисел, чтобы обзор опирался на данные, а не на ощущения. */
data class WeekFacts(
    /** Прошедшие дни недели, начиная с первой записи: столько бусин в каждой строке ткани. */
    val daysElapsed: Int,
    val phoneFreeMornings: Int,
    val prioritiesSet: Int,
    val eveningResets: Int,
    val screensOff: Int,
    val cycleDays: Int,
    /** Сколько прошедших дней недели шёл цикл — только их можно было отметить. */
    val cycleElapsed: Int,
    /** Привычки, чьи циклы шли на этой неделе, по порядку: чтобы было видно, о чём число отметок. */
    val habits: List<Habit>,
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

/**
 * Один день в «ткани недели»: что из записей было сделано. [future] — день ещё не наступил,
 * [before] — приложением ещё не пользовались, это не пропуск.
 */
data class WeaveDay(
    val date: LocalDate,
    val future: Boolean,
    val before: Boolean,
    val phoneFree: Boolean,
    val priorities: Boolean,
    /** Циклы, которые шли в этот день, см. [Cycle.cyclesOn]. */
    val cycles: List<DayCycle>,
    /** Перерывов по плану: 0, 1 или 2 (привычка 5). */
    val breaks: Int,
    val twoMinute: Int,
    val reset: Boolean,
    val screensOff: Boolean,
) {
    /** День идёт в счёт итогов недели. */
    val counted: Boolean get() = !future && !before

    /** true — отмечен, false — нет, null — в этот день цикл не шёл. */
    val cycle: Boolean? get() = if (cycles.isEmpty()) null else cycles.any { it.done }
}

/** Записи, из которых складывается история по дням. */
data class Records(
    val days: List<DayLog>,
    val habits: List<Habit>,
    val checks: List<HabitCheck>,
    val sessions: List<Session>,
    val env: List<EnvChange>,
)

/** Привычка цикла в конкретный день. */
data class DayCycle(val habit: Habit, val done: Boolean)

/** Всё, что записано за один день. */
data class DayRecord(
    val date: LocalDate,
    val log: DayLog,
    /** Обычно один цикл; два — если в этот день один закрыли, а другой начали. */
    val cycles: List<DayCycle>,
    /** По порядку начала. */
    val sessions: List<Session>,
    /** Изменения среды (привычка 2) по порядку записи. */
    val env: List<EnvChange>,
) {
    val isEmpty: Boolean get() = Cycle.isBlank(log) && cycles.none { it.done } && sessions.isEmpty() && env.isEmpty()
}

object Cycle {
    /** Конец «первого часа» (привычка 1) — после него утро считается прошедшим. */
    val MORNING_END: LocalTime = LocalTime.of(9, 0)

    /** Шаги вечернего сброса: порядок, выгрузка из головы, три дела на завтра, экраны. */
    const val RESET_STEPS = 4

    fun dayPhase(now: LocalTime, evening: LocalTime): DayPhase = when {
        now.isBefore(MORNING_END) -> DayPhase.MORNING
        now.isBefore(evening) -> DayPhase.DAY
        else -> DayPhase.EVENING
    }

    /** Записаны все три главных дела дня (привычка 1): ровно три, поэтому одно или два — ещё не список. */
    fun prioritiesSet(log: DayLog): Boolean = listOf(log.p1, log.p2, log.p3).all(String::isNotBlank)

    /**
     * Сколько из [RESET_STEPS] шагов сброса сделано вечером дня [log]. Дела на завтра записаны
     * в [tomorrow]: утром они уже стоят в «Первом часе», и телефон для них не нужен.
     */
    fun resetSteps(log: DayLog, tomorrow: DayLog): Int =
        listOf(log.resetPhysical, log.resetDump, prioritiesSet(tomorrow), log.screensOff).count { it }

    /**
     * Семь дней недели с [weekStart] для «ткани недели»: дни после [today] помечены как будущие,
     * дни до [first] (см. [firstRecord]) — как ещё не начатые.
     */
    fun weekWeave(
        weekStart: LocalDate,
        today: LocalDate,
        days: List<DayLog>,
        checks: List<HabitCheck>,
        habits: List<Habit>,
        first: LocalDate?,
    ): List<WeaveDay> {
        val byDate = days.associateBy { it.date }
        // Записей по дням нет совсем: текущая неделя выглядит как обычно, а прошлые — не пропуски.
        val from = first ?: weekStart(today)
        return (0L until 7L).map { i ->
            val date = weekStart.plusDays(i)
            val key = date.toString()
            val log = byDate[key] ?: DayLog(key)
            WeaveDay(
                date = date,
                future = date.isAfter(today),
                before = date.isBefore(from),
                phoneFree = log.phoneFreeMorning,
                priorities = prioritiesSet(log),
                cycles = cyclesOn(date, habits, checks),
                breaks = (if (log.break1Done) 1 else 0) + (if (log.break2Done) 1 else 0),
                twoMinute = log.twoMinuteCount,
                reset = log.resetPhysical && log.resetDump,
                screensOff = log.screensOff,
            )
        }
    }

    /**
     * Циклы, которые шли в этот день. Цикл идёт от начала до последнего дня нити или до закрытия, если оно
     * раньше: между концом нити и решением «закрепить или продлить» отмечать нечего, это не пропуск.
     */
    fun cyclesOn(date: LocalDate, habits: List<Habit>, checks: List<HabitCheck>): List<DayCycle> {
        val key = date.toString()
        val checked = checks.filter { it.date == key }.map { it.habitId }.toSet()
        return habits.mapNotNull { h ->
            val last = LocalDate.parse(h.startDate).plusDays(h.cycleDays - 1L).toString()
            val end = h.closedDate?.let { minOf(it, last) } ?: last
            val done = h.id in checked
            if (done || key in h.startDate..end) DayCycle(h, done) else null
        }
    }

    /** Записи одного дня. */
    fun dayRecord(date: LocalDate, records: Records): DayRecord {
        val key = date.toString()
        return DayRecord(
            date = date,
            log = records.days.firstOrNull { it.date == key } ?: DayLog(key),
            cycles = cyclesOn(date, records.habits, records.checks),
            sessions = records.sessions.filter { it.date == key }.sortedBy { it.startedAt },
            env = records.env.filter { it.date == key }.sortedBy { it.id },
        )
    }

    /** В дне ничего не записано. Строка в базе при этом может быть: отметку поставили и сняли. */
    fun isBlank(log: DayLog): Boolean = log.copy(
        p1 = log.p1.trim(),
        p2 = log.p2.trim(),
        p3 = log.p3.trim(),
        dumpText = log.dumpText.trim(),
        quietApproval = log.quietApproval.trim(),
    ) == DayLog(log.date)

    /** День первой записи или null, если записей ещё нет. Перерывы и дела, записанные на завтра, не считаются. */
    fun firstRecord(records: Records, today: LocalDate): LocalDate? {
        val dates = records.days.filterNot(::isBlank).map { it.date } +
            records.habits.map { it.startDate } +
            records.checks.map { it.date } +
            records.sessions.map { it.date } +
            records.env.map { it.date }
        return dates.filter { it <= today.toString() }.minOrNull()?.let(LocalDate::parse)
    }

    /** Самая ранняя неделя, до которой можно листать: с первой записью или первым обзором. */
    fun firstWeek(records: Records, reviews: List<WeeklyReview>, today: LocalDate): LocalDate =
        (reviews.map { LocalDate.parse(it.weekStart) } + listOfNotNull(firstRecord(records, today)?.let(::weekStart)) + weekStart(today)).min()

    /**
     * Какую неделю показать. [selected] — выбранная прошлая неделя, null — текущая: так в полночь
     * на границе недели текущая сменяется новой, а выбранная остаётся на месте.
     */
    fun shownWeek(selected: LocalDate?, firstWeek: LocalDate, today: LocalDate): LocalDate {
        val current = weekStart(today)
        return if (selected == null || !selected.isBefore(current)) current else maxOf(selected, firstWeek)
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

    /** Факты недели. Считаются по дням ткани из [weekWeave], поэтому числа всегда сходятся с бусинами. */
    fun weekFacts(week: List<WeaveDay>, sessions: List<Session>, env: List<EnvChange>): WeekFacts {
        val days = week.filter { it.counted }
        val dates = days.map { it.date.toString() }.toSet()
        return WeekFacts(
            daysElapsed = days.size,
            phoneFreeMornings = days.count { it.phoneFree },
            prioritiesSet = days.count { it.priorities },
            eveningResets = days.count { it.reset },
            screensOff = days.count { it.screensOff },
            cycleDays = days.count { it.cycle == true },
            cycleElapsed = days.count { it.cycle != null },
            habits = days.flatMap { it.cycles }.map { it.habit }.distinct(),
            breaksTaken = days.sumOf { it.breaks },
            twoMinute = days.sumOf { it.twoMinute },
            minutes = sessions.filter { it.date in dates }.groupBy { it.kind }.mapValues { (_, v) -> v.sumOf { it.actualMinutes } },
            envChanges = env.count { it.date in dates },
        )
    }

    /** Сколько минут записать по таймеру: не больше плана, округление до минуты. */
    fun sessionMinutes(startedAt: Long, plannedMinutes: Int, now: Long): Int {
        val elapsed = ((now - startedAt + 30_000L) / 60_000L).toInt().coerceAtLeast(0)
        return minOf(elapsed, plannedMinutes)
    }

    /** Рабочие режимы (привычки 5 и 11). В отдыхе и тишине телефон и так откладывают в сторону. */
    fun isWork(kind: SessionKind): Boolean = kind == SessionKind.FOCUS || kind == SessionKind.WORK

    /**
     * Идёт рабочая сессия: можно закрывать другие приложения и не гасить экран.
     * Сверяется с часами, а не с тем, записана ли сессия: время вышло — телефон снова обычный.
     * Нижняя граница нужна, если часы перевели назад: блокировка не должна длиться дольше плана.
     */
    fun guardsFocus(timer: TimerState?, now: Long): Boolean =
        timer != null && isWork(timer.kind) && now >= timer.startedAt && now < timer.endsAt

    /**
     * Какую фразу показать перед выходом из фокуса. [seen] — номера уже показанных в этом круге, результат —
     * он же с новой фразой в конце. Порядок случайный, но повтор возможен, только когда прошли все [count],
     * и никогда — два раза подряд.
     */
    fun nextQuote(seen: List<Int>, count: Int, random: Random = Random): List<Int> {
        val all = (0 until count).toList()
        val shown = seen.filter { it in all }
        val left = all - shown.toSet()
        if (left.isNotEmpty()) return shown + left.random(random)
        return listOf((all - shown.last()).ifEmpty { all }.random(random))
    }
}
