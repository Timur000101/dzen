package app.dzen.domain

import app.dzen.data.DayLog
import app.dzen.data.EnvChange
import app.dzen.data.EnvKind
import app.dzen.data.Habit
import app.dzen.data.HabitCheck
import app.dzen.data.HabitOutcome
import app.dzen.data.Session
import app.dzen.data.SessionKind
import app.dzen.data.TimerState
import app.dzen.data.WeeklyReview
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import kotlin.random.Random

class CycleTest {
    private val today = LocalDate.of(2026, 12, 20)
    private val habit = Habit(id = 1, name = "Стакан воды", startDate = today.minusDays(9).toString())

    private fun check(daysAgo: Long) = HabitCheck(1, today.minusDays(daysAgo).toString())

    @Test
    fun `day number counts from one`() {
        assertEquals(10, Cycle.status(habit, emptyList(), today).dayNumber)
        assertEquals(1, Cycle.status(habit.copy(startDate = today.toString()), emptyList(), today).dayNumber)
    }

    @Test
    fun `today without a check is not a miss`() {
        val s = Cycle.status(habit, (1L..9L).map(::check), today)
        assertFalse(s.doneToday)
        assertFalse(s.missedYesterday)
        assertEquals(9, s.doneDays)
        assertNull(s.days[9]) // сегодня
        assertEquals(30, s.days.size)
    }

    @Test
    fun `returns after a miss are counted`() {
        // Отмечены 9, 8, 6, 5, 2, 1 дней назад: два возвращения (после 7 и после 4–3).
        val checks = listOf(9L, 8L, 6L, 5L, 2L, 1L).map(::check)
        val s = Cycle.status(habit, checks, today)
        assertEquals(2, s.returns)
        assertEquals(false, s.days[2]) // 7 дней назад
    }

    @Test
    fun `missed yesterday is detected`() {
        val s = Cycle.status(habit, listOf(check(3)), today)
        assertTrue(s.missedYesterday)
    }

    @Test
    fun `cycle end is reached on day thirty`() {
        val h = habit.copy(startDate = today.minusDays(29).toString())
        assertTrue(Cycle.status(h, emptyList(), today).reachedEnd)
        val extended = h.copy(cycleDays = 60)
        assertFalse(Cycle.status(extended, emptyList(), today).reachedEnd)
    }

    @Test
    fun `active habit is the last open one`() {
        val closed = habit.copy(id = 1, closedDate = today.toString(), outcome = HabitOutcome.ADOPTED)
        val open = habit.copy(id = 2, name = "Тишина")
        assertEquals(2L, Cycle.activeHabit(listOf(closed, open))?.id)
        assertNull(Cycle.activeHabit(listOf(closed)))
    }

    @Test
    fun `week starts on monday`() {
        assertEquals(LocalDate.of(2026, 12, 14), Cycle.weekStart(today)) // 20.12.2026 — воскресенье
        assertEquals(LocalDate.of(2026, 12, 14), Cycle.weekStart(LocalDate.of(2026, 12, 14)))
    }

    @Test
    fun `minutes for the last seven days are grouped by kind`() {
        val sessions = listOf(
            Session(date = today.toString(), kind = SessionKind.FOCUS, plannedMinutes = 45, actualMinutes = 40, startedAt = 0),
            Session(date = today.minusDays(6).toString(), kind = SessionKind.FOCUS, plannedMinutes = 45, actualMinutes = 45, startedAt = 0),
            Session(date = today.minusDays(7).toString(), kind = SessionKind.FOCUS, plannedMinutes = 45, actualMinutes = 45, startedAt = 0),
            Session(date = today.toString(), kind = SessionKind.SILENCE, plannedMinutes = 15, actualMinutes = 15, startedAt = 0),
        )
        val m = Cycle.minutesLast7(sessions, today)
        assertEquals(85, m[SessionKind.FOCUS])
        assertEquals(15, m[SessionKind.SILENCE])
    }

