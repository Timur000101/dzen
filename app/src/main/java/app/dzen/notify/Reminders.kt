package app.dzen.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import app.dzen.container
import app.dzen.data.DayLog
import app.dzen.domain.Cycle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/**
 * Утреннего напоминания нет намеренно: привычка 1 — первые 30 минут дня без телефона.
 */
object ReminderScheduler {
    const val ACTION_EVENING = "app.dzen.action.EVENING"
    const val ACTION_WEEKLY = "app.dzen.action.WEEKLY"
    const val ACTION_BREAK = "app.dzen.action.BREAK"
    const val ACTION_TIMER = "app.dzen.action.TIMER"

    fun scheduleAll(context: Context) {
        val s = context.container.prefs.settings.value
        if (s.remindersEnabled) {
            scheduleDaily(context, ACTION_EVENING, s.eveningHour, s.eveningMinute)
            scheduleWeekly(context, s.weeklyDay, s.weeklyHour, s.weeklyMinute)
        } else {
            cancel(context, ACTION_EVENING, 0)
            cancel(context, ACTION_WEEKLY, 0)
        }
    }

    /** Перерывы на сегодня и завтра (привычка 5). slot: 0..3 = (сегодня|завтра) × (перерыв 1|2). */
    fun scheduleBreaks(context: Context, today: LocalDate, todayBreaks: List<String>, tomorrowBreaks: List<String>) {
        val enabled = context.container.prefs.settings.value.let { it.remindersEnabled && it.breakReminders }
        val now = LocalDateTime.now()
        listOf(today to todayBreaks, today.plusDays(1) to tomorrowBreaks).forEachIndexed { dayIdx, (date, times) ->
            (0..1).forEach { i ->
                val slot = dayIdx * 2 + i
                val time = times.getOrNull(i)?.let { runCatching { LocalTime.parse(it) }.getOrNull() }
                val at = time?.let { LocalDateTime.of(date, it) }
                if (enabled && at != null && at.isAfter(now)) {
                    setInexact(context, at.toMillis(), pending(context, ACTION_BREAK, slot))
                } else {
                    cancel(context, ACTION_BREAK, slot)
                }
            }
        }
    }

    /** Сигнал окончания таймера — точный, если система позволяет. */
    fun scheduleTimer(context: Context, endsAt: Long) {
        val am = context.getSystemService(AlarmManager::class.java)
        val pi = pending(context, ACTION_TIMER, 0)
        val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        if (exactAllowed) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endsAt, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endsAt, pi)
        }
    }

    fun cancelTimer(context: Context) = cancel(context, ACTION_TIMER, 0)

    private fun scheduleDaily(context: Context, action: String, hour: Int, minute: Int) {
        val now = LocalDateTime.now()
        var next = LocalDateTime.of(now.toLocalDate(), LocalTime.of(hour, minute))
        if (!next.isAfter(now.plusSeconds(30))) next = next.plusDays(1)
        setInexact(context, next.toMillis(), pending(context, action, 0))
    }

    private fun scheduleWeekly(context: Context, day: Int, hour: Int, minute: Int) {
        val now = LocalDateTime.now()
        val dow = DayOfWeek.of(day.coerceIn(1, 7))
        var next = LocalDateTime.of(now.toLocalDate().with(TemporalAdjusters.nextOrSame(dow)), LocalTime.of(hour, minute))
        if (!next.isAfter(now.plusSeconds(30))) next = next.plusWeeks(1)
        setInexact(context, next.toMillis(), pending(context, ACTION_WEEKLY, 0))
    }

    private fun setInexact(context: Context, at: Long, pi: PendingIntent) {
        context.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
    }

    private fun cancel(context: Context, action: String, slot: Int) {
        context.getSystemService(AlarmManager::class.java).cancel(pending(context, action, slot))
    }

    private fun pending(context: Context, action: String, slot: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            action.hashCode() + slot,
            Intent(context, ReminderReceiver::class.java).setAction(action).putExtra("slot", slot),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun LocalDateTime.toMillis() = atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                handle(app, intent)
            } finally {
                ReminderScheduler.scheduleAll(app)
                pending.finish()
            }
        }
    }

    private suspend fun handle(context: Context, intent: Intent) {
        val dao = context.container.repo.dao
        val today = LocalDate.now()
        when (intent.action) {
            ReminderScheduler.ACTION_EVENING -> {
                val day = dao.day(today.toString())
                val tomorrow = today.plusDays(1).toString()
                val steps = Cycle.resetSteps(day ?: DayLog(today.toString()), dao.day(tomorrow) ?: DayLog(tomorrow))
                if (steps < Cycle.RESET_STEPS) {
                    Notifications.show(
                        context,
                        Notifications.ID_EVENING,
                        "Вечерний сброс — 15 минут",
                        "Убрать поверхности и собрать вещи, выписать всё из головы, не решая, записать три дела на завтра и выключить экраны. Утро определяется вечером.",
                    )
                }
            }
            ReminderScheduler.ACTION_WEEKLY -> {
                val week = Cycle.weekStart(today).toString()
                if (dao.weeklyFor(week) == null) {
                    Notifications.show(
                        context,
                        Notifications.ID_WEEKLY,
                        "Еженедельный обзор",
                        "20–30 минут: что сработало, что не сработало, что скорректирую. И один вопрос честности — в тишине.",
                    )
                }
            }
            ReminderScheduler.ACTION_BREAK -> Notifications.show(
                context,
                Notifications.ID_BREAK,
                "Перерыв 20 минут",
                "Как встреча, которую нельзя отменить. Прогулка, окно, тишина — не лента.",
            )
            ReminderScheduler.ACTION_TIMER -> {
                val timer = context.container.prefs.timer.value
                Notifications.cancel(context, Notifications.ID_RUNNING)
                if (timer != null) {
                    Notifications.show(
                        context,
                        Notifications.ID_TIMER,
                        "${timer.kind.title}: ${timer.plannedMinutes} мин прошли",
                        "Открой приложение, чтобы записать сессию.",
                        Notifications.CHANNEL_TIMER,
                    )
                }
            }
        }
    }
}

/** Будильники сбрасываются при перезагрузке, обновлении и смене времени — восстанавливаем. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        ReminderScheduler.scheduleAll(app)
        app.container.prefs.timer.value?.let {
            ReminderScheduler.scheduleTimer(app, it.endsAt)
            Notifications.showRunning(app, it)
        }
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = app.container.repo.dao
                val today = LocalDate.now()
                val d0 = dao.day(today.toString())
                val d1 = dao.day(today.plusDays(1).toString())
                ReminderScheduler.scheduleBreaks(
                    app,
                    today,
                    listOf(d0?.break1.orEmpty(), d0?.break2.orEmpty()),
                    listOf(d1?.break1.orEmpty(), d1?.break2.orEmpty()),
                )
            } finally {
                pending.finish()
            }
        }
    }
}
