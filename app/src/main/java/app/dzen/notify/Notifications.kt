package app.dzen.notify

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.dzen.MainActivity
import app.dzen.R
import app.dzen.data.TimerState

object Notifications {
    const val CHANNEL_REMINDERS = "reminders"
    const val CHANNEL_RUNNING = "timer_running"
    const val CHANNEL_END = "timer_end"

    const val ID_EVENING = 1
    const val ID_WEEKLY = 2
    const val ID_BREAK = 3
    const val ID_TIMER = 4
    const val ID_RUNNING = 5

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_REMINDERS, "Напоминания", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Вечерний сброс, еженедельный обзор и запланированные перерывы"
            },
        )
        // Без звука: сигнал играет EndSignalService, иначе он звучал бы дважды.
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_END, "Конец сессии", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Фокус, отдых или тишина закончились. Сам сигнал звучит на громкости будильника"
                setSound(null, null)
            },
        )
        // Прежние каналы, у которых был свой звук: у созданного канала его уже не убрать.
        listOf("timer", "timer_work_end", "timer_rest_end", "timer_silence_end").forEach(nm::deleteNotificationChannel)
        // Отдельный тихий канал: обратный отсчёт не должен звенеть и всплывать.
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_RUNNING, "Обратный отсчёт", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Сколько осталось до конца сессии"
                setShowBadge(false)
            },
        )
    }

    fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun show(context: Context, id: Int, title: String, text: String) {
        if (!canPost(context)) return
        val intent = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open(context, id, intent))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        post(context, id, notification)
    }

    /** Время вышло. [timer] = null, если сессию успели закончить: такое уведомление сразу убирается. */
    fun timerEnd(context: Context, timer: TimerState?): Notification =
        NotificationCompat.Builder(context, CHANNEL_END)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(timer?.let { "${it.kind.title}: ${it.plannedMinutes} мин прошли" } ?: "Сессия закончена")
            .setContentText("Открой приложение, чтобы записать сессию.")
            .setContentIntent(open(context, ID_TIMER, MainActivity.focusIntent(context)))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            // Иначе система может придержать уведомление службы на несколько секунд.
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()

    /** Уведомление об окончании без звука. */
    fun showTimerEnd(context: Context, timer: TimerState) {
        if (canPost(context)) post(context, ID_TIMER, timerEnd(context, timer))
    }

    /**
     * Обратный отсчёт в шторке. Время тикает сама система, поэтому фоновая служба не нужна,
     * а закрытое приложение отсчёт не останавливает.
     */
    fun showRunning(context: Context, timer: TimerState) {
        val left = timer.endsAt - System.currentTimeMillis()
        if (left <= 0 || !canPost(context)) return
        val notification = NotificationCompat.Builder(context, CHANNEL_RUNNING)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(timer.kind.title)
            .setContentText(timer.task.ifBlank { "Сессия на ${timer.plannedMinutes} мин" })
            .setContentIntent(open(context, ID_RUNNING, MainActivity.focusIntent(context)))
            .setWhen(timer.endsAt)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            // Если сигнал об окончании запоздает, отсчёт не уйдёт в минус.
            .setTimeoutAfter(left)
            .build()
        post(context, ID_RUNNING, notification)
    }

    fun cancel(context: Context, id: Int) = NotificationManagerCompat.from(context).cancel(id)

    private fun open(context: Context, id: Int, intent: Intent): PendingIntent =
        PendingIntent.getActivity(context, id, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    private fun post(context: Context, id: Int, notification: Notification) {
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
            // Разрешение отозвано — молчим.
        }
    }
}
