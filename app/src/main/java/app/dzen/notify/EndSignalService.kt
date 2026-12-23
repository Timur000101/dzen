package app.dzen.notify

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.IBinder
import android.os.PowerManager
import androidx.annotation.RawRes
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import app.dzen.R
import app.dzen.container
import app.dzen.data.SessionKind
import app.dzen.data.TimerState

/**
 * Сигнал об окончании сессии: по звуку слышно, что закончилось, — на экран смотреть не нужно.
 * Идёт как будильник, поэтому слышен в «Не беспокоить» и в беззвучном режиме.
 *
 * Звук играет приложение, а не канал уведомлений: One UI в беззвучном режиме не озвучивает уведомление,
 * даже если его звук помечен как будильник. Служба нужна, потому что Android 17 молча глушит звук
 * приложения, у которого нет ни видимого экрана, ни foreground-службы.
 */
class EndSignalService : Service() {
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    /** Музыка на время сигнала становится тише. */
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK).setAudioAttributes(attributes).build()
    private val audio by lazy { getSystemService(AudioManager::class.java) }
    private var player: MediaPlayer? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val timer = container.prefs.timer.value
        // Показать уведомление служба обязана в любом случае, иначе система уронит приложение.
        ServiceCompat.startForeground(
            this,
            Notifications.ID_TIMER,
            Notifications.timerEnd(this, timer),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
        )
        running = this
        // Сессию закончили, пока служба запускалась.
        if (timer == null) finish(keepNotification = false) else play(timer.kind)
        return START_NOT_STICKY
    }

    private fun play(kind: SessionKind) {
        player?.release()
        player = runCatching { MediaPlayer.create(this, sound(kind), attributes, audio.generateAudioSessionId()) }.getOrNull()
        val p = player ?: return finish(keepNotification = true)
        p.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK)
        p.setOnCompletionListener { finish(keepNotification = true) }
        p.setOnErrorListener { _, _, _ ->
            finish(keepNotification = true)
            true
        }
        audio.requestAudioFocus(focus)
        p.start()
    }

    private fun finish(keepNotification: Boolean) {
        ServiceCompat.stopForeground(this, if (keepNotification) ServiceCompat.STOP_FOREGROUND_DETACH else ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        player?.release()
        player = null
        audio.abandonAudioFocusRequest(focus)
        if (running === this) running = null
    }

    companion object {
        /** Только с главного потока. */
        private var running: EndSignalService? = null

        fun start(context: Context, timer: TimerState) {
            try {
                ContextCompat.startForegroundService(context, Intent(context, EndSignalService::class.java))
            } catch (_: IllegalStateException) {
                // Из фона службу разрешает запустить только точный будильник. Без него остаётся уведомление.
                Notifications.showTimerEnd(context, timer)
            }
        }

        /**
         * Замолчать: человек уже вернулся к приложению. Не через stopService: если служба ещё не успела
         * показать уведомление, система сочла бы это ошибкой.
         */
        fun stop() {
            running?.finish(keepNotification = false)
        }

        @RawRes
        private fun sound(kind: SessionKind): Int = when (kind) {
            SessionKind.FOCUS, SessionKind.WORK -> R.raw.timer_work_end
            SessionKind.REST -> R.raw.timer_rest_end
            SessionKind.SILENCE -> R.raw.timer_silence_end
        }
    }
}
