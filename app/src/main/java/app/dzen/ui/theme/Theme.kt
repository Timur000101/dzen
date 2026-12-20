package app.dzen.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.dzen.R

/**
 * Токены дизайна «нить и бусины»: серо-зелёная бумага, синяя нить, тлеющий уголёк для таймера.
 * Имена совпадают с макетом dzen-redesign.pen, чтобы сверять экраны один к одному.
 */
@Immutable
data class DzenColors(
    val bg: Color,
    val surface: Color,
    val sunken: Color,
    val ink: Color,
    val ink2: Color,
    val line: Color,
    val lineStrong: Color,
    val thread: Color,
    val threadSoft: Color,
    val threadHi: Color,
    val ember: Color,
    val emberSoft: Color,
    val danger: Color,
    val onThread: Color,
)

val LightDzen = DzenColors(
    bg = Color(0xFFE9ECE7),
    surface = Color(0xFFF6F7F4),
    sunken = Color(0xFFDDE1DB),
    ink = Color(0xFF1B2220),
    ink2 = Color(0xFF59625E),
    line = Color(0xFFC5CBC3),
    lineStrong = Color(0xFF7E8782),
    thread = Color(0xFF2E4A7D),
    threadSoft = Color(0xFFD5DDEA),
    threadHi = Color(0xFF6A86B6),
    ember = Color(0xFF9E4017),
    emberSoft = Color(0xFFF3DCCD),
    danger = Color(0xFFA23A2A),
    onThread = Color(0xFFF6F7F4),
)

val DarkDzen = DzenColors(
    bg = Color(0xFF111513),
    surface = Color(0xFF191E1C),
    sunken = Color(0xFF0C0F0E),
    ink = Color(0xFFE3E8E3),
    ink2 = Color(0xFF9AA49F),
    line = Color(0xFF2C3431),
    lineStrong = Color(0xFF66716C),
    thread = Color(0xFF9CB2DE),
    threadSoft = Color(0xFF22304A),
    threadHi = Color(0xFFD6E1F5),
    ember = Color(0xFFF08A4B),
    emberSoft = Color(0xFF3A2419),
    danger = Color(0xFFE58A78),
    onThread = Color(0xFF111513),
)

val LocalDzenColors = staticCompositionLocalOf { LightDzen }

// Вариативные шрифты: один файл на семейство, начертание задаётся осью wght.
@OptIn(ExperimentalTextApi::class)
private fun variable(res: Int, weight: Int) =
    Font(res, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))

/** Lora — заголовки и крупные числа. */
val Serif = FontFamily(variable(R.font.lora, 400), variable(R.font.lora, 500), variable(R.font.lora, 600))

/** Golos Text — весь остальной текст. */
val Sans = FontFamily(
    variable(R.font.golos_text, 400),
    variable(R.font.golos_text, 500),
    variable(R.font.golos_text, 600),
)

/** Текст без засечек. [lh] — межстрочный интервал в долях кегля, как в макете. */
fun sans(size: Number, weight: Int = 400, lh: Double? = null): TextStyle = TextStyle(
    fontFamily = Sans,
    fontSize = size.toFloat().sp,
    fontWeight = FontWeight(weight),
    lineHeight = lh?.em ?: TextUnit.Unspecified,
)

fun serif(size: Number, weight: Int = 500, lh: Double? = null): TextStyle = TextStyle(
    fontFamily = Serif,
    fontSize = size.toFloat().sp,
    fontWeight = FontWeight(weight),
    lineHeight = lh?.em ?: TextUnit.Unspecified,
)

private fun scheme(c: DzenColors, dark: Boolean) = (if (dark) darkColorScheme() else lightColorScheme()).copy(
    primary = c.thread,
    onPrimary = c.onThread,
    primaryContainer = c.threadSoft,
    onPrimaryContainer = c.thread,
    inversePrimary = c.threadHi,
    secondary = c.ember,
    onSecondary = c.surface,
    secondaryContainer = c.emberSoft,
    onSecondaryContainer = c.ember,
    tertiary = c.thread,
    onTertiary = c.onThread,
    tertiaryContainer = c.threadSoft,
    onTertiaryContainer = c.thread,
    error = c.danger,
    onError = c.surface,
    background = c.bg,
    onBackground = c.ink,
    surface = c.bg,
    onSurface = c.ink,
    surfaceVariant = c.sunken,
    onSurfaceVariant = c.ink2,
    surfaceTint = Color.Transparent,
    inverseSurface = c.ink,
    inverseOnSurface = c.bg,
    outline = c.lineStrong,
    outlineVariant = c.line,
    scrim = Color(0xFF0B0F0D),
    surfaceBright = c.surface,
    surfaceDim = c.bg,
    surfaceContainerLowest = c.surface,
    surfaceContainerLow = c.surface,
    surfaceContainer = c.surface,
    surfaceContainerHigh = c.surface,
    surfaceContainerHighest = c.sunken,
)

private val baseType = Typography()

private val DzenTypography = Typography(
    displayLarge = baseType.displayLarge.copy(fontFamily = Serif),
    displayMedium = baseType.displayMedium.copy(fontFamily = Serif),
    displaySmall = baseType.displaySmall.copy(fontFamily = Serif),
    headlineLarge = baseType.headlineLarge.copy(fontFamily = Serif),
    headlineMedium = baseType.headlineMedium.copy(fontFamily = Serif),
    headlineSmall = baseType.headlineSmall.copy(fontFamily = Serif, fontWeight = FontWeight.Medium),
    titleLarge = baseType.titleLarge.copy(fontFamily = Sans, fontWeight = FontWeight.SemiBold),
    titleMedium = baseType.titleMedium.copy(fontFamily = Sans, fontWeight = FontWeight.SemiBold),
    titleSmall = baseType.titleSmall.copy(fontFamily = Sans, fontWeight = FontWeight.SemiBold),
    bodyLarge = baseType.bodyLarge.copy(fontFamily = Sans),
    bodyMedium = baseType.bodyMedium.copy(fontFamily = Sans),
    bodySmall = baseType.bodySmall.copy(fontFamily = Sans),
    labelLarge = baseType.labelLarge.copy(fontFamily = Sans, fontWeight = FontWeight.SemiBold),
    labelMedium = baseType.labelMedium.copy(fontFamily = Sans),
    labelSmall = baseType.labelSmall.copy(fontFamily = Sans),
)

@Composable
fun DzenTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val colors = if (dark) DarkDzen else LightDzen
    CompositionLocalProvider(LocalDzenColors provides colors) {
        MaterialTheme(
            colorScheme = scheme(colors, dark),
            typography = DzenTypography,
            content = content,
        )
    }
}
