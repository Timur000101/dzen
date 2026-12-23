package app.dzen

import android.app.Application
import android.content.Context
import app.dzen.data.DzenDatabase
import app.dzen.data.Prefs
import app.dzen.data.Repository
import app.dzen.focus.FocusTimer
import app.dzen.notify.Notifications
import app.dzen.notify.ReminderScheduler

class AppContainer(context: Context) {
    val db: DzenDatabase = DzenDatabase.build(context)
    val repo = Repository(db)
    val prefs = Prefs(context)
    val focusTimer = FocusTimer(context, prefs, repo.dao)
}

class DzenApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        Notifications.createChannels(this)
        ReminderScheduler.scheduleAll(this)
    }
}

val Context.container: AppContainer
    get() = (applicationContext as DzenApp).container
