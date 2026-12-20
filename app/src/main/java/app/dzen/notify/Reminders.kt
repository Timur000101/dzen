package app.dzen.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.dzen.container
import app.dzen.domain.Discipline
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId

object ReminderScheduler {
    const val ACTION_MORNING = "app.dzen.action.MORNING"
    const val ACTION_EVENING = "app.dzen.action.EVENING"

    fun scheduleAll(context: Context) {
        val s = context.container.prefs.settings.value
        if (!s.remindersEnabled) {
            cancel(context, ACTION_MORNING)
            cancel(context, ACTION_EVENING)
            return
        }
        schedule(context, ACTION_MORNING, s.morningHour, s.morningMinute)
        schedule(context, ACTION_EVENING, s.eveningHour, s.eveningMinute)
    }

    /** Неточный будильник: не требует разрешения на точные будильники, допустим сдвиг на несколько минут. */
    private fun schedule(context: Context, action: String, hour: Int, minute: Int) {
        val now = LocalDateTime.now()
        var next = LocalDateTime.of(now.toLocalDate(), LocalTime.of(hour, minute))
        if (!next.isAfter(now.plusSeconds(30))) next = next.plusDays(1)
        val at = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val am = context.getSystemService(AlarmManager::class.java)
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(context, action))
    }

    private fun cancel(context: Context, action: String) {
        context.getSystemService(AlarmManager::class.java).cancel(pending(context, action))
    }

    private fun pending(context: Context, action: String): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            action.hashCode(),
            Intent(context, ReminderReceiver::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ReminderScheduler.ACTION_MORNING -> morning(app)
                    ReminderScheduler.ACTION_EVENING -> evening(app)
                }
            } finally {
                ReminderScheduler.scheduleAll(app)
                pending.finish()
            }
        }
    }

    private suspend fun morning(context: Context) {
        val snap = context.container.repo.snapshot()
        val today = LocalDate.now()
        val review = snap.reviews.firstOrNull { it.date == today.toString() }
        if (review != null && review.intention.isNotBlank()) return
        val stats = snap.practices.filter { !it.archived }.map { Discipline.practiceStats(it, snap.logs, today) }
        val missed = stats.filter { it.missedYesterday }
        val text = when {
            missed.isNotEmpty() -> {
                val floors = missed.joinToString { "${it.practice.name} — ${it.practice.floorMinutes} мин" }
                "Вчера пол не выполнен — это нормально. Один пропуск почти не влияет на формирование привычки; важно вернуться. Сегодня только минимум: $floors."
            }
            stats.isNotEmpty() -> {
                val floors = stats.joinToString { "${it.practice.name} — ${it.practice.floorMinutes} мин" }
                "Что ты собираешься сделать сегодня? Пол на худший день: $floors."
            }
            else -> "Что ты собираешься сделать сегодня? Запиши намерение — вечером сравним с фактом."
        }
        Notifications.show(context, 1, "Земля: намерение дня", text)
    }

    private suspend fun evening(context: Context) {
        val snap = context.container.repo.snapshot()
        val today = LocalDate.now()
        val tracked = Discipline.trackedDates(snap.reviews, snap.hours, snap.logs)
        val review = snap.reviews.firstOrNull { it.date == today.toString() }
        if (review?.reviewedAt == null) {
            val text = if (Discipline.windRelapse(today, tracked)) {
                "Учёт затих после хорошего периода — так обычно и бывает. Срыв — не рецидив: сделай сегодня хотя бы короткий разбор."
            } else {
                "Две минуты: план и факт в минутах и одна строка — что конкретно помешало или помогло."
            }
            Notifications.show(context, 2, "Земля: вечерний разбор", text)
        }
        val month = YearMonth.from(today).toString()
        val windDone = snap.wind.any { it.month == month }
        if (!windDone && today.dayOfMonth in setOf(1, 8, 15, 22)) {
            Notifications.show(
                context,
                3,
                "Ветер: ритуал месяца",
                "Найди того, кто на 1–2 шага впереди в твоём деле, разбери один его приём и попроси обратную связь о работе.",
            )
        }
    }
}

/** Будильники сбрасываются при перезагрузке, обновлении приложения и смене времени — восстанавливаем. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.scheduleAll(context.applicationContext)
    }
}
