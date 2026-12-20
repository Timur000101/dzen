package app.dzen.domain

import app.dzen.data.DayLog
import app.dzen.data.Habit
import app.dzen.data.HabitCheck
import app.dzen.data.HabitOutcome
import app.dzen.data.Session
import app.dzen.data.SessionKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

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
        val f = Cycle.weekFacts(monday, today, days, checks, 1L, emptyList(), emptyList())
        assertEquals(7, f.daysElapsed)
        assertEquals(1, f.phoneFreeMornings)
        assertEquals(1, f.prioritiesSet)
        assertEquals(1, f.eveningResets)
        assertEquals(2, f.cycleDays)
        assertEquals(2, f.breaksTaken)
        assertEquals(5, f.twoMinute)
        // Середина недели: прошло 3 дня.
        assertEquals(3, Cycle.weekFacts(monday, monday.plusDays(2), days, checks, 1L, emptyList(), emptyList()).daysElapsed)
    }

    @Test
    fun `session minutes are rounded and capped by plan`() {
        assertEquals(0, Cycle.sessionMinutes(0, 45, 20_000))
        assertEquals(1, Cycle.sessionMinutes(0, 45, 40_000))
        assertEquals(30, Cycle.sessionMinutes(0, 45, 30 * 60_000L))
        assertEquals(45, Cycle.sessionMinutes(0, 45, 5 * 3_600_000L))
    }
}
