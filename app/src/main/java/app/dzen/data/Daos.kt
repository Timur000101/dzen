package app.dzen.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Один DAO на всё: данных у личного приложения немного, наблюдаем таблицы целиком. */
@Dao
interface DzenDao {
    // --- Дни ---
    @Query("SELECT * FROM days ORDER BY date")
    fun days(): Flow<List<DayLog>>

    @Query("SELECT * FROM days WHERE date = :date")
    suspend fun day(date: String): DayLog?

    @Upsert
    suspend fun upsertDay(day: DayLog)

    // --- Привычка цикла ---
    @Query("SELECT * FROM habits ORDER BY startDate, id")
    fun habits(): Flow<List<Habit>>

    @Insert
    suspend fun insertHabit(habit: Habit): Long

    @Upsert
    suspend fun upsertHabit(habit: Habit)

    @Delete
    suspend fun deleteHabit(habit: Habit)

    @Query("SELECT * FROM habit_checks ORDER BY date")
    fun habitChecks(): Flow<List<HabitCheck>>

    @Upsert
    suspend fun upsertCheck(check: HabitCheck)

    @Delete
    suspend fun deleteCheck(check: HabitCheck)

    @Query("SELECT * FROM automaticity_checks ORDER BY date, id")
    fun automaticity(): Flow<List<AutomaticityCheck>>

    @Insert
    suspend fun insertAutomaticity(check: AutomaticityCheck)

    // --- Таймер ---
    @Query("SELECT * FROM sessions ORDER BY startedAt DESC")
    fun sessions(): Flow<List<Session>>

    @Insert
    suspend fun insertSession(session: Session)

    // --- Система ---
    @Query("SELECT * FROM env_changes ORDER BY date DESC, id DESC")
    fun envChanges(): Flow<List<EnvChange>>

    @Upsert
    suspend fun upsertEnv(e: EnvChange)

    @Delete
    suspend fun deleteEnv(e: EnvChange)

    @Query("SELECT * FROM stop_items ORDER BY id")
    fun stopItems(): Flow<List<StopItem>>

    @Upsert
    suspend fun upsertStop(s: StopItem)

    @Delete
    suspend fun deleteStop(s: StopItem)

    @Query("SELECT * FROM rules ORDER BY id")
    fun rules(): Flow<List<Rule>>

    @Upsert
    suspend fun upsertRule(r: Rule)

    @Delete
    suspend fun deleteRule(r: Rule)

    @Query("SELECT * FROM private_goals ORDER BY id DESC")
    fun goals(): Flow<List<PrivateGoal>>

    @Upsert
    suspend fun upsertGoal(g: PrivateGoal)

    @Delete
    suspend fun deleteGoal(g: PrivateGoal)

    // --- Неделя ---
    @Query("SELECT * FROM weekly_reviews ORDER BY weekStart DESC")
    fun weekly(): Flow<List<WeeklyReview>>

    @Query("SELECT * FROM weekly_reviews WHERE weekStart = :weekStart")
    suspend fun weeklyFor(weekStart: String): WeeklyReview?

    @Upsert
    suspend fun upsertWeekly(w: WeeklyReview)
}
