package app.dzen.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        HourEntry::class,
        DailyReview::class,
        Practice::class,
        PracticeLog::class,
        FireEntry::class,
        WindEntry::class,
        AutomaticityCheck::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class DzenDatabase : RoomDatabase() {
    abstract fun hours(): HourDao
    abstract fun reviews(): ReviewDao
    abstract fun practices(): PracticeDao
    abstract fun fire(): FireDao
    abstract fun wind(): WindDao

    companion object {
        fun build(context: Context): DzenDatabase =
            Room.databaseBuilder(context, DzenDatabase::class.java, "dzen.db").build()
    }
}
