package app.dzen.domain

import app.dzen.data.DailyReview
import app.dzen.data.FireEntry
import app.dzen.data.Feeling
import app.dzen.data.Practice
import app.dzen.data.PracticeLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DisciplineTest {
    private val today = LocalDate.of(2026, 12, 20)
    private val practice = Practice(id = 1, name = "Код", floorMinutes = 30, createdDate = today.minusDays(9).toString())

    private fun log(daysAgo: Long, minutes: Int) =
        PracticeLog(practiceId = 1, date = today.minusDays(daysAgo).toString(), minutes = minutes, createdAt = 0)

    @Test
    fun `minutes of one day are summed and compared with the floor`() {
        val logs = listOf(log(0, 10), log(0, 25))
        val s = Discipline.practiceStats(practice, logs, today)
        assertEquals(35, s.todayMinutes)
        assertTrue(s.metToday)
    }

    @Test
    fun `unfinished today is not a miss and runs count correctly`() {
        // Дни 9..1 назад выполнены, кроме 4 дня назад; сегодня ещё ничего.
        val logs = (1L..9L).filter { it != 4L }.map { log(it, 30) }
        val s = Discipline.practiceStats(practice, logs, today)
        assertFalse(s.metToday)
        assertFalse(s.missedYesterday)
        assertEquals(3, s.currentRun) // 3, 2, 1 дня назад
        assertEquals(5, s.bestRun) // 9..5 дней назад
        assertEquals(8, s.totalDaysMet)
        assertEquals(1, s.returns) // вернулся после пропуска 4 дня назад
    }

    @Test
    fun `missed yesterday and two in a row are detected`() {
        val logs = listOf(log(5, 30), log(4, 30), log(3, 30))
        val s = Discipline.practiceStats(practice, logs, today)
        assertTrue(s.missedYesterday)
        assertTrue(s.missedTwoInRow)
        assertEquals(0, s.currentRun)
    }

    @Test
    fun `days before the practice started are not misses`() {
        val fresh = practice.copy(createdDate = today.toString())
        val s = Discipline.practiceStats(fresh, emptyList(), today)
        assertFalse(s.missedYesterday)
        assertEquals(0, s.last14Count)
        assertNull(s.strip.first())
    }

    @Test
    fun `floor suggestions follow the rules`() {
        assertEquals(FloorSuggestion.Raise(40), Discipline.suggestFloor(30, 14, 14, 50.0))
        assertNull(Discipline.suggestFloor(30, 13, 14, 50.0)) // был пропуск — не поднимаем
        assertNull(Discipline.suggestFloor(30, 14, 14, 35.0)) // нет запаса — не поднимаем
        assertEquals(FloorSuggestion.Lower(15), Discipline.suggestFloor(30, 3, 10, 12.0))
        assertEquals(FloorSuggestion.Lower(2), Discipline.suggestFloor(5, 1, 7, 1.0))
        assertNull(Discipline.suggestFloor(1, 0, 7, 0.0)) // ниже одной минуты некуда
    }

    @Test
    fun `wind relapse needs a strong period followed by silence`() {
        val strong = (15L..42L).map { today.minusDays(it) }.toSet()
        assertTrue(Discipline.windRelapse(today, strong))
        val stillTracking = strong + (1L..7L).map { today.minusDays(it) }
        assertFalse(Discipline.windRelapse(today, stillTracking))
        assertFalse(Discipline.windRelapse(today, emptySet()))
    }

    @Test
    fun `diagnosis starts with earth when there is no tracking`() {
        val s = Discipline.practiceStats(practice, emptyList(), today)
        val d = Discipline.diagnose(today, listOf(s), emptySet(), emptyList(), emptyList())
        assertEquals(Ring.EARTH, d.ring)
    }

    @Test
    fun `diagnosis points to water when the floor does not hold`() {
        val logs = listOf(log(1, 30), log(3, 30), log(5, 30), log(7, 5))
        val s = Discipline.practiceStats(practice, logs, today)
        val tracked = (1L..7L).map { today.minusDays(it) }.toSet()
        val d = Discipline.diagnose(today, listOf(s), tracked, emptyList(), emptyList())
        assertEquals(Ring.WATER, d.ring)
    }

    @Test
    fun `diagnosis points to fire when fire tasks are overdue`() {
        val logs = (1L..9L).map { log(it, 30) }
        val s = Discipline.practiceStats(practice, logs, today)
        val tracked = (1L..9L).map { today.minusDays(it) }.toSet()
        val overdue = (2L..3L).map {
            FireEntry(
                date = today.minusDays(it + 1).toString(), feeling = Feeling.ANGER, intensity = 5,
                cause = "c", weakness = "w", taskWhen = "", taskAction = "a", approach = "",
                taskDate = today.minusDays(it).toString(), createdAt = 0,
            )
        }
        val d = Discipline.diagnose(today, listOf(s), tracked, overdue, emptyList())
        assertEquals(Ring.FIRE, d.ring)
    }

    @Test
    fun `long term compares first and recent review gaps`() {
        val reviews = (0 until 28).map { i ->
            DailyReview(
                date = today.minusDays(27L - i).toString(),
                plannedMinutes = 60,
                actualMinutes = if (i < 14) 20 else 50,
                reviewedAt = 1L,
            )
        }
        val lt = Discipline.longTerm(emptyList(), emptyList(), reviews, emptyList(), emptyList(), today)
        assertEquals(40.0, lt.firstGapAvg!!, 0.001)
        assertEquals(10.0, lt.recentGapAvg!!, 0.001)
    }
}
