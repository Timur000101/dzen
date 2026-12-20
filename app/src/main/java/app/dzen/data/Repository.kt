package app.dzen.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Снимок всех данных — для уведомлений и экспорта. */
data class Snapshot(
    val hours: List<HourEntry>,
    val reviews: List<DailyReview>,
    val practices: List<Practice>,
    val logs: List<PracticeLog>,
    val fire: List<FireEntry>,
    val wind: List<WindEntry>,
    val checks: List<AutomaticityCheck>,
)

class Repository(private val db: DzenDatabase) {
    val hours = db.hours().observeAll()
    val reviews = db.reviews().observeAll()
    val practices = db.practices().observeAll()
    val logs = db.practices().observeLogs()
    val fire = db.fire().observeAll()
    val wind = db.wind().observeAll()
    val checks = db.practices().observeChecks()

    // --- Земля ---

    suspend fun setHour(date: LocalDate, hour: Int, category: TimeCategory?) {
        if (category == null) {
            db.hours().delete(date.toString(), hour)
        } else {
            db.hours().upsert(HourEntry(date.toString(), hour, category))
        }
    }

    suspend fun review(date: LocalDate): DailyReview? = db.reviews().get(date.toString())

    suspend fun saveIntention(date: LocalDate, intention: String, plannedMinutes: Int) {
        val existing = db.reviews().get(date.toString()) ?: DailyReview(date = date.toString())
        db.reviews().upsert(existing.copy(intention = intention, plannedMinutes = plannedMinutes))
    }

    suspend fun saveReview(review: DailyReview) = db.reviews().upsert(review)

    // --- Вода ---

    suspend fun addPractice(name: String, floorMinutes: Int, anchor: String, today: LocalDate): Long =
        db.practices().insert(
            Practice(name = name, floorMinutes = floorMinutes, anchor = anchor, createdDate = today.toString()),
        )

    suspend fun addCheck(check: AutomaticityCheck) = db.practices().insertCheck(check)

    suspend fun updatePractice(practice: Practice) = db.practices().update(practice)

    suspend fun deletePractice(practice: Practice) = db.practices().delete(practice)

    suspend fun addMinutes(practiceId: Long, date: LocalDate, minutes: Int) {
        if (minutes <= 0) return
        db.practices().insertLog(
            PracticeLog(
                practiceId = practiceId,
                date = date.toString(),
                minutes = minutes,
                createdAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun undoLastLog(practiceId: Long, date: LocalDate) =
        db.practices().deleteLastLog(practiceId, date.toString())

    // --- Огонь ---

    suspend fun saveFire(entry: FireEntry) = db.fire().upsert(entry)

    suspend fun deleteFire(entry: FireEntry) = db.fire().delete(entry)

    // --- Ветер ---

    suspend fun saveWind(entry: WindEntry) = db.wind().upsert(entry)

    suspend fun deleteWind(entry: WindEntry) = db.wind().delete(entry)

    // --- Снимок и экспорт ---

    suspend fun snapshot(): Snapshot = Snapshot(
        hours = db.hours().all(),
        reviews = db.reviews().all(),
        practices = db.practices().all(),
        logs = db.practices().allLogs(),
        fire = db.fire().all(),
        wind = db.wind().all(),
        checks = db.practices().allChecks(),
    )

    suspend fun exportJson(): String {
        val s = snapshot()
        val root = JSONObject()
        root.put("format", "dzen-export")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("practices", JSONArray(s.practices.map {
            JSONObject()
                .put("id", it.id).put("name", it.name).put("floorMinutes", it.floorMinutes)
                .put("createdDate", it.createdDate).put("anchor", it.anchor).put("archived", it.archived)
        }))
        root.put("practiceLogs", JSONArray(s.logs.map {
            JSONObject()
                .put("practiceId", it.practiceId).put("date", it.date)
                .put("minutes", it.minutes).put("createdAt", it.createdAt)
        }))
        root.put("hours", JSONArray(s.hours.map {
            JSONObject().put("date", it.date).put("hour", it.hour).put("category", it.category.name)
        }))
        root.put("reviews", JSONArray(s.reviews.map {
            JSONObject()
                .put("date", it.date).put("intention", it.intention)
                .put("plannedMinutes", it.plannedMinutes).put("actualText", it.actualText)
                .put("actualMinutes", it.actualMinutes).put("gap", it.gap)
                .put("reviewedAt", it.reviewedAt ?: JSONObject.NULL)
        }))
        root.put("fire", JSONArray(s.fire.map {
            JSONObject()
                .put("date", it.date).put("feeling", it.feeling.name).put("intensity", it.intensity)
                .put("cause", it.cause).put("weakness", it.weakness)
                .put("taskWhen", it.taskWhen).put("taskAction", it.taskAction)
                .put("approach", it.approach).put("taskDate", it.taskDate).put("done", it.done)
        }))
        root.put("wind", JSONArray(s.wind.map {
            JSONObject()
                .put("month", it.month).put("model", it.model).put("whatTheyDo", it.whatTheyDo)
                .put("gapRevealed", it.gapRevealed).put("feedback", it.feedback)
                .put("avoided", it.avoided).put("nextLevel", it.nextLevel)
        }))
        root.put("automaticityChecks", JSONArray(s.checks.map {
            JSONObject()
                .put("practiceId", it.practiceId).put("date", it.date)
                .put("a1", it.a1).put("a2", it.a2).put("a3", it.a3).put("a4", it.a4)
        }))
        return root.toString(2)
    }
}
