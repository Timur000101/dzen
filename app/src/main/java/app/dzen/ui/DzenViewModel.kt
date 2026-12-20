package app.dzen.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.dzen.container
import app.dzen.data.AutomaticityCheck
import app.dzen.data.DailyReview
import app.dzen.data.FireEntry
import app.dzen.data.Practice
import app.dzen.data.Settings
import app.dzen.data.TimeCategory
import app.dzen.data.TimerState
import app.dzen.data.WindEntry
import app.dzen.domain.Diagnosis
import app.dzen.domain.Discipline
import app.dzen.domain.LongTerm
import app.dzen.domain.PracticeStats
import app.dzen.notify.ReminderScheduler
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Поля вечернего разбора в виде строк — так их удобно держать в rememberSaveable. */
data class ReviewForm(
    val intention: String,
    val planned: String,
    val actualText: String,
    val actual: String,
    val gap: String,
    val loggedMinutes: Int,
)

class DzenViewModel(app: Application) : AndroidViewModel(app) {
    private val container = app.container
    private val repo = container.repo
    private val prefs = container.prefs

    val today: StateFlow<LocalDate> = flow {
        while (true) {
            emit(LocalDate.now())
            delay(30_000)
        }
    }.distinctUntilChanged().stateIn(viewModelScope, SharingStarted.Eagerly, LocalDate.now())

    val practices = repo.practices.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val logs = repo.logs.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val reviews = repo.reviews.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val hours = repo.hours.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val fire = repo.fire.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val wind = repo.wind.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val checks = repo.checks.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val settings: StateFlow<Settings> = prefs.settings
    val timer: StateFlow<TimerState?> = prefs.timer

    /** Статистика по всем практикам, включая архивные. */
    val allStats: StateFlow<List<PracticeStats>> = combine(practices, logs, today) { p, l, t ->
        p.map { Discipline.practiceStats(it, l, t) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Статистика только по активным практикам. */
    val stats: StateFlow<List<PracticeStats>> = combine(allStats, practices) { s, _ ->
        s.filter { !it.practice.archived }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val tracked = combine(reviews, hours, logs) { r, h, l ->
        Discipline.trackedDates(r, h, l)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val diagnosis: StateFlow<Diagnosis?> = combine(today, stats, tracked, fire, wind) { t, s, tr, f, w ->
        Discipline.diagnose(t, s, tr, f, w)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val windRelapse: StateFlow<Boolean> = combine(today, tracked) { t, tr ->
        Discipline.windRelapse(t, tr)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val longTerm: StateFlow<LongTerm?> = combine(allStats, logs, reviews, fire, wind) { s, l, r, f, w ->
        Discipline.longTerm(s, l, r, f, w, LocalDate.now())
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // --- Земля ---

    fun setHour(date: LocalDate, hour: Int, category: TimeCategory?) = viewModelScope.launch {
        repo.setHour(date, hour, category)
    }

    fun saveIntention(intention: String, plannedMinutes: Int) = viewModelScope.launch {
        repo.saveIntention(today.value, intention.trim(), plannedMinutes)
    }

    suspend fun loadReviewForm(date: LocalDate): ReviewForm {
        val r = repo.review(date)
        val logged = repo.snapshot().logs.filter { it.date == date.toString() }.sumOf { it.minutes }
        return ReviewForm(
            intention = r?.intention.orEmpty(),
            planned = r?.plannedMinutes?.takeIf { it > 0 }?.toString().orEmpty(),
            actualText = r?.actualText.orEmpty(),
            actual = when {
                r?.reviewedAt != null -> r.actualMinutes.toString()
                logged > 0 -> logged.toString()
                else -> ""
            },
            gap = r?.gap.orEmpty(),
            loggedMinutes = logged,
        )
    }

    fun saveReview(date: LocalDate, form: ReviewForm) = viewModelScope.launch {
        repo.saveReview(
            DailyReview(
                date = date.toString(),
                intention = form.intention.trim(),
                plannedMinutes = form.planned.toIntOrNull() ?: 0,
                actualText = form.actualText.trim(),
                actualMinutes = form.actual.toIntOrNull() ?: 0,
                gap = form.gap.trim(),
                reviewedAt = System.currentTimeMillis(),
            ),
        )
    }

    // --- Вода ---

    fun addPractice(name: String, floor: Int, anchor: String) = viewModelScope.launch {
        repo.addPractice(name.trim(), floor, anchor.trim(), today.value)
    }

    fun updatePractice(p: Practice) = viewModelScope.launch { repo.updatePractice(p) }

    fun deletePractice(p: Practice) = viewModelScope.launch {
        if (timer.value?.practiceId == p.id) prefs.stopTimer()
        repo.deletePractice(p)
    }

    fun addMinutes(practiceId: Long, date: LocalDate, minutes: Int) = viewModelScope.launch {
        repo.addMinutes(practiceId, date, minutes)
    }

    fun undoLast(practiceId: Long) = viewModelScope.launch {
        repo.undoLastLog(practiceId, today.value)
    }

    fun startTimer(practiceId: Long) {
        if (timer.value == null) prefs.startTimer(practiceId)
    }

    /** Останавливает таймер и записывает минуты в день старта. Возвращает число записанных минут. */
    fun stopTimer(): Int {
        val t = prefs.stopTimer() ?: return 0
        val elapsed = System.currentTimeMillis() - t.startedAt
        val minutes = ((elapsed + 30_000) / 60_000).toInt()
        if (minutes > 0) {
            val day = Instant.ofEpochMilli(t.startedAt).atZone(ZoneId.systemDefault()).toLocalDate()
            addMinutes(t.practiceId, day, minutes)
        }
        return minutes
    }

    // --- Огонь ---

    fun saveFire(entry: FireEntry) = viewModelScope.launch { repo.saveFire(entry) }

    fun setFireDone(entry: FireEntry, done: Boolean) = viewModelScope.launch {
        repo.saveFire(entry.copy(done = done))
    }

    fun deleteFire(entry: FireEntry) = viewModelScope.launch { repo.deleteFire(entry) }

    // --- Ветер / Пустота ---

    fun saveWind(entry: WindEntry) = viewModelScope.launch { repo.saveWind(entry) }

    fun deleteWind(entry: WindEntry) = viewModelScope.launch { repo.deleteWind(entry) }

    fun addCheck(practiceId: Long, answers: List<Int>) = viewModelScope.launch {
        repo.addCheck(
            AutomaticityCheck(
                practiceId = practiceId,
                date = today.value.toString(),
                a1 = answers[0], a2 = answers[1], a3 = answers[2], a4 = answers[3],
            ),
        )
    }

    fun setIdentity(text: String) = prefs.updateSettings { it.copy(identity = text.trim()) }

    // --- Настройки ---

    fun updateSettings(transform: (Settings) -> Settings) {
        prefs.updateSettings(transform)
        ReminderScheduler.scheduleAll(getApplication())
    }

    suspend fun exportJson(): String = repo.exportJson()
}
