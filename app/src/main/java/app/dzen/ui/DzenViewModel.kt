package app.dzen.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.dzen.container
import app.dzen.data.AutomaticityCheck
import app.dzen.data.DayLog
import app.dzen.data.EnvChange
import app.dzen.data.EnvKind
import app.dzen.data.Habit
import app.dzen.data.HabitCheck
import app.dzen.data.HabitOutcome
import app.dzen.data.PrivateGoal
import app.dzen.data.Rule
import app.dzen.data.Session
import app.dzen.data.SessionKind
import app.dzen.data.Settings
import app.dzen.data.StopItem
import app.dzen.data.StopStatus
import app.dzen.data.TimerState
import app.dzen.data.WeeklyReview
import app.dzen.domain.Cycle
import app.dzen.domain.CycleStatus
import app.dzen.domain.Records
import app.dzen.domain.WeekFacts
import app.dzen.notify.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.Instant
import java.time.ZoneId

class DzenViewModel(app: Application) : AndroidViewModel(app) {
    private val container = app.container
    private val dao = container.repo.dao
    private val prefs = container.prefs
    private val writeLock = Mutex()

    private fun <T> Flow<T>.state(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.Eagerly, initial)

    val today: StateFlow<LocalDate> = flow {
        while (true) {
            emit(LocalDate.now())
            delay(30_000)
        }
    }.distinctUntilChanged().state(LocalDate.now())

    /** null — данные ещё не загружены (чтобы поля ввода не инициализировались пустыми). */
    val days: StateFlow<List<DayLog>?> = dao.days().state(null)
    val habits: StateFlow<List<Habit>> = dao.habits().state(emptyList())
    val checks: StateFlow<List<HabitCheck>> = dao.habitChecks().state(emptyList())
    val automaticity: StateFlow<List<AutomaticityCheck>> = dao.automaticity().state(emptyList())
    val sessions: StateFlow<List<Session>> = dao.sessions().state(emptyList())
    val env: StateFlow<List<EnvChange>> = dao.envChanges().state(emptyList())
    val stops: StateFlow<List<StopItem>> = dao.stopItems().state(emptyList())
    val rules: StateFlow<List<Rule>> = dao.rules().state(emptyList())
    val goals: StateFlow<List<PrivateGoal>> = dao.goals().state(emptyList())
    val weekly: StateFlow<List<WeeklyReview>?> = dao.weekly().state(null)

    val settings: StateFlow<Settings> = prefs.settings
    val timer: StateFlow<TimerState?> = prefs.timer

    private val dayMap: StateFlow<Map<String, DayLog>?> = days.map { list -> list?.associateBy { it.date } }.state(null)

    val todayLog: StateFlow<DayLog?> = combine(dayMap, today) { m, t ->
        m?.let { it[t.toString()] ?: DayLog(t.toString()) }
    }.state(null)

    val tomorrowLog: StateFlow<DayLog?> = combine(dayMap, today) { m, t ->
        val d = t.plusDays(1).toString()
        m?.let { it[d] ?: DayLog(d) }
    }.state(null)

    val activeHabit: StateFlow<Habit?> = habits.map { Cycle.activeHabit(it) }.state(null)

    val cycle: StateFlow<CycleStatus?> = combine(activeHabit, checks, today) { h, c, t ->
        h?.let { Cycle.status(it, c, t) }
    }.state(null)

    /** Факты текущей недели для «Сегодня». */
    val weekFacts: StateFlow<WeekFacts?> = combine(
        combine(days, checks, habits) { d, c, h -> Triple(d, c, h) },
        sessions,
        env,
        today,
    ) { (d, c, h), s, e, t ->
        d?.let { Cycle.weekFacts(Cycle.weekWeave(Cycle.weekStart(t), t, it, c, h, first = null), s, e) }
    }.state(null)

    /**
     * Записи для просмотра прошлых недель и дней. null — загружено ещё не всё: пустой список привычек
     * или сессий иначе выглядел бы как «цикла не было».
     */
    val records: StateFlow<Records?> =
        combine(dao.days(), dao.habits(), dao.habitChecks(), dao.sessions(), dao.envChanges(), ::Records).state(null)

    // ---------- День ----------

    fun updateDay(date: LocalDate, transform: (DayLog) -> DayLog) {
        viewModelScope.launch {
            writeLock.withLock {
                val current = dao.day(date.toString()) ?: DayLog(date.toString())
                val updated = transform(current)
                if (updated != current) dao.upsertDay(updated)
                val breaksChanged = updated.break1 != current.break1 || updated.break2 != current.break2
                if (breaksChanged) rescheduleBreaks()
            }
        }
    }

    private suspend fun rescheduleBreaks() {
        val t = LocalDate.now()
        val d0 = dao.day(t.toString())
        val d1 = dao.day(t.plusDays(1).toString())
        withContext(Dispatchers.Default) {
            ReminderScheduler.scheduleBreaks(
                getApplication(),
                t,
                listOf(d0?.break1.orEmpty(), d0?.break2.orEmpty()),
                listOf(d1?.break1.orEmpty(), d1?.break2.orEmpty()),
            )
        }
    }

    // ---------- Цикл: одна привычка за раз ----------