    @Test
    fun `week facts count only this week up to today`() {
        val monday = Cycle.weekStart(today) // 14.12
        val days = listOf(
            DayLog(date = "2026-12-13", phoneFreeMorning = true), // прошлая неделя
            DayLog(date = "2026-12-14", phoneFreeMorning = true, p1 = "a", p2 = "b", p3 = "c", twoMinuteCount = 3),
            DayLog(date = "2026-12-15", resetPhysical = true, resetDump = true, break1Done = true, break2Done = true),
            DayLog(date = "2026-12-16", p1 = "a", p2 = "", p3 = "c", twoMinuteCount = 2),
        )
        val checks = listOf(HabitCheck(1, "2026-12-14"), HabitCheck(1, "2026-12-15"), HabitCheck(2, "2026-12-15"))
        val habits = listOf(habit.copy(startDate = "2026-12-13"))
        fun facts(today: LocalDate) =
            Cycle.weekFacts(Cycle.weekWeave(monday, today, days, checks, habits, first = null), emptyList(), emptyList())
        val f = facts(today)
        assertEquals(7, f.daysElapsed)
        assertEquals(1, f.phoneFreeMornings)
        assertEquals(1, f.prioritiesSet)
        assertEquals(1, f.eveningResets)
        assertEquals(2, f.cycleDays)
        assertEquals(2, f.breaksTaken)
        assertEquals(5, f.twoMinute)
        // Середина недели: прошло 3 дня.
        assertEquals(3, facts(monday.plusDays(2)).daysElapsed)
    }

    @Test
    fun `session minutes are rounded and capped by plan`() {
        assertEquals(0, Cycle.sessionMinutes(0, 45, 20_000))
        assertEquals(1, Cycle.sessionMinutes(0, 45, 40_000))
        assertEquals(30, Cycle.sessionMinutes(0, 45, 30 * 60_000L))
        assertEquals(45, Cycle.sessionMinutes(0, 45, 5 * 3_600_000L))
    }

    @Test
    fun `decision is due after the last day is marked or passed`() {
        val h = habit.copy(startDate = today.minusDays(29).toString())
        // День 30, ещё не отмечен: сначала даём отметить сам день.
        assertFalse(Cycle.status(h, emptyList(), today).decisionDue)
        assertTrue(Cycle.status(h, listOf(check(0)), today).decisionDue)
        // День 31: решать пора, даже если последний день пропущен.
        assertTrue(Cycle.status(h, emptyList(), today.plusDays(1)).decisionDue)
        assertEquals(0, Cycle.status(h, emptyList(), today).daysAhead)
        assertEquals(20, Cycle.status(habit, emptyList(), today).daysAhead)
    }

    @Test
    fun `day phase follows morning end and evening reset`() {
        val evening = LocalTime.of(21, 30)
        assertEquals(DayPhase.MORNING, Cycle.dayPhase(LocalTime.of(8, 59), evening))
        assertEquals(DayPhase.DAY, Cycle.dayPhase(LocalTime.of(9, 0), evening))
        assertEquals(DayPhase.DAY, Cycle.dayPhase(LocalTime.of(21, 29), evening))
        assertEquals(DayPhase.EVENING, Cycle.dayPhase(LocalTime.of(21, 30), evening))
    }

    @Test
    fun `priorities are set only when all three are written`() {
        val day = DayLog("2026-12-20", p1 = "a", p2 = "b", p3 = "c")
        assertTrue(Cycle.prioritiesSet(day))
        assertFalse(Cycle.prioritiesSet(day.copy(p3 = "")))
        assertFalse(Cycle.prioritiesSet(day.copy(p2 = " ")))
    }

    @Test
    fun `evening reset counts tasks of tomorrow, not of today`() {
        val day = DayLog("2026-12-20")
        val next = DayLog("2026-12-21")
        val tasks = next.copy(p1 = "a", p2 = "b", p3 = "c")
        assertEquals(0, Cycle.resetSteps(day, next))
        assertEquals(0, Cycle.resetSteps(day.copy(p1 = "a", p2 = "b", p3 = "c"), next))
        assertEquals(0, Cycle.resetSteps(day, next.copy(p1 = "a", p2 = "b")))
        assertEquals(1, Cycle.resetSteps(day, tasks))
        // Отметки завтрашнего дня сегодняшний сброс не закрывают.
        assertEquals(0, Cycle.resetSteps(day, next.copy(resetPhysical = true, resetDump = true, screensOff = true)))
        val done = day.copy(resetPhysical = true, resetDump = true, screensOff = true)
        assertEquals(Cycle.RESET_STEPS - 1, Cycle.resetSteps(done, next))
        assertEquals(Cycle.RESET_STEPS, Cycle.resetSteps(done, tasks))
    }

