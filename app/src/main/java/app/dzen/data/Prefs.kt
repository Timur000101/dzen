package app.dzen.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class Settings(
    val remindersEnabled: Boolean = true,
    val morningHour: Int = 8,
    val morningMinute: Int = 0,
    val eveningHour: Int = 21,
    val eveningMinute: Int = 30,
    /** Кольцо Пустоты: «Я — тот, кто …». */
    val identity: String = "",
)

/** Запущенный таймер практики. Время старта хранится, поэтому таймер переживает закрытие приложения. */
data class TimerState(val practiceId: Long, val startedAt: Long)

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("dzen", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    private val _timer = MutableStateFlow(readTimer())
    val timer: StateFlow<TimerState?> = _timer.asStateFlow()

    fun updateSettings(transform: (Settings) -> Settings) {
        val s = transform(_settings.value)
        sp.edit()
            .putBoolean(K_REMINDERS, s.remindersEnabled)
            .putInt(K_MORNING_H, s.morningHour)
            .putInt(K_MORNING_M, s.morningMinute)
            .putInt(K_EVENING_H, s.eveningHour)
            .putInt(K_EVENING_M, s.eveningMinute)
            .putString(K_IDENTITY, s.identity)
            .apply()
        _settings.value = s
    }

    fun startTimer(practiceId: Long, now: Long = System.currentTimeMillis()) {
        sp.edit().putLong(K_TIMER_PRACTICE, practiceId).putLong(K_TIMER_START, now).apply()
        _timer.value = TimerState(practiceId, now)
    }

    /** Останавливает таймер и возвращает его состояние (или null, если таймер не шёл). */
    fun stopTimer(): TimerState? {
        val current = _timer.value
        sp.edit().remove(K_TIMER_PRACTICE).remove(K_TIMER_START).apply()
        _timer.value = null
        return current
    }

    private fun readSettings(): Settings {
        val d = Settings()
        return Settings(
            remindersEnabled = sp.getBoolean(K_REMINDERS, d.remindersEnabled),
            morningHour = sp.getInt(K_MORNING_H, d.morningHour),
            morningMinute = sp.getInt(K_MORNING_M, d.morningMinute),
            eveningHour = sp.getInt(K_EVENING_H, d.eveningHour),
            eveningMinute = sp.getInt(K_EVENING_M, d.eveningMinute),
            identity = sp.getString(K_IDENTITY, d.identity).orEmpty(),
        )
    }

    private fun readTimer(): TimerState? {
        if (!sp.contains(K_TIMER_PRACTICE)) return null
        return TimerState(sp.getLong(K_TIMER_PRACTICE, -1), sp.getLong(K_TIMER_START, 0))
    }

    private companion object {
        const val K_REMINDERS = "reminders_enabled"
        const val K_MORNING_H = "morning_h"
        const val K_MORNING_M = "morning_m"
        const val K_EVENING_H = "evening_h"
        const val K_EVENING_M = "evening_m"
        const val K_IDENTITY = "identity"
        const val K_TIMER_PRACTICE = "timer_practice"
        const val K_TIMER_START = "timer_start"
    }
}
