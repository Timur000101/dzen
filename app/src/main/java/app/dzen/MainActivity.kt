package app.dzen

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import app.dzen.ui.DzenRoot
import app.dzen.ui.theme.DzenTheme

class MainActivity : ComponentActivity() {
    /** Сколько раз просили открыть «Фокус» — из шторки или с экрана блокировки. */
    private var focusRequests by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        nightWindow()
        // После пересоздания экрана система вернёт тот же intent — вкладку он уже открывал.
        if (savedInstanceState == null) readRequest(intent)
        setContent {
            DzenTheme {
                DzenRoot(focusRequests)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readRequest(intent)
    }

    private fun readRequest(intent: Intent) {
        if (intent.getBooleanExtra(EXTRA_FOCUS, false)) focusRequests++
    }

    companion object {
        private const val EXTRA_FOCUS = "focus"

        /** Открыть вкладку «Фокус» в уже запущенном приложении, не пересоздавая его. */
        fun focusIntent(context: Context): Intent =
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(EXTRA_FOCUS, true)
    }
}

/** Окно в стиле «Ночь»: содержимое под системными панелями, значки на них всегда светлые. */
fun ComponentActivity.nightWindow() {
    // Приложение тёмное при любой системной теме, поэтому значки системных панелей всегда светлые.
    enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
    )
    // Нижняя панель приложения сама рисует фон под кнопками навигации — системная подложка не нужна.
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
}
