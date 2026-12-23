package app.dzen.focus

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import app.dzen.container
import app.dzen.domain.Cycle

/**
 * Следит, какое приложение открылось, и во время рабочей сессии закрывает его экраном «Идёт фокус».
 * Своего состояния «заблокировано» нет: каждое событие сверяется с таймером, поэтому блокировка
 * снимается сама, даже если сигнал об окончании опоздал.
 */
class FocusLockService : AccessibilityService() {
    private var alwaysOpen: Set<String> = emptySet()
    private var sessionStart = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        val settings = container.prefs.settings.value
        val timer = container.prefs.timer.value ?: return
        if (!settings.focusLock || !Cycle.guardsFocus(timer, System.currentTimeMillis())) return
        // Список собирается раз за сессию: клавиатуру или будильник могли сменить между сессиями.
        if (timer.startedAt != sessionStart) {
            alwaysOpen = FocusLock.alwaysOpen(this)
            sessionStart = timer.startedAt
        }
        if (pkg in alwaysOpen || pkg in settings.focusAllowed || !FocusLock.hasIcon(this, pkg)) return
        startActivity(FocusLockActivity.intent(this, pkg))
    }

    override fun onInterrupt() = Unit
}
