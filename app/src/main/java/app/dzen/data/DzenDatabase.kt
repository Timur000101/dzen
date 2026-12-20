package app.dzen.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        DayLog::class,
        Habit::class,
        HabitCheck::class,
        AutomaticityCheck::class,
        Session::class,
        EnvChange::class,
        StopItem::class,
        Rule::class,
        PrivateGoal::class,
        WeeklyReview::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class DzenDatabase : RoomDatabase() {
    abstract fun dao(): DzenDao

    companion object {
        fun build(context: Context): DzenDatabase =
            Room.databaseBuilder(context, DzenDatabase::class.java, "dzen-habits.db").build()
    }
}
