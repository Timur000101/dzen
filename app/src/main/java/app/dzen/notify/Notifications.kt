package app.dzen.notify

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.annotation.RawRes
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.dzen.MainActivity
import app.dzen.R
import app.dzen.data.SessionKind
import app.dzen.data.TimerState

/**
 * Сигнал об окончании сессии: по звуку слышно, что закончилось, — на экран смотреть не нужно.
 * Канал свой у каждого звука, потому что после создания канала его звук уже не поменять.
 */
private enum class EndSignal(val channel: String, @RawRes val sound: Int, val title: String, val about: String) {
    WORK("timer_work_end", R.raw.timer_work_end, "Конец фокуса", "Сигнал об окончании «Однозадачности» и «Глубокой работы»"),
    REST("timer_rest_end", R.raw.timer_rest_end, "Конец отдыха", "Сигнал об окончании отдыха"),
    SILENCE("timer_silence_end", R.raw.timer_silence_end, "Конец тишины", "Сигнал об окончании тишины"),
    ;

    companion object {
        fun of(kind: SessionKind): EndSignal = when (kind) {
            SessionKind.FOCUS, SessionKind.WORK -> WORK
            SessionKind.REST -> REST
            SessionKind.SILENCE -> SILENCE
        }
    }
}

object Notifications {
    const val CHANNEL_REMINDERS = "reminders"
    const val CHANNEL_RUNNING = "timer_running"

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
        // Звук помечен как будильник: такой сигнал проходит через «Не беспокоить» и беззвучный режим
        // без особого доступа. Сам фокус часто и проходит в «Не беспокоить».
        val alarm = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        EndSignal.entries.forEach { signal ->
            nm.createNotificationChannel(
                NotificationChannel(signal.channel, signal.title, NotificationManager.IMPORTANCE_HIGH).apply {
                    description = signal.about
                    setSound(soundUri(context, signal.sound), alarm)
                },
            )
        }
        // Прежний общий канал со стандартным звуком уведомления.
        nm.deleteNotificationChannel("timer")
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

    /** Адрес по имени, а не по номеру: канал хранит его между обновлениями, а номера ресурсов меняются. */
    private fun soundUri(context: Context, @RawRes sound: Int): Uri =
        Uri.parse("android.resource://${context.packageName}/raw/${context.resources.getResourceEntryName(sound)}")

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

    /** Время вышло. [silent] — напомнить без звука, если сигнал уже звучал или опоздал. */
    fun showTimerEnd(context: Context, timer: TimerState, silent: Boolean = false) {
        if (!canPost(context)) return
        val notification = NotificationCompat.Builder(context, EndSignal.of(timer.kind).channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("${timer.kind.title}: ${timer.plannedMinutes} мин прошли")
            .setContentText("Открой приложение, чтобы записать сессию.")
            .setContentIntent(open(context, ID_TIMER, MainActivity.focusIntent(context)))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSilent(silent)
            .build()
        post(context, ID_TIMER, notification)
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