    @Test
    fun `tasks written in the evening count on their own day`() {
        val tuesday = LocalDate.of(2026, 12, 15)
        val days = listOf(DayLog("2026-12-16", p1 = "a", p2 = "b", p3 = "c"))
        fun facts(today: LocalDate) =
            Cycle.weekFacts(Cycle.weekWeave(Cycle.weekStart(today), today, days, emptyList(), emptyList(), first = null), emptyList(), emptyList())
        assertEquals(0, facts(tuesday).prioritiesSet)
        assertEquals(1, facts(tuesday.plusDays(1)).prioritiesSet)
        assertNull(Cycle.firstRecord(noRecords.copy(days = days), tuesday))
    }

    @Test
    fun `week weave splits the week by day`() {
        val monday = Cycle.weekStart(today)
        val wednesday = monday.plusDays(2)
        val days = listOf(
            DayLog(monday.toString(), phoneFreeMorning = true, break1Done = true, break2Done = true, twoMinuteCount = 3),
            DayLog(wednesday.toString(), p1 = "a", p2 = "b", p3 = "c", break2Done = true, resetPhysical = true, resetDump = true),
        )
        val checks = listOf(HabitCheck(1, monday.toString()), HabitCheck(2, wednesday.toString()))
        val habits = listOf(habit.copy(startDate = monday.toString()))
        val weave = Cycle.weekWeave(monday, wednesday, days, checks, habits, first = null)
        assertEquals(7, weave.size)
        assertTrue(weave[0].phoneFree)
        assertEquals(2, weave[0].breaks)
        assertEquals(3, weave[0].twoMinute)
        assertEquals(true, weave[0].cycle)
        assertEquals(false, weave[2].cycle) // отметка привычки, которой нет в списке
        assertTrue(weave[2].priorities)
        assertTrue(weave[2].reset)
        assertEquals(1, weave[2].breaks)
        assertFalse(weave[2].future)
        assertTrue(weave[3].future)
        assertNull(Cycle.weekWeave(monday, wednesday, days, checks, emptyList(), first = null)[0].cycle)
    }

    // ---------- Прошлые недели и дни ----------

    private val monday = LocalDate.of(2026, 12, 14)
    private val noRecords = Records(emptyList(), emptyList(), emptyList(), emptyList(), emptyList())

    private fun session(date: String, startedAt: Long = 0, minutes: Int = 45) =
        Session(date = date, kind = SessionKind.FOCUS, plannedMinutes = 45, actualMinutes = minutes, startedAt = startedAt)

    private fun review(weekStart: String) = WeeklyReview(weekStart = weekStart, createdAt = 0)

    @Test
    fun `past week takes marks from the cycle that ran then`() {
        // Старый цикл закрыт в среду 9-го, новый начат в пятницу 11-го; в четверг цикла не было.
        val old = Habit(id = 1, name = "Вода", startDate = "2026-11-20", closedDate = "2026-12-09", outcome = HabitOutcome.DROPPED)
        val new = Habit(id = 2, name = "Тишина", startDate = "2026-12-11")
        val checks = listOf(HabitCheck(1, "2026-12-07"), HabitCheck(1, "2026-12-09"), HabitCheck(2, "2026-12-11"), HabitCheck(2, "2026-12-13"))
        val week = Cycle.weekWeave(monday.minusWeeks(1), today, emptyList(), checks, listOf(old, new), first = LocalDate.of(2026, 11, 20))
        assertEquals(listOf(true, false, true, null, true, false, true), week.map { it.cycle })
        val f = Cycle.weekFacts(week, emptyList(), emptyList())
        assertEquals(4, f.cycleDays)
        assertEquals(6, f.cycleElapsed)
        assertEquals(7, f.daysElapsed)
    }

