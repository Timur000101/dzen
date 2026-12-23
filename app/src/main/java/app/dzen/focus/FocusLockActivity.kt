package app.dzen.focus

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.dzen.MainActivity
import app.dzen.container
import app.dzen.nightWindow
import app.dzen.ui.Quotes
import app.dzen.ui.screens.FocusExitScreen
import app.dzen.ui.screens.FocusLockScreen
import app.dzen.ui.theme.DzenTheme

/** Экран поверх приложения, закрытого на время фокуса. Когда он закрывается, под ним снова то приложение. */
class FocusLockActivity : ComponentActivity() {
    private var blockedApp by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        nightWindow()
        readApp(intent)
        // «Назад» открыло бы закрытое приложение, поэтому ведёт на домашний экран.
        onBackPressedDispatcher.addCallback(this) {
            startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        setContent {
            val timer by container.prefs.timer.collectAsStateWithLifecycle()
            // Номер фразы, если человек решил закончить фокус.
            var exit by rememberSaveable { mutableStateOf<Int?>(null) }
            val toDzen = {
                startActivity(MainActivity.focusIntent(this))
                finish()
            }
            DzenTheme {
                val quote = exit
                if (quote == null) {
                    FocusLockScreen(
                        app = blockedApp,
                        timer = timer,
                        onReturn = toDzen,
                        onExit = { exit = container.prefs.nextQuote(Quotes.all.size) },
                        onOver = ::finish,
                    )
                } else {
                    BackHandler { exit = null }
                    FocusExitScreen(
                        quote = Quotes.all[quote],
                        timer = timer,
                        save = true,
                        onReturn = toDzen,
                        onStop = { container.focusTimer.finish(save = true) },
                        onOver = ::finish,
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readApp(intent)
    }

    private fun readApp(intent: Intent) {
        blockedApp = intent.getStringExtra(EXTRA_PACKAGE)?.let { FocusLock.label(this, it) }
    }

    companion object {
        private const val EXTRA_PACKAGE = "package"

        fun intent(context: Context, pkg: String): Intent =
            Intent(context, FocusLockActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                .putExtra(EXTRA_PACKAGE, pkg)
    }
}
