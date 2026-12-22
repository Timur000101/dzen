package app.dzen.ui.theme

import android.content.res.Configuration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.dzen.R

// Вариативный шрифт: один файл, начертание задаётся осью wght.
@OptIn(ExperimentalTextApi::class)
private fun rubik(weight: Int) =
    Font(R.font.rubik, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))

val Rubik = FontFamily(rubik(300), rubik(400), rubik(500), rubik(600), rubik(700))

/** Текст. [lh] — межстрочный интервал в долях кегля, как в макете. */
fun sans(size: Number, weight: Int = 400, lh: Double = 1.35): TextStyle = TextStyle(
    fontFamily = Rubik,
    fontSize = size.toFloat().sp,
    fontWeight = FontWeight(weight),
    lineHeight = lh.em,
)

/** Заголовки и крупные числа: тот же Rubik, но плотнее — трекинг −2 %. */
fun display(size: Number, weight: Int = 600, lh: Double = 1.15): TextStyle = sans(size, weight, lh).copy(letterSpacing = (-0.02).em)

// Схема нужна только стандартным компонентам M3 (диалоги, меню, выбор времени): цвета берутся из Palette.
private val NightScheme = darkColorScheme(
    primary = Palette.violetText,
    onPrimary = Palette.bg,
    primaryContainer = Palette.plum,
    onPrimaryContainer = Color.White,
    inversePrimary = Palette.plum,
    secondary = Palette.ember,
    onSecondary = Palette.bg,
    secondaryContainer = Palette.raise,
    onSecondaryContainer = Palette.text,
    tertiary = Palette.violetText,
    onTertiary = Palette.bg,
    tertiaryContainer = Palette.plum,
    onTertiaryContainer = Color.White,
    error = Palette.red,
    onError = Palette.bg,
    errorContainer = Palette.raise,
    onErrorContainer = Palette.red,
    background = Palette.bg,
    onBackground = Palette.text,
    surface = Palette.bg,
    onSurface = Palette.text,
    surfaceVariant = Palette.raise,
    onSurfaceVariant = Palette.muted,
    surfaceTint = Color.Transparent,
    inverseSurface = Palette.text,
    inverseOnSurface = Palette.bg,
    outline = Palette.ring,
    outlineVariant = Palette.line,
    scrim = Color.Black,
    surfaceBright = Palette.raise,
    surfaceDim = Palette.bg,
    surfaceContainerLowest = Palette.bg,
    surfaceContainerLow = Palette.sheet,
    surfaceContainer = Palette.card,
    surfaceContainerHigh = Palette.well,
    surfaceContainerHighest = Palette.raise,
)

private val NightTypography = Typography().run {
    fun TextStyle.rubik() = copy(fontFamily = Rubik)
    copy(
        displayLarge = displayLarge.rubik(),
        displayMedium = displayMedium.rubik(),
        displaySmall = displaySmall.rubik(),
        headlineLarge = headlineLarge.rubik(),
        headlineMedium = headlineMedium.rubik(),
        headlineSmall = headlineSmall.rubik(),
        titleLarge = titleLarge.rubik(),
        titleMedium = titleMedium.rubik(),
        titleSmall = titleSmall.rubik(),
        bodyLarge = bodyLarge.rubik(),
        bodyMedium = bodyMedium.rubik(),
        bodySmall = bodySmall.rubik(),
        labelLarge = labelLarge.rubik(),
        labelMedium = labelMedium.rubik(),
        labelSmall = labelSmall.rubik(),
    )
}

/** Стиль «Ночь» — единственный: приложение тёмное при любой системной теме. */
@Composable
fun DzenTheme(content: @Composable () -> Unit) {
    // Компоненты M3 (например, окно нижнего листа) красят системные панели по теме телефона.
    // У приложения светлой темы нет, поэтому сообщаем им, что сейчас всегда ночь.
    val config = LocalConfiguration.current
    val night = remember(config) {
        Configuration(config).apply { uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_YES }
    }
    CompositionLocalProvider(LocalConfiguration provides night) {
        MaterialTheme(colorScheme = NightScheme, typography = NightTypography, content = content)
    }
}