    @Test
    fun `two cycles on one day make one mark`() {
        val old = Habit(id = 1, name = "Вода", startDate = "2026-12-01", closedDate = "2026-12-15", outcome = HabitOutcome.ADOPTED)
        val new = Habit(id = 2, name = "Тишина", startDate = "2026-12-15")
        val checks = listOf(HabitCheck(1, "2026-12-15"), HabitCheck(2, "2026-12-15"))
        assertEquals(listOf(DayCycle(old, true), DayCycle(new, true)), Cycle.cyclesOn(LocalDate.of(2026, 12, 15), listOf(old, new), checks))
        val week = Cycle.weekWeave(monday, today, emptyList(), checks, listOf(old, new), first = null)
        assertEquals(1, Cycle.weekFacts(week, emptyList(), emptyList()).cycleDays)
    }

    @Test
    fun `days after the last cycle day are not misses until it is extended`() {
        // Последний день нити — 30 ноября, закрыли только 5 декабря.
        val h = Habit(id = 1, name = "Вода", startDate = "2026-11-01", closedDate = "2026-12-05")
        val lastDay = LocalDate.of(2026, 11, 30)
        assertEquals(listOf(DayCycle(h, false)), Cycle.cyclesOn(lastDay, listOf(h), emptyList()))
        assertTrue(Cycle.cyclesOn(lastDay.plusDays(1), listOf(h), emptyList()).isEmpty())
        assertTrue(Cycle.cyclesOn(lastDay.plusDays(1), listOf(h.copy(closedDate = null)), emptyList()).isEmpty())
        val extended = h.copy(cycleDays = 60, closedDate = null)
        assertEquals(1, Cycle.cyclesOn(lastDay.plusDays(1), listOf(extended), emptyList()).size)
        assertTrue(Cycle.cyclesOn(LocalDate.of(2026, 10, 31), listOf(h), emptyList()).isEmpty())
    }

    @Test
    fun `days before the first record are not counted`() {
        val wednesday = monday.plusDays(2)
        val days = listOf(DayLog(wednesday.toString(), phoneFreeMorning = true))
        val week = Cycle.weekWeave(monday, today, days, emptyList(), emptyList(), first = wednesday)
        assertEquals(listOf(true, true, false, false, false, false, false), week.map { it.before })
        val f = Cycle.weekFacts(week, emptyList(), emptyList())
        assertEquals(5, f.daysElapsed)
        assertEquals(1, f.phoneFreeMornings)
        assertEquals(0, f.cycleElapsed)
    }

    @Test
    fun `without records the current week is usual and past weeks are not misses`() {
        assertEquals(7, Cycle.weekFacts(Cycle.weekWeave(monday, today, emptyList(), emptyList(), emptyList(), null), emptyList(), emptyList()).daysElapsed)
        assertTrue(Cycle.weekWeave(monday.minusWeeks(1), today, emptyList(), emptyList(), emptyList(), null).all { it.before })
    }

    @Test
    fun `past week facts take sessions and environment of that week`() {
        val sessions = listOf(session("2026-12-06"), session("2026-12-07"), session("2026-12-13", minutes = 20), session("2026-12-14"))
        val env = listOf("2026-12-06", "2026-12-10", "2026-12-14").map { EnvChange(date = it, obstacle = "", change = "", kind = EnvKind.FRICTION) }
        val week = Cycle.weekWeave(monday.minusWeeks(1), today, emptyList(), emptyList(), emptyList(), first = LocalDate.of(2026, 12, 6))
        val f = Cycle.weekFacts(week, sessions, env)
        assertEquals(65, f.minutes[SessionKind.FOCUS])
        assertEquals(1, f.envChanges)
    }

    @Test
    fun `first record ignores empty days and plans for tomorrow`() {
        assertNull(Cycle.firstRecord(noRecords, today))
        val empty = DayLog("2026-12-01")
        val tomorrow = DayLog(today.plusDays(1).toString(), break1 = "11:00")
        assertNull(Cycle.firstRecord(noRecords.copy(days = listOf(empty, tomorrow)), today))
        val r = noRecords.copy(
            days = listOf(empty, DayLog("2026-12-16", twoMinuteCount = 1)),
            habits = listOf(habit.copy(startDate = "2026-12-12")),
            sessions = listOf(session("2026-12-10")),
        )
        assertEquals(LocalDate.of(2026, 12, 10), Cycle.firstRecord(r, today))
    }

