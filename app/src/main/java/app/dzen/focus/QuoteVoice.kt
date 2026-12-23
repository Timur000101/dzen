package app.dzen.focus

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.SystemClock
import androidx.annotation.RawRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Голос фразы. Пока [done] ложно, закончить фокус нельзя, поэтому любой сбой звука — файл не открылся,
 * ошибка плеера, запись замерла — тоже завершает её: экран не должен запереть человека в сессии.
 */
class QuoteVoice(context: Context, @RawRes voice: Int) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    /** Музыка на время фразы замолкает и потом продолжается сама. */
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT).setAudioAttributes(attributes).build()
    private val player: MediaPlayer? = runCatching { MediaPlayer.create(context, voice, attributes, audio.generateAudioSessionId()) }.getOrNull()

    val duration: Int = player?.duration?.coerceAtLeast(1) ?: 1

    var done by mutableStateOf(player == null)
        private set

    private var playing = false
    private var lastPosition = 0
    private var movedAt = 0L

    init {
        player?.setOnCompletionListener { finish() }
        player?.setOnErrorListener { _, _, _ ->
            finish()
            true
        }
    }

    fun play() {
        if (done || playing) return
        audio.requestAudioFocus(focus)
        movedAt = SystemClock.elapsedRealtime()
        playing = true
        player?.start()
    }

    /** Ушли с экрана: фраза ждёт, а не договаривает в пустоту. */
    fun pause() {
        if (!playing) return
        playing = false
        player?.pause()
        audio.abandonAudioFocusRequest(focus)
    }

    /** Сколько прозвучало, мс. Заодно замечает, что запись замерла. */
    fun position(): Int {
        if (done || player == null) return duration
        val position = player.currentPosition
        val now = SystemClock.elapsedRealtime()
        if (position != lastPosition) {
            lastPosition = position
            movedAt = now
        } else if (playing && now - movedAt > STALLED_MS) {
            finish()
        }
        return position
    }

    fun release() {
        pause()
        player?.release()
    }

    private fun finish() {
        done = true
        playing = false
        audio.abandonAudioFocusRequest(focus)
    }

    private companion object {
        const val STALLED_MS = 3_000L
    }
}
