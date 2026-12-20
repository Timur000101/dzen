package app.dzen.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Палитра «тушь и рисовая бумага» с киноварным акцентом.
private val Ink = Color(0xFF1E1C1A)
private val Paper = Color(0xFFF6F1E7)
private val Vermilion = Color(0xFFB5432F)

private val LightColors = lightColorScheme(
    primary = Color(0xFF2E2A26),
    onPrimary = Paper,
    primaryContainer = Color(0xFFE6DDCB),
    onPrimaryContainer = Ink,
    secondary = Vermilion,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF5DAD2),
    onSecondaryContainer = Color(0xFF3B0D05),
    tertiary = Color(0xFF3F6E8C),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD6E6F0),
    onTertiaryContainer = Color(0xFF0C2A3B),
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = Color(0xFFE8E0D2),
    onSurfaceVariant = Color(0xFF4D4740),
    outline = Color(0xFF8A8175),
    outlineVariant = Color(0xFFD3C9B9),
    surfaceBright = Paper,
    surfaceDim = Color(0xFFE3DBCC),
    surfaceContainerLowest = Color(0xFFFFFCF6),
    surfaceContainerLow = Color(0xFFF2ECE0),
    surfaceContainer = Color(0xFFEDE6D8),
    surfaceContainerHigh = Color(0xFFE8E0D1),
    surfaceContainerHighest = Color(0xFFE2D9C9),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFE9E1D1),
    onPrimary = Ink,
    primaryContainer = Color(0xFF3A352F),
    onPrimaryContainer = Color(0xFFF1EADC),
    secondary = Color(0xFFE58A72),
    onSecondary = Color(0xFF3B0D05),
    secondaryContainer = Color(0xFF6B2618),
    onSecondaryContainer = Color(0xFFFFDAD2),
    tertiary = Color(0xFF9CC3DC),
    onTertiary = Color(0xFF0C2A3B),
    tertiaryContainer = Color(0xFF244A60),
    onTertiaryContainer = Color(0xFFD6E6F0),
    background = Color(0xFF151413),
    onBackground = Color(0xFFEAE3D6),
    surface = Color(0xFF151413),
    onSurface = Color(0xFFEAE3D6),
    surfaceVariant = Color(0xFF39342E),
    onSurfaceVariant = Color(0xFFCFC6B8),
    outline = Color(0xFF978E81),
    outlineVariant = Color(0xFF4A443D),
    surfaceBright = Color(0xFF3A3733),
    surfaceDim = Color(0xFF151413),
    surfaceContainerLowest = Color(0xFF0F0E0D),
    surfaceContainerLow = Color(0xFF1D1B19),
    surfaceContainer = Color(0xFF211F1D),
    surfaceContainerHigh = Color(0xFF2B2926),
    surfaceContainerHighest = Color(0xFF363330),
)

@Composable
fun DzenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content,
    )
}
