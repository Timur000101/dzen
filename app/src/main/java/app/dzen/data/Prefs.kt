package app.dzen.data

import android.content.Context
import app.dzen.domain.Cycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class Settings(
    val remindersEnabled: Boolean = true,
    /** Вечерний сброс (привычка 8). Утреннего напоминания нет намеренно — первый час без телефона. */
    val eveningHour: Int = 21,
    val eveningMinute: Int = 30,
    /** Еженедельный обзор (привычка 7): «в одно и то же время». 1 = понедельник … 7 = воскресенье. */
    val weeklyDay: Int = 7,
    val weeklyHour: Int = 18,
    val weeklyMinute: Int = 0,
    val breakReminders: Boolean = true,
    /** Закрывать другие приложения в рабочих сессиях. Выключено, пока не выдан доступ к спецвозможностям. */
    val focusLock: Boolean = false,
    /** Пакеты, которые открываются и во время фокуса. */
    val focusAllowed: Set<String> = emptySet(),
    /** Не гасить экран в рабочих сессиях, пока открыт «Дзен». */
    val keepScreenOn: Boolean = true,
)

/** Запущенный таймер. Хранится в настройках, поэтому переживает закрытие приложения. */
data class TimerState(
    val kind: SessionKind,
    val task: String,
    val plannedMinutes: Int,
    val startedAt: Long,
) {
    val endsAt: Long get() = startedAt + plannedMinutes * 60_000L
}

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("dzen-habits", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    private val _timer = MutableStateFlow(readTimer())
    val timer: StateFlow<TimerState?> = _timer.asStateFlow()

    fun updateSettings(transform: (Settings) -> Settings) {
        val s = transform(_settings.value)
        sp.edit()
            .putBoolean("reminders", s.remindersEnabled)
            .putInt("evening_h", s.eveningHour)
            .putInt("evening_m", s.eveningMinute)
            .putInt("weekly_day", s.weeklyDay)
            .putInt("weekly_h", s.weeklyHour)
            .putInt("weekly_m", s.weeklyMinute)
            .putBoolean("break_reminders", s.breakReminders)
            .putBoolean("focus_lock", s.focusLock)
            .putStringSet("focus_allowed", s.focusAllowed)
            .putBoolean("keep_screen_on", s.keepScreenOn)
            .apply()
        _settings.value = s
    }

    fun startTimer(state: TimerState) {
        sp.edit()
            .putString("timer_kind", state.kind.name)
            .putString("timer_task", state.task)
            .putInt("timer_planned", state.plannedMinutes)
            .putLong("timer_start", state.startedAt)
            .apply()
        _timer.value = state
    }

    fun clearTimer(): TimerState? {
        val current = _timer.value
        sp.edit().remove("timer_kind").remove("timer_task").remove("timer_planned").remove("timer_start").apply()
        _timer.value = null
        return current
    }

    /** Номер фразы для выхода из фокуса. Помнит круг и между запусками, поэтому фразы не повторяются подряд. */
    fun nextQuote(count: Int): Int {
        val seen = sp.getString("quotes_seen", null).orEmpty().split(',').mapNotNull { it.toIntOrNull() }
        val next = Cycle.nextQuote(seen, count)
        sp.edit().putString("quotes_seen", next.joinToString(",")).apply()
        return next.last()
    }

    private fun readSettings(): Settings {
        val d = Settings()
        return Settings(
            remindersEnabled = sp.getBoolean("reminders", d.remindersEnabled),
            eveningHour = sp.getInt("evening_h", d.eveningHour),
            eveningMinute = sp.getInt("evening_m", d.eveningMinute),
            weeklyDay = sp.getInt("weekly_day", d.weeklyDay),
            weeklyHour = sp.getInt("weekly_h", d.weeklyHour),
            weeklyMinute = sp.getInt("weekly_m", d.weeklyMinute),
            breakReminders = sp.getBoolean("break_reminders", d.breakReminders),
            focusLock = sp.getBoolean("focus_lock", d.focusLock),
            // Копия: набор, который вернули SharedPreferences, менять и хранить нельзя.
            focusAllowed = sp.getStringSet("focus_allowed", null)?.toSet() ?: d.focusAllowed,
            keepScreenOn = sp.getBoolean("keep_screen_on", d.keepScreenOn),
        )
    }

    private fun readTimer(): TimerState? {
        val kind = sp.getString("timer_kind", null) ?: return null
        return TimerState(
            kind = runCatching { SessionKind.valueOf(kind) }.getOrDefault(SessionKind.FOCUS),
            task = sp.getString("timer_task", "").orEmpty(),
            plannedMinutes = sp.getInt("timer_planned", SessionKind.FOCUS.defaultMinutes),
            startedAt = sp.getLong("timer_start", System.currentTimeMillis()),
        )
    }
}
