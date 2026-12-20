package app.dzen

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.core.view.WindowCompat
import app.dzen.ui.DzenRoot
import app.dzen.ui.theme.DzenTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Нижняя панель приложения сама рисует фон под кнопками навигации — системная подложка не нужна.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
        setContent {
            val dark = isSystemInDarkTheme()
            // uiMode стоит в configChanges: при смене темы активити не пересоздаётся, и enableEdgeToEdge
            // не переоценивает цвет значков. Без этого в тёмной теме остаются тёмные часы и батарея.
            LaunchedEffect(dark) {
                WindowCompat.getInsetsController(window, window.decorView).run {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            DzenTheme {
                DzenRoot()
            }
        }
    }
}