    @Test
    fun `first week covers records and reviews`() {
        assertEquals(monday, Cycle.firstWeek(noRecords, emptyList(), today))
        val r = noRecords.copy(sessions = listOf(session("2026-12-10")))
        assertEquals(LocalDate.of(2026, 12, 7), Cycle.firstWeek(r, listOf(review("2026-12-14")), today))
        assertEquals(LocalDate.of(2026, 11, 30), Cycle.firstWeek(r, listOf(review("2026-11-30")), today))
    }

    @Test
    fun `shown week stays within bounds and survives midnight`() {
        val first = LocalDate.of(2026, 11, 30)
        val past = LocalDate.of(2026, 12, 7)
        assertEquals(monday, Cycle.shownWeek(null, first, today))
        assertEquals(past, Cycle.shownWeek(past, first, today))
        assertEquals(first, Cycle.shownWeek(first.minusWeeks(1), first, today))
        assertEquals(monday, Cycle.shownWeek(monday.plusWeeks(1), first, today))
        // Полночь с воскресенья на понедельник.
        val nextDay = today.plusDays(1)
        assertEquals(nextDay, Cycle.shownWeek(null, first, nextDay))
        assertEquals(past, Cycle.shownWeek(past, first, nextDay))
    }

    @Test
    fun `day record collects everything written that day`() {
        val date = LocalDate.of(2026, 12, 10)
        val h = habit.copy(startDate = "2026-12-01")
        val log = DayLog(date.toString(), p1 = "Отчёт", p1Done = true, quietApproval = "Спокойно")
        val r = Records(
            days = listOf(log, DayLog("2026-12-11", twoMinuteCount = 4)),
            habits = listOf(h),
            checks = listOf(HabitCheck(1, date.toString())),
            sessions = listOf(session("2026-12-10", startedAt = 2), session("2026-12-11"), session("2026-12-10", startedAt = 1)),
            env = emptyList(),
        )
        val d = Cycle.dayRecord(date, r)
        assertEquals(log, d.log)
        assertEquals(listOf(DayCycle(h, true)), d.cycles)
        assertEquals(listOf(1L, 2L), d.sessions.map { it.startedAt })
        assertFalse(d.isEmpty)
    }

    @Test
    fun `day without marks is empty even inside a cycle`() {
        val r = noRecords.copy(
            days = listOf(DayLog("2026-12-15", p1 = " ")),
            habits = listOf(habit),
        )
        val d = Cycle.dayRecord(LocalDate.of(2026, 12, 15), r)
        assertTrue(d.isEmpty)
        assertEquals(listOf(DayCycle(habit, false)), d.cycles)
        assertFalse(Cycle.dayRecord(LocalDate.of(2026, 12, 15), r.copy(checks = listOf(HabitCheck(1, "2026-12-15")))).isEmpty)
        assertFalse(Cycle.dayRecord(LocalDate.of(2026, 12, 16), r.copy(sessions = listOf(session("2026-12-16")))).isEmpty)
    }

    @Test
    fun `first record is found in every source`() {
        val d = "2026-12-10"
        val sources = mapOf(
            "дни" to noRecords.copy(days = listOf(DayLog(d, screensOff = true))),
            "цикл" to noRecords.copy(habits = listOf(habit.copy(startDate = d))),
            "отметка" to noRecords.copy(checks = listOf(HabitCheck(1, d))),
            "сессия" to noRecords.copy(sessions = listOf(session(d))),
            "среда" to noRecords.copy(env = listOf(EnvChange(date = d, obstacle = "", change = "", kind = EnvKind.FRICTION))),
        )
        sources.forEach { (name, r) ->
            assertEquals(name, LocalDate.parse(d), Cycle.firstRecord(r, today))
            assertEquals(name, LocalDate.of(2026, 12, 7), Cycle.firstWeek(r, emptyList(), today))
        }
    }

