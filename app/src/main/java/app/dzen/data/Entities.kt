package app.dzen.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Один день. Утро — привычка 1 (первые 30 минут без телефона и ровно три главных дела; дела обычно
 * записаны накануне, во время вечернего сброса, но лежат в том дне, на который назначены),
 * перерывы — привычка 5 (два по 20 минут, как неотменяемые встречи),
 * двухминутки — привычка 10, вечерний сброс — привычка 8.
 * Дата — ISO-строка yyyy-MM-dd, время перерывов — "HH:mm" или пусто.
 */
@Entity(tableName = "days")
data class DayLog(
    @PrimaryKey val date: String,
    val phoneFreeMorning: Boolean = false,
    val p1: String = "",
    val p2: String = "",
    val p3: String = "",
    val p1Done: Boolean = false,
    val p2Done: Boolean = false,
    val p3Done: Boolean = false,
    val break1: String = "",
    val break2: String = "",
    val break1Done: Boolean = false,
    val break2Done: Boolean = false,
    val twoMinuteCount: Int = 0,
    val resetPhysical: Boolean = false,
    val resetDump: Boolean = false,
    val dumpText: String = "",
    val screensOff: Boolean = false,
    /** «Единственное одобрение, которое имеет значение, — то, что даёшь себе сам, тихо». */
    val quietApproval: String = "",
)

enum class HabitOutcome { ADOPTED, DROPPED }

/**
 * Привычка цикла — привычка 3: одна за раз, 30 дней, ничего нового до 30-го дня.
 * Через этот механизм по одной внедряются и остальные привычки видео.
 */
@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val anchor: String = "",
    /** Номер привычки из видео (1–13) или 0 — своя. */
    val sourceHabit: Int = 0,
    val startDate: String,
    val cycleDays: Int = 30,
    val closedDate: String? = null,
    val outcome: HabitOutcome? = null,
)

@Entity(
    tableName = "habit_checks",
    primaryKeys = ["habitId", "date"],
    foreignKeys = [ForeignKey(Habit::class, ["id"], ["habitId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("habitId")],
)
data class HabitCheck(val habitId: Long, val date: String)

/** Проверка автоматизма SRBAI (Gardner et al., 2012): 4 утверждения, 1–7. */
@Entity(
    tableName = "automaticity_checks",
    foreignKeys = [ForeignKey(Habit::class, ["id"], ["habitId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("habitId")],
)
data class AutomaticityCheck(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val date: String,
    val a1: Int,
    val a2: Int,
    val a3: Int,
    val a4: Int,
) {
    fun score(): Double = (a1 + a2 + a3 + a4) / 4.0
}

/** Режимы таймера: однозадачность (11), глубокая работа и отдых (5), тишина (12). */
enum class SessionKind(val title: String, val defaultMinutes: Int) {
    FOCUS("Однозадачность", 45),
    WORK("Глубокая работа", 90),
    REST("Отдых", 20),
    SILENCE("Тишина", 15),
}

@Entity(tableName = "sessions", indices = [Index("date")])
data class Session(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val kind: SessionKind,
    val task: String = "",
    val plannedMinutes: Int,
    val actualMinutes: Int,
    val startedAt: Long,
)

/** Привычка 2: трение для того, что мешает, видимость для того, что нужно. */
enum class EnvKind(val title: String) {
    FRICTION("Трение"),
    VISIBILITY("Видимость"),
}

@Entity(tableName = "env_changes")
data class EnvChange(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val obstacle: String,
    val change: String,
    val kind: EnvKind,
)

/** Привычка 4: список прекращений. В работе — один пункт за раз. */
enum class StopStatus { LIST, ACTIVE, STOPPED }

@Entity(tableName = "stop_items")
data class StopItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val status: StopStatus = StopStatus.LIST,
    val createdDate: String,
    val stoppedDate: String? = null,
)

/** Привычка 9: решение, принятое раз и навсегда. */
@Entity(tableName = "rules")
data class Rule(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val createdDate: String,
)

/** Привычка 6: цель, о которой никому не рассказываешь до результата. */
@Entity(tableName = "private_goals")
data class PrivateGoal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val createdDate: String,
    val resultDate: String? = null,
    val resultNote: String = "",
)

/**
 * Привычка 7 (еженедельный обзор: что сработало, что нет, что скорректирую)
 * + привычка 13 (один из четырёх вопросов честности) + прогулка в одиночестве (12).
 * Ключ — понедельник недели.
 */
@Entity(tableName = "weekly_reviews")
data class WeeklyReview(
    @PrimaryKey val weekStart: String,
    val worked: String = "",
    val didnt: String = "",
    val adjust: String = "",
    val honestyIndex: Int = -1,
    val honestyNote: String = "",
    val soloWalk: Boolean = false,
    val createdAt: Long,
)
