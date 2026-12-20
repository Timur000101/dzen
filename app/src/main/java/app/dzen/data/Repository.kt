package app.dzen.data

import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

class Repository(db: DzenDatabase) {
    val dao: DzenDao = db.dao()

    /** Экспорт всех данных в JSON — данные живут только на телефоне. */
    suspend fun exportJson(): String {
        val root = JSONObject()
            .put("format", "dzen-habits-export")
            .put("version", 1)
            .put("exportedAt", System.currentTimeMillis())
        root.put("days", JSONArray(dao.days().first().map {
            JSONObject()
                .put("date", it.date).put("phoneFreeMorning", it.phoneFreeMorning)
                .put("priorities", JSONArray(listOf(it.p1, it.p2, it.p3)))
                .put("prioritiesDone", JSONArray(listOf(it.p1Done, it.p2Done, it.p3Done)))
                .put("breaks", JSONArray(listOf(it.break1, it.break2)))
                .put("breaksDone", JSONArray(listOf(it.break1Done, it.break2Done)))
                .put("twoMinuteCount", it.twoMinuteCount)
                .put("resetPhysical", it.resetPhysical).put("resetDump", it.resetDump)
                .put("dumpText", it.dumpText).put("screensOff", it.screensOff)
                .put("quietApproval", it.quietApproval)
        }))
        root.put("habits", JSONArray(dao.habits().first().map {
            JSONObject()
                .put("id", it.id).put("name", it.name).put("anchor", it.anchor)
                .put("sourceHabit", it.sourceHabit).put("startDate", it.startDate)
                .put("cycleDays", it.cycleDays).put("closedDate", it.closedDate ?: JSONObject.NULL)
                .put("outcome", it.outcome?.name ?: JSONObject.NULL)
        }))
        root.put("habitChecks", JSONArray(dao.habitChecks().first().map {
            JSONObject().put("habitId", it.habitId).put("date", it.date)
        }))
        root.put("automaticity", JSONArray(dao.automaticity().first().map {
            JSONObject().put("habitId", it.habitId).put("date", it.date)
                .put("answers", JSONArray(listOf(it.a1, it.a2, it.a3, it.a4)))
        }))
        root.put("sessions", JSONArray(dao.sessions().first().map {
            JSONObject().put("date", it.date).put("kind", it.kind.name).put("task", it.task)
                .put("plannedMinutes", it.plannedMinutes).put("actualMinutes", it.actualMinutes)
                .put("startedAt", it.startedAt)
        }))
        root.put("environment", JSONArray(dao.envChanges().first().map {
            JSONObject().put("date", it.date).put("obstacle", it.obstacle)
                .put("change", it.change).put("kind", it.kind.name)
        }))
        root.put("stopList", JSONArray(dao.stopItems().first().map {
            JSONObject().put("text", it.text).put("status", it.status.name)
                .put("createdDate", it.createdDate).put("stoppedDate", it.stoppedDate ?: JSONObject.NULL)
        }))
        root.put("rules", JSONArray(dao.rules().first().map {
            JSONObject().put("text", it.text).put("createdDate", it.createdDate)
        }))
        root.put("privateGoals", JSONArray(dao.goals().first().map {
            JSONObject().put("text", it.text).put("createdDate", it.createdDate)
                .put("resultDate", it.resultDate ?: JSONObject.NULL).put("resultNote", it.resultNote)
        }))
        root.put("weeklyReviews", JSONArray(dao.weekly().first().map {
            JSONObject().put("weekStart", it.weekStart).put("worked", it.worked)
                .put("didnt", it.didnt).put("adjust", it.adjust)
                .put("honestyIndex", it.honestyIndex).put("honestyNote", it.honestyNote)
                .put("soloWalk", it.soloWalk)
        }))
        return root.toString(2)
    }
}