    @Test
    fun `any single mark makes a day not blank`() {
        val empty = DayLog("2026-12-15")
        assertTrue(Cycle.isBlank(empty))
        assertTrue(Cycle.isBlank(empty.copy(p2 = " ", dumpText = "\n", quietApproval = " ")))
        listOf(
            empty.copy(phoneFreeMorning = true),
            empty.copy(p1 = "a"), empty.copy(p2 = "a"), empty.copy(p3 = "a"),
            empty.copy(break1 = "11:00"), empty.copy(break2 = "16:00"),
            empty.copy(break1Done = true), empty.copy(break2Done = true),
            empty.copy(twoMinuteCount = 1),
            empty.copy(resetPhysical = true), empty.copy(resetDump = true), empty.copy(dumpText = "a"),
            empty.copy(screensOff = true),
            empty.copy(quietApproval = "a"),
        ).forEach { assertFalse(it.toString(), Cycle.isBlank(it)) }
    }

    @Test
    fun `week across new year keeps its days and the cycle`() {
        // 1 января 2027 — пятница; цикл начат в прошлом году и закрыт в новом.
        val start = LocalDate.of(2026, 12, 28)
        val h = Habit(id = 1, name = "Вода", startDate = "2026-12-20", closedDate = "2027-01-02", outcome = HabitOutcome.DROPPED)
        val checks = listOf(HabitCheck(1, "2026-12-31"), HabitCheck(1, "2027-01-01"))
        val sessions = listOf(session("2026-12-27"), session("2026-12-31"), session("2027-01-03"), session("2027-01-04"))
        val week = Cycle.weekWeave(start, LocalDate.of(2027, 2, 1), emptyList(), checks, listOf(h), first = LocalDate.of(2026, 12, 20))
        assertEquals(listOf(false, false, false, true, true, false, null), week.map { it.cycle })
        val f = Cycle.weekFacts(week, sessions, emptyList())
        assertEquals(2, f.cycleDays)
        assertEquals(6, f.cycleElapsed)
        assertEquals(90, f.minutes[SessionKind.FOCUS])
    }

    @Test
    fun `current week totals leave out days that have not come`() {
        // Перерыв на завтра уже поставлен, в базе есть строка будущего дня: в итоги она не идёт.
        val wednesday = monday.plusDays(2)
        val days = listOf(DayLog(monday.toString(), break1Done = true), DayLog(wednesday.plusDays(1).toString(), break1 = "11:00", break1Done = true, twoMinuteCount = 5))
        val week = Cycle.weekWeave(monday, wednesday, days, emptyList(), listOf(habit.copy(startDate = monday.toString())), first = monday)
        val f = Cycle.weekFacts(week, listOf(session(wednesday.plusDays(1).toString())), emptyList())
        assertEquals(1, f.breaksTaken)
        assertEquals(0, f.twoMinute)
        assertEquals(3, f.cycleElapsed)
        assertTrue(f.minutes.isEmpty())
    }

    @Test
    fun `week names the habits whose cycles ran`() {
        val old = Habit(id = 1, name = "Вода", startDate = "2026-11-20", closedDate = "2026-12-09", outcome = HabitOutcome.DROPPED)
        val new = Habit(id = 2, name = "Тишина", startDate = "2026-12-11")
        fun names(weekStart: LocalDate, today: LocalDate, habits: List<Habit> = listOf(old, new)) =
            Cycle.weekFacts(Cycle.weekWeave(weekStart, today, emptyList(), emptyList(), habits, first = LocalDate.of(2026, 11, 20)), emptyList(), emptyList())
                .habits.map { it.name }
        assertEquals(listOf("Вода"), names(monday.minusWeeks(2), today))
        assertEquals(listOf("Вода", "Тишина"), names(monday.minusWeeks(1), today)) // сменились за неделю
        assertEquals(listOf("Тишина"), names(monday, today)) // закрытая привычка на новую неделю не переходит
        assertEquals(emptyList<String>(), names(monday, today, listOf(old))) // цикла не было
        // В четверг 10-го новый цикл ещё не начат: будущие дни недели не в счёт.
        assertEquals(listOf("Вода"), names(monday.minusWeeks(1), LocalDate.of(2026, 12, 10)))
    }

