package app.dzen.focus

import android.content.Context
import app.dzen.data.DzenDao
import app.dzen.data.Prefs
import app.dzen.data.Session
import app.dzen.data.SessionKind
import app.dzen.data.TimerState
import app.dzen.domain.Cycle
import app.dzen.notify.EndSignalService
import app.dzen.notify.Notifications
import app.dzen.notify.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

/**
 * Начало и конец сессии. Отдельно от ViewModel, потому что закончить фокус можно и с экрана блокировки:
 * он закрывается сразу, и запись, начатая в его области, оборвалась бы.
 */
class FocusTimer(private val context: Context, private val prefs: Prefs, private val dao: DzenDao) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun start(kind: SessionKind, task: String, minutes: Int) =
        start(TimerState(kind, task.trim(), minutes.coerceIn(1, 240), System.currentTimeMillis()))

    /** ВРЕМЕННО, проверка сигнала: сессия на минуту, от которой осталось 10 секунд. */
    fun test(kind: SessionKind) = start(TimerState(kind, "", 1, System.currentTimeMillis() - 50_000))

    private fun start(state: TimerState) {
        prefs.startTimer(state)
        ReminderScheduler.scheduleTimer(context, state.endsAt)
        EndSignalService.stop()
        Notifications.cancel(context, Notifications.ID_TIMER)
        Notifications.showRunning(context, state)
    }

    fun showRunning() {
        prefs.timer.value?.let { Notifications.showRunning(context, it) }
    }

    /** [save] = записать сессию (минуты не больше плана). */
    fun finish(save: Boolean) {
        val state = prefs.clearTimer() ?: return
        ReminderScheduler.cancelTimer(context)
        Notifications.cancel(context, Notifications.ID_RUNNING)
        EndSignalService.stop()
        Notifications.cancel(context, Notifications.ID_TIMER)
        if (!save) return
        val minutes = Cycle.sessionMinutes(state.startedAt, state.plannedMinutes, System.currentTimeMillis())
        if (minutes <= 0) return
        val date = Instant.ofEpochMilli(state.startedAt).atZone(ZoneId.systemDefault()).toLocalDate()
        scope.launch {
            dao.insertSession(
                Session(
                    date = date.toString(),
                    kind = state.kind,
                    task = state.task,
                    plannedMinutes = state.plannedMinutes,
                    actualMinutes = minutes,
                    startedAt = state.startedAt,
                ),
            )
        }
    }
}
