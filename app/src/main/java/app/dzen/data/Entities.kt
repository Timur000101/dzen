package app.dzen.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Категории почасового журнала (кольцо Земли).
 * Разделение «Восстановление» / «Избегание» / «Разговоры о пути» взято из видео:
 * «11 часов того, что он называл отдыхом, а на деле было избеганием»
 * и «шесть разговоров о своём пути, которые не дали ничего».
 */
enum class TimeCategory(val title: String, val short: String, val hint: String, val argb: Long) {
    PRACTICE("Практика", "Пр", "Настоящая сосредоточенная работа над главным", 0xFF3F6E8C),
    DUTY("Обязательства", "Об", "Работа, учёба, дела, которые нужно сделать", 0xFF8D6E4A),
    REST("Восстановление", "Вс", "Настоящий отдых: прогулка, спорт, близкие, еда без экрана", 0xFF5F8A6A),
    AVOIDANCE("Избегание", "Из", "«Отдых», который на деле уход: лента, бесцельный скролл, откладывание", 0xFFB5432F),
    TALK("Разговоры о пути", "Рп", "Читал, планировал, обсуждал — вместо того чтобы делать", 0xFFB8892E),
    SLEEP("Сон", "Сн", "Сон", 0xFF4F4F5C),
    OTHER("Быт", "Бт", "Дорога, быт, прочее", 0xFF8C857B),
}

/** Один час дня в журнале. Ключ — (дата, час). Дата хранится как ISO-строка yyyy-MM-dd. */
@Entity(tableName = "hour_entries", primaryKeys = ["date", "hour"])
data class HourEntry(
    val date: String,
    val hour: Int,
    val category: TimeCategory,
)

/**
 * Утреннее намерение + вечерний разбор одного дня (кольцо Земли):
 * что собирался сделать, что сделал на самом деле, и разрыв между ними.
 */
@Entity(tableName = "daily_reviews")
data class DailyReview(
    @PrimaryKey val date: String,
    val intention: String = "",
    val plannedMinutes: Int = 0,
    val actualText: String = "",
    val actualMinutes: Int = 0,
    val gap: String = "",
    val reviewedAt: Long? = null,
)

/** Практика с «полом» — минимумом, ниже которого не опускаешься (кольцо Воды). */
@Entity(tableName = "practices")
data class Practice(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val floorMinutes: Int,
    val createdDate: String,
    /** Якорь-контекст: «После [чего] / где» — привычка закрепляется через связь с контекстом. */
    val anchor: String = "",
    val archived: Boolean = false,
)

/** Отметка минут практики за день. За день может быть несколько отметок — они суммируются. */
@Entity(
    tableName = "practice_logs",
    foreignKeys = [
        ForeignKey(
            entity = Practice::class,
            parentColumns = ["id"],
            childColumns = ["practiceId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("practiceId"), Index("date")],
)
data class PracticeLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val practiceId: Long,
    val date: String,
    val minutes: Int,
    val createdAt: Long,
)

enum class Feeling(val title: String) {
    IRRITATION("Раздражение"),
    ANGER("Злость"),
    ENVY("Зависть"),
    SHAME("Стыд"),
    DISAPPOINTMENT("Разочарование"),
}

/**
 * Запись журнала огня: конкретная причина эмоции → конкретная слабость →
 * задача на завтра в форме «Когда …, я …» (implementation intention).
 */
@Entity(tableName = "fire_entries")
data class FireEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val feeling: Feeling,
    val intensity: Int,
    val cause: String,
    val weakness: String,
    val taskWhen: String,
    val taskAction: String,
    val approach: String,
    val taskDate: String,
    val done: Boolean = false,
    val createdAt: Long,
)

/** Ежемесячный ритуал ветра: остаться учеником. */
@Entity(tableName = "wind_entries")
data class WindEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val month: String,
    val model: String,
    val whatTheyDo: String,
    val gapRevealed: String,
    val feedback: String,
    val avoided: String,
    val nextLevel: String,
    val createdAt: Long,
)

/**
 * Ежемесячная проверка автоматизма (SRBAI — Self-Report Behavioural Automaticity Index,
 * Gardner et al. 2012): 4 утверждения, оценка 1–7.
 */
@Entity(
    tableName = "automaticity_checks",
    foreignKeys = [
        ForeignKey(
            entity = Practice::class,
            parentColumns = ["id"],
            childColumns = ["practiceId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("practiceId")],
)
data class AutomaticityCheck(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val practiceId: Long,
    val date: String,
    val a1: Int,
    val a2: Int,
    val a3: Int,
    val a4: Int,
) {
    fun score(): Double = (a1 + a2 + a3 + a4) / 4.0
}
