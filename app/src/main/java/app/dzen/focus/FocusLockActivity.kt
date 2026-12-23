package app.dzen.focus

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.dzen.MainActivity
import app.dzen.container
import app.dzen.nightWindow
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
            DzenTheme {
                FocusLockScreen(
                    app = blockedApp,
                    timer = timer,
                    onReturn = {
                        startActivity(MainActivity.focusIntent(this))
                        finish()
                    },
                    onStop = { container.focusTimer.finish(save = true) },
                    onOver = ::finish,
                )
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