    fun startHabit(name: String, anchor: String, sourceHabit: Int, cycleDays: Int = 30) {
        viewModelScope.launch {
            writeLock.withLock {
                if (Cycle.activeHabit(habits.value) != null) return@withLock
                dao.insertHabit(
                    Habit(
                        name = name.trim(),
                        anchor = anchor.trim(),
                        sourceHabit = sourceHabit,
                        startDate = LocalDate.now().toString(),
                        cycleDays = cycleDays,
                    ),
                )
            }
        }
    }

    fun toggleCheck(habit: Habit, date: LocalDate) {
        viewModelScope.launch {
            val check = HabitCheck(habit.id, date.toString())
            if (checks.value.contains(check)) dao.deleteCheck(check) else dao.upsertCheck(check)
        }
    }

    fun extendCycle(habit: Habit, days: Int = 30) {
        viewModelScope.launch { dao.upsertHabit(habit.copy(cycleDays = habit.cycleDays + days)) }
    }

    fun closeCycle(habit: Habit, outcome: HabitOutcome) {
        viewModelScope.launch {
            dao.upsertHabit(habit.copy(closedDate = LocalDate.now().toString(), outcome = outcome))
        }
    }

    fun updateHabit(habit: Habit) {
        viewModelScope.launch { dao.upsertHabit(habit) }
    }

    fun addAutomaticity(habit: Habit, answers: List<Int>) {
        viewModelScope.launch {
            dao.insertAutomaticity(
                AutomaticityCheck(
                    habitId = habit.id,
                    date = LocalDate.now().toString(),
                    a1 = answers[0],
                    a2 = answers[1],
                    a3 = answers[2],
                    a4 = answers[3],
                ),
            )
        }
    }

    // ---------- Таймер ----------

    fun startTimer(kind: SessionKind, task: String, minutes: Int) {
        val state = TimerState(kind, task.trim(), minutes.coerceIn(1, 240), System.currentTimeMillis())
        prefs.startTimer(state)
        ReminderScheduler.scheduleTimer(getApplication(), state.endsAt)
    }

    /** Завершить таймер. [save] = записать сессию (минуты не больше плана). */
    fun finishTimer(save: Boolean) {
        val state = prefs.clearTimer() ?: return
        ReminderScheduler.cancelTimer(getApplication())
        if (!save) return
        val minutes = Cycle.sessionMinutes(state.startedAt, state.plannedMinutes, System.currentTimeMillis())
        if (minutes <= 0) return
        val date = Instant.ofEpochMilli(state.startedAt).atZone(ZoneId.systemDefault()).toLocalDate()
        viewModelScope.launch {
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

    // ---------- Система: среда, правила, прекращения, тихие цели ----------

    fun addEnv(obstacle: String, change: String, kind: EnvKind) {
        viewModelScope.launch {
            dao.upsertEnv(EnvChange(date = LocalDate.now().toString(), obstacle = obstacle.trim(), change = change.trim(), kind = kind))
        }
    }

    fun deleteEnv(e: EnvChange) {
        viewModelScope.launch { dao.deleteEnv(e) }
    }

    fun addRule(text: String) {
        viewModelScope.launch { dao.upsertRule(Rule(text = text.trim(), createdDate = LocalDate.now().toString())) }
    }

    fun deleteRule(r: Rule) {
        viewModelScope.launch { dao.deleteRule(r) }
    }

    fun addStop(text: String) {
        viewModelScope.launch { dao.upsertStop(StopItem(text = text.trim(), createdDate = LocalDate.now().toString())) }
    }

    /** В работе — только один пункт списка прекращений. */
    fun activateStop(item: StopItem) {
        viewModelScope.launch {
            writeLock.withLock {
                if (stops.value.any { it.status == StopStatus.ACTIVE }) return@withLock
                dao.upsertStop(item.copy(status = StopStatus.ACTIVE))
            }
        }
    }

    fun markStopped(item: StopItem) {
        viewModelScope.launch {
            dao.upsertStop(item.copy(status = StopStatus.STOPPED, stoppedDate = LocalDate.now().toString()))
        }
    }

    fun returnStopToList(item: StopItem) {
        viewModelScope.launch { dao.upsertStop(item.copy(status = StopStatus.LIST, stoppedDate = null)) }
    }

    fun deleteStop(item: StopItem) {
        viewModelScope.launch { dao.deleteStop(item) }
    }

    fun addGoal(text: String) {
        viewModelScope.launch { dao.upsertGoal(PrivateGoal(text = text.trim(), createdDate = LocalDate.now().toString())) }
    }

    fun markGoalResult(goal: PrivateGoal, note: String) {
        viewModelScope.launch {
            dao.upsertGoal(goal.copy(resultDate = LocalDate.now().toString(), resultNote = note.trim()))
        }
    }

    fun deleteGoal(goal: PrivateGoal) {
        viewModelScope.launch { dao.deleteGoal(goal) }
    }

    // ---------- Неделя ----------

    suspend fun loadWeekly(weekStart: LocalDate): WeeklyReview? = dao.weeklyFor(weekStart.toString())

    fun saveWeekly(review: WeeklyReview) {
        viewModelScope.launch { dao.upsertWeekly(review) }
    }

    // ---------- Настройки ----------

    fun updateSettings(transform: (Settings) -> Settings) {
        prefs.updateSettings(transform)
        val app = getApplication<Application>()
        ReminderScheduler.scheduleAll(app)
        viewModelScope.launch { rescheduleBreaks() }
    }

    suspend fun exportJson(): String = container.repo.exportJson()
}