    @Test
    fun `habits replaced on the same day are named in order`() {
        val old = Habit(id = 1, name = "Вода", startDate = "2026-12-01", closedDate = "2026-12-14", outcome = HabitOutcome.ADOPTED)
        val new = Habit(id = 2, name = "Тишина", startDate = "2026-12-14")
        val week = Cycle.weekWeave(monday, today, emptyList(), emptyList(), listOf(old, new), first = null)
        assertEquals(listOf(old, new), Cycle.weekFacts(week, emptyList(), emptyList()).habits)
    }

    @Test
    fun `day with only an environment change is not empty`() {
        fun env(id: Long, date: String) = EnvChange(id = id, date = date, obstacle = "Телефон у кровати", change = "Зарядка на кухне", kind = EnvKind.FRICTION)
        val r = noRecords.copy(env = listOf(env(3, "2026-12-16"), env(2, "2026-12-15"), env(1, "2026-12-15")))
        val d = Cycle.dayRecord(LocalDate.of(2026, 12, 15), r)
        assertEquals(listOf(1L, 2L), d.env.map { it.id })
        assertFalse(d.isEmpty)
        assertTrue(Cycle.dayRecord(LocalDate.of(2026, 12, 17), r).isEmpty)
    }

    @Test
    fun `last days end with today and keep misses`() {
        val s = Cycle.status(habit, listOf(1L, 2L, 4L).map(::check), today)
        val strip = Cycle.lastDays(s, today)
        assertEquals(today.minusDays(6), strip.first().first)
        assertEquals(today, strip.last().first)
        // 6 и 5 дней назад — пропуски, 4 — отмечен, 3 — пропуск, 2 и 1 — отмечены, сегодня ещё открыто.
        assertEquals(listOf(false, false, true, false, true, true, null), strip.map { it.second })
    }

    @Test
    fun `last days before the cycle start are empty`() {
        val young = habit.copy(startDate = today.minusDays(1).toString())
        val strip = Cycle.lastDays(Cycle.status(young, listOf(check(1), check(0)), today), today)
        assertEquals(listOf(null, null, null, null, null, true, true), strip.map { it.second })
    }

    private val start = 1_000_000_000L
    private fun timer(kind: SessionKind) = TimerState(kind, "Черновик", 45, start)

    @Test
    fun `phone is guarded only in work sessions`() {
        val now = start + 60_000L
        assertTrue(Cycle.guardsFocus(timer(SessionKind.FOCUS), now))
        assertTrue(Cycle.guardsFocus(timer(SessionKind.WORK), now))
        assertFalse(Cycle.guardsFocus(timer(SessionKind.REST), now))
        assertFalse(Cycle.guardsFocus(timer(SessionKind.SILENCE), now))
        assertFalse(Cycle.guardsFocus(null, now))
    }

    @Test
    fun `guard ends with the planned time even if the session is not saved`() {
        val t = timer(SessionKind.FOCUS)
        assertTrue(Cycle.guardsFocus(t, start))
        assertTrue(Cycle.guardsFocus(t, t.endsAt - 1))
        assertFalse(Cycle.guardsFocus(t, t.endsAt))
    }

    @Test
    fun `clock moved back does not extend the guard`() {
        assertFalse(Cycle.guardsFocus(timer(SessionKind.WORK), start - 60_000L))
    }

    @Test
    fun `every quote is shown once before any repeats`() {
        var seen = emptyList<Int>()
        repeat(9) { seen = Cycle.nextQuote(seen, 9, Random(it)) }
        assertEquals((0..8).toSet(), seen.toSet())
        assertEquals(9, seen.size)
    }

    @Test
    fun `new round of quotes does not start with the last one`() {
        repeat(50) { seed ->
            val next = Cycle.nextQuote(listOf(2, 0, 1), 3, Random(seed))
            assertEquals(1, next.size)
            assertTrue(next.single() in listOf(0, 2))
        }
        assertEquals(listOf(0), Cycle.nextQuote(listOf(0), 1))
    }

    @Test
    fun `quotes removed from the list are forgotten`() {
        assertEquals(listOf(0, 1), Cycle.nextQuote(listOf(7, 0), 2))
    }
}
