package app.dzen.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface HourDao {
    @Query("SELECT * FROM hour_entries ORDER BY date, hour")
    fun observeAll(): Flow<List<HourEntry>>

    @Upsert
    suspend fun upsert(entry: HourEntry)

    @Query("DELETE FROM hour_entries WHERE date = :date AND hour = :hour")
    suspend fun delete(date: String, hour: Int)

    @Query("SELECT * FROM hour_entries ORDER BY date, hour")
    suspend fun all(): List<HourEntry>
}

@Dao
interface ReviewDao {
    @Query("SELECT * FROM daily_reviews ORDER BY date DESC")
    fun observeAll(): Flow<List<DailyReview>>

    @Query("SELECT * FROM daily_reviews WHERE date = :date")
    suspend fun get(date: String): DailyReview?

    @Upsert
    suspend fun upsert(review: DailyReview)

    @Query("SELECT * FROM daily_reviews ORDER BY date")
    suspend fun all(): List<DailyReview>
}

@Dao
interface PracticeDao {
    @Query("SELECT * FROM practices ORDER BY id")
    fun observeAll(): Flow<List<Practice>>

    @Insert
    suspend fun insert(practice: Practice): Long

    @Update
    suspend fun update(practice: Practice)

    @Delete
    suspend fun delete(practice: Practice)

    @Query("SELECT * FROM practices ORDER BY id")
    suspend fun all(): List<Practice>

    @Query("SELECT * FROM practice_logs ORDER BY date, createdAt")
    fun observeLogs(): Flow<List<PracticeLog>>

    @Insert
    suspend fun insertLog(log: PracticeLog)

    @Query(
        "DELETE FROM practice_logs WHERE id = (SELECT id FROM practice_logs " +
            "WHERE practiceId = :practiceId AND date = :date ORDER BY createdAt DESC LIMIT 1)",
    )
    suspend fun deleteLastLog(practiceId: Long, date: String)

    @Query("SELECT * FROM practice_logs ORDER BY date, createdAt")
    suspend fun allLogs(): List<PracticeLog>

    @Query("SELECT * FROM automaticity_checks ORDER BY date")
    fun observeChecks(): Flow<List<AutomaticityCheck>>

    @Insert
    suspend fun insertCheck(check: AutomaticityCheck)

    @Query("SELECT * FROM automaticity_checks ORDER BY date")
    suspend fun allChecks(): List<AutomaticityCheck>
}

@Dao
interface FireDao {
    @Query("SELECT * FROM fire_entries ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<FireEntry>>

    @Upsert
    suspend fun upsert(entry: FireEntry)

    @Delete
    suspend fun delete(entry: FireEntry)

    @Query("SELECT * FROM fire_entries ORDER BY createdAt")
    suspend fun all(): List<FireEntry>
}

@Dao
interface WindDao {
    @Query("SELECT * FROM wind_entries ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<WindEntry>>

    @Upsert
    suspend fun upsert(entry: WindEntry)

    @Delete
    suspend fun delete(entry: WindEntry)

    @Query("SELECT * FROM wind_entries ORDER BY createdAt")
    suspend fun all(): List<WindEntry>
}
