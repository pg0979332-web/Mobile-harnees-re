package com.jarves.mh.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jarves.mh.ui.glass.StudioPreset
import com.jarves.mh.ui.glass.UiPrefs

val PocketOrange = Color(0xFFD97757) // Warm terracotta coral accent
val PocketBlue = Color(0xFF99B9FF)   // Mobile Harness BlueWave primary
val PocketGreen = Color(0xFF4EC9B0)  // Terminal / success accent
val PocketBackground = Color(0xFF181818)
val PocketSurface = Color(0xFF1E1E1E)
val PocketSurfaceVariant = Color(0xFF252526)
val PocketOutline = Color(0xFF333333)

private val TerminalDark = darkColorScheme(
    primary = Color(0xFFD97757),
    onPrimary = Color(0xFF1A100C),
    primaryContainer = Color(0xFF3A241C),
    onPrimaryContainer = Color(0xFFFFDFD5),
    secondary = Color(0xFFDCDCAA),
    onSecondary = Color(0xFF232316),
    secondaryContainer = Color(0xFF2D2D2D),
    onSecondaryContainer = Color(0xFFE6E6E6),
    tertiary = Color(0xFF4EC9B0),
    onTertiary = Color(0xFF0A2923),
    tertiaryContainer = Color(0xFF183630),
    onTertiaryContainer = Color(0xFF9CEFE0),
    error = Color(0xFFF48771),
    onError = Color(0xFF4F130B),
    errorContainer = Color(0xFF6B2219),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF181818),
    onBackground = Color(0xFFE6E6E6),
    surface = Color(0xFF181818),
    onSurface = Color(0xFFE6E6E6),
    surfaceVariant = Color(0xFF252526),
    onSurfaceVariant = Color(0xFF9D9D9D),
    surfaceDim = Color(0xFF121212),
    surfaceBright = Color(0xFF333333),
    surfaceContainerLowest = Color(0xFF111111),
    surfaceContainerLow = Color(0xFF1E1E1E),
    surfaceContainer = Color(0xFF242424),
    surfaceContainerHigh = Color(0xFF2B2B2C),
    surfaceContainerHighest = Color(0xFF333333),
    outline = Color(0xFF464647),
    outlineVariant = Color(0xFF2E2E2F),
)

private val TerminalLight = lightColorScheme(
    primary = Color(0xFFC96442),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF7DFD5),
    onPrimaryContainer = Color(0xFF5E2613),
    secondary = Color(0xFF5A5A5A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEBEBEB),
    onSecondaryContainer = Color(0xFF1E1E1E),
    tertiary = Color(0xFF16826E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD2EFE9),
    onTertiaryContainer = Color(0xFF0A3830),
    error = Color(0xFFC72E0F),
    onError = Color(0xFFFFFFFF),
    background = Color(0xFFFAFAFA),
    onBackground = Color(0xFF1B1B1B),
    surface = Color(0xFFFAFAFA),
    onSurface = Color(0xFF1B1B1B),
    surfaceVariant = Color(0xFFEEEEEE),
    onSurfaceVariant = Color(0xFF616161),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F3F3),
    surfaceContainer = Color(0xFFECECEC),
    surfaceContainerHigh = Color(0xFFE4E4E4),
    surfaceContainerHighest = Color(0xFFDADADA),
    outline = Color(0xFF8A8A8A),
    outlineVariant = Color(0xFFD4D4D4),
)

private val ClaudeDark = darkColorScheme(
    primary = Color(0xFFD97757),
    onPrimary = Color(0xFF1F100B),
    primaryContainer = Color(0xFF4B271B),
    onPrimaryContainer = Color(0xFFFFDFD5),
    secondary = Color(0xFFC8C3B8),
    onSecondary = Color(0xFF282620),
    secondaryContainer = Color(0xFF32312B),
    onSecondaryContainer = Color(0xFFEBE7DD),
    tertiary = Color(0xFF7FD6AC),
    onTertiary = Color(0xFF0A2E1E),
    tertiaryContainer = Color(0xFF194231),
    onTertiaryContainer = Color(0xFFBDF5DA),
    error = Color(0xFFFF897D),
    onError = Color(0xFF56130E),
    errorContainer = Color(0xFF74231C),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF141413),
    onBackground = Color(0xFFF4F1EA),
    surface = Color(0xFF141413),
    onSurface = Color(0xFFF4F1EA),
    surfaceVariant = Color(0xFF252522),
    onSurfaceVariant = Color(0xFFA8A49B),
    surfaceDim = Color(0xFF0F0F0E),
    surfaceBright = Color(0xFF343430),
    surfaceContainerLowest = Color(0xFF0E0E0D),
    surfaceContainerLow = Color(0xFF1B1B19),
    surfaceContainer = Color(0xFF232320),
    surfaceContainerHigh = Color(0xFF2B2B27),
    surfaceContainerHighest = Color(0xFF343430),
    outline = Color(0xFF494842),
    outlineVariant = Color(0xFF2F2F2B),
)

private val ClaudeLight = lightColorScheme(
    primary = Color(0xFFC96442),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF7DFD5),
    onPrimaryContainer = Color(0xFF5E2613),
    secondary = Color(0xFF5D594F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFECE7DC),
    onSecondaryContainer = Color(0xFF2A2823),
    tertiary = Color(0xFF247A53),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD5F2E3),
    onTertiaryContainer = Color(0xFF0E3E28),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    background = Color(0xFFFAF9F5),
    onBackground = Color(0xFF1B1B18),
    surface = Color(0xFFFAF9F5),
    onSurface = Color(0xFF1B1B18),
    surfaceVariant = Color(0xFFEDE9DF),
    onSurfaceVariant = Color(0xFF635F56),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF4F1E8),
    surfaceContainer = Color(0xFFEDE9DF),
    surfaceContainerHigh = Color(0xFFE4DFD3),
    surfaceContainerHighest = Color(0xFFDCD6C8),
    outline = Color(0xFF8C867A),
    outlineVariant = Color(0xFFDAD4C7),
)

private val BlueWaveDark = darkColorScheme(
    primary = Color(0xFF99B9FF),
    onPrimary = Color(0xFF002B70),
    primaryContainer = Color(0xFF24427A),
    onPrimaryContainer = Color(0xFFDAE4FF),
    secondary = Color(0xFFB8C4DC),
    onSecondary = Color(0xFF232C3E),
    secondaryContainer = Color(0xFF333B4E),
    onSecondaryContainer = Color(0xFFDCE4F7),
    tertiary = PocketGreen,
    onTertiary = Color(0xFF003822),
    tertiaryContainer = Color(0xFF134A34),
    onTertiaryContainer = Color(0xFFA9F5CF),
    error = Color(0xFFFF8980),
    onError = Color(0xFF5F1412),
    errorContainer = Color(0xFF7D221E),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF12141A),
    onBackground = Color(0xFFE4E6EE),
    surface = Color(0xFF12141A),
    onSurface = Color(0xFFE4E6EE),
    surfaceVariant = Color(0xFF1E222C),
    onSurfaceVariant = Color(0xFFAAB1C2),
    surfaceDim = Color(0xFF0E1015),
    surfaceBright = Color(0xFF2B303D),
    surfaceContainerLowest = Color(0xFF0C0E13),
    surfaceContainerLow = Color(0xFF181B23),
    surfaceContainer = Color(0xFF1E222C),
    surfaceContainerHigh = Color(0xFF262B38),
    surfaceContainerHighest = Color(0xFF2F3545),
    outline = Color(0xFF434A5E),
    outlineVariant = Color(0xFF2B303D),
)

private val BlueWaveLight = lightColorScheme(
    primary = Color(0xFF335CA8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD8E2FF),
    onPrimaryContainer = Color(0xFF001A41),
    secondary = Color(0xFF525E75),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCE2F2),
    onSecondaryContainer = Color(0xFF141C2D),
    tertiary = Color(0xFF137A4D),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC8F3DC),
    onTertiaryContainer = Color(0xFF003820),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF7F9FC),
    onBackground = Color(0xFF171A21),
    surface = Color(0xFFF7F9FC),
    onSurface = Color(0xFF171A21),
    surfaceVariant = Color(0xFFE6EBF4),
    onSurfaceVariant = Color(0xFF4B5263),
    surfaceDim = Color(0xFFDDE2EC),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF0F3F8),
    surfaceContainer = Color(0xFFE9EDF5),
    surfaceContainerHigh = Color(0xFFE1E6F0),
    surfaceContainerHighest = Color(0xFFD8DFEB),
    outline = Color(0xFF737B8E),
    outlineVariant = Color(0xFFD2D8E4),
)

private val VsCodeDark = darkColorScheme(
    primary = Color(0xFF4FC3F7),
    onPrimary = Color(0xFF00344C),
    primaryContainer = Color(0xFF01579B),
    onPrimaryContainer = Color(0xFFE1F5FE),
    secondary = Color(0xFFB0BEC5),
    onSecondary = Color(0xFF253238),
    secondaryContainer = Color(0xFF373A40),
    onSecondaryContainer = Color(0xFFECEFF1),
    tertiary = PocketGreen,
    onTertiary = Color(0xFF003822),
    tertiaryContainer = Color(0xFF134A34),
    onTertiaryContainer = Color(0xFFA9F5CF),
    error = Color(0xFFEF5350),
    onError = Color(0xFF5F1412),
    background = Color(0xFF18181A),
    onBackground = Color(0xFFE4E4E4),
    surface = Color(0xFF18181A),
    onSurface = Color(0xFFE4E4E4),
    surfaceVariant = Color(0xFF252528),
    onSurfaceVariant = Color(0xFFB4B4BC),
    surfaceDim = Color(0xFF121214),
    surfaceBright = Color(0xFF333338),
    surfaceContainerLowest = Color(0xFF111113),
    surfaceContainerLow = Color(0xFF1F1F23),
    surfaceContainer = Color(0xFF25252A),
    surfaceContainerHigh = Color(0xFF2D2D33),
    surfaceContainerHighest = Color(0xFF37373E),
    outline = Color(0xFF4B4B52),
    outlineVariant = Color(0xFF34343B),
)

private val VsCodeLight = lightColorScheme(
    primary = Color(0xFF007ACC),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE1F5FE),
    onPrimaryContainer = Color(0xFF002744),
    secondary = Color(0xFF546E7A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFECEFF1),
    onSecondaryContainer = Color(0xFF1C262B),
    tertiary = Color(0xFF137A4D),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF1E1E1E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1E1E1E),
    surfaceVariant = Color(0xFFF3F3F3),
    onSurfaceVariant = Color(0xFF4A4A4F),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F7F9),
    surfaceContainer = Color(0xFFF0F1F4),
    surfaceContainerHigh = Color(0xFFE6E8EC),
    surfaceContainerHighest = Color(0xFFDCDFE5),
    outline = Color(0xFF8A8A91),
    outlineVariant = Color(0xFFD6D8DE),
)

private val SunnyGlowDark = darkColorScheme(
    primary = Color(0xFFE6BE9A),
    onPrimary = Color(0xFF422C18),
    primaryContainer = Color(0xFF5C412B),
    onPrimaryContainer = Color(0xFFFFE0C7),
    secondary = Color(0xFFD6C3B6),
    onSecondary = Color(0xFF3A2E25),
    secondaryContainer = Color(0xFF4A3D34),
    onSecondaryContainer = Color(0xFFF3DFD1),
    tertiary = PocketGreen,
    onTertiary = Color(0xFF003822),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    background = Color(0xFF191614),
    onBackground = Color(0xFFEBE4DF),
    surface = Color(0xFF191614),
    onSurface = Color(0xFFEBE4DF),
    surfaceVariant = Color(0xFF282320),
    onSurfaceVariant = Color(0xFFC4B9B1),
    surfaceContainerLowest = Color(0xFF12100E),
    surfaceContainerLow = Color(0xFF211D1A),
    surfaceContainer = Color(0xFF282320),
    surfaceContainerHigh = Color(0xFF332D29),
    surfaceContainerHighest = Color(0xFF3E3732),
    outline = Color(0xFF574E48),
    outlineVariant = Color(0xFF3A332E),
)

private val SunnyGlowLight = lightColorScheme(
    primary = Color(0xFF7B573A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDFC7),
    onPrimaryContainer = Color(0xFF2B1707),
    secondary = Color(0xFF6A5C51),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF3DFD1),
    onSecondaryContainer = Color(0xFF231A11),
    tertiary = Color(0xFF137A4D),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFFFFBF8),
    onBackground = Color(0xFF1E1B19),
    surface = Color(0xFFFFFBF8),
    onSurface = Color(0xFF1E1B19),
    surfaceVariant = Color(0xFFF0E8E2),
    onSurfaceVariant = Color(0xFF534B45),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF9F3EE),
    surfaceContainer = Color(0xFFF3ECE6),
    surfaceContainerHigh = Color(0xFFEAE2DB),
    surfaceContainerHighest = Color(0xFFE1D8D0),
    outline = Color(0xFF847A73),
    outlineVariant = Color(0xFFDCD2CA),
)

private val EmeraldDark = darkColorScheme(
    primary = Color(0xFF5CE0A8),
    onPrimary = Color(0xFF003824),
    primaryContainer = Color(0xFF135139),
    onPrimaryContainer = Color(0xFFB4F8D7),
    secondary = Color(0xFFB1CCC0),
    onSecondary = Color(0xFF1F352C),
    secondaryContainer = Color(0xFF2B4138),
    onSecondaryContainer = Color(0xFFCDE8DC),
    tertiary = Color(0xFF8CC8FF),
    onTertiary = Color(0xFF003355),
    error = Color(0xFFFF8980),
    onError = Color(0xFF5F1412),
    background = Color(0xFF0F1614),
    onBackground = Color(0xFFE1EAE6),
    surface = Color(0xFF0F1614),
    onSurface = Color(0xFFE1EAE6),
    surfaceVariant = Color(0xFF1B2622),
    onSurfaceVariant = Color(0xFFA5B8B0),
    surfaceContainerLowest = Color(0xFF0A0F0E),
    surfaceContainerLow = Color(0xFF151E1B),
    surfaceContainer = Color(0xFF1B2622),
    surfaceContainerHigh = Color(0xFF23302C),
    surfaceContainerHighest = Color(0xFF2C3B36),
    outline = Color(0xFF3E524B),
    outlineVariant = Color(0xFF283631),
)

private val EmeraldLight = lightColorScheme(
    primary = Color(0xFF147D54),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC0F4DA),
    onPrimaryContainer = Color(0xFF002113),
    secondary = Color(0xFF4C6358),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCEE9DA),
    onSecondaryContainer = Color(0xFF092017),
    tertiary = Color(0xFF2B6096),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF6FBF8),
    onBackground = Color(0xFF171D1A),
    surface = Color(0xFFF6FBF8),
    onSurface = Color(0xFF171D1A),
    surfaceVariant = Color(0xFFE2ECE6),
    onSurfaceVariant = Color(0xFF424E48),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEFF6F2),
    surfaceContainer = Color(0xFFE7F0EB),
    surfaceContainerHigh = Color(0xFFDFEAE4),
    surfaceContainerHighest = Color(0xFFD6E3DC),
    outline = Color(0xFF707D77),
    outlineVariant = Color(0xFFC8D6CF),
)

private val CatppuccinDark = darkColorScheme(
    primary = Color(0xFFCBA6F7),
    onPrimary = Color(0xFF281845),
    primaryContainer = Color(0xFF453068),
    onPrimaryContainer = Color(0xFFF2E2FF),
    secondary = Color(0xFF89B4FA),
    onSecondary = Color(0xFF0A244A),
    secondaryContainer = Color(0xFF2B3B5E),
    onSecondaryContainer = Color(0xFFD8E6FF),
    tertiary = Color(0xFFA6E3A1),
    onTertiary = Color(0xFF0A3818),
    tertiaryContainer = Color(0xFF1F4E2B),
    onTertiaryContainer = Color(0xFFD2F8CE),
    error = Color(0xFFF38BA8),
    onError = Color(0xFF541023),
    background = Color(0xFF181825),
    onBackground = Color(0xFFCDD6F4),
    surface = Color(0xFF181825),
    onSurface = Color(0xFFCDD6F4),
    surfaceVariant = Color(0xFF252639),
    onSurfaceVariant = Color(0xFFA6ADC8),
    surfaceContainerLowest = Color(0xFF11111B),
    surfaceContainerLow = Color(0xFF1E1E2E),
    surfaceContainer = Color(0xFF252639),
    surfaceContainerHigh = Color(0xFF313244),
    surfaceContainerHighest = Color(0xFF3B3D52),
    outline = Color(0xFF585B70),
    outlineVariant = Color(0xFF313244),
)

private val CatppuccinLight = lightColorScheme(
    primary = Color(0xFF8839EF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEEDDFF),
    onPrimaryContainer = Color(0xFF2E005C),
    secondary = Color(0xFF1E66F5),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCE6FF),
    onSecondaryContainer = Color(0xFF001B4D),
    tertiary = Color(0xFF40A02B),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFEFF1F5),
    onBackground = Color(0xFF4C4F69),
    surface = Color(0xFFEFF1F5),
    onSurface = Color(0xFF4C4F69),
    surfaceVariant = Color(0xFFE6E9EF),
    onSurfaceVariant = Color(0xFF6C6F85),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5F7FA),
    surfaceContainer = Color(0xFFE6E9EF),
    surfaceContainerHigh = Color(0xFFDCE0E8),
    surfaceContainerHighest = Color(0xFFD2D7E1),
    outline = Color(0xFF8C8FA1),
    outlineVariant = Color(0xFFCCD0DA),
)

private val TokyoNightDark = darkColorScheme(
    primary = Color(0xFF7AA2F7),
    onPrimary = Color(0xFF0B1F48),
    primaryContainer = Color(0xFF243B6E),
    onPrimaryContainer = Color(0xFFD8E4FF),
    secondary = Color(0xFFBB9AF7),
    onSecondary = Color(0xFF2A184A),
    secondaryContainer = Color(0xFF3B2C5C),
    onSecondaryContainer = Color(0xFFEDE0FF),
    tertiary = Color(0xFF73DACA),
    onTertiary = Color(0xFF003731),
    tertiaryContainer = Color(0xFF154E46),
    onTertiaryContainer = Color(0xFFB5F5EA),
    error = Color(0xFFF7768E),
    onError = Color(0xFF560E20),
    background = Color(0xFF16161E),
    onBackground = Color(0xFFC0CAF5),
    surface = Color(0xFF16161E),
    onSurface = Color(0xFFC0CAF5),
    surfaceVariant = Color(0xFF212333),
    onSurfaceVariant = Color(0xFF9AA5CE),
    surfaceContainerLowest = Color(0xFF101016),
    surfaceContainerLow = Color(0xFF1A1B26),
    surfaceContainer = Color(0xFF212333),
    surfaceContainerHigh = Color(0xFF292E42),
    surfaceContainerHighest = Color(0xFF333952),
    outline = Color(0xFF414868),
    outlineVariant = Color(0xFF292E42),
)

private val TokyoNightLight = lightColorScheme(
    primary = Color(0xFF2E7DE9),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6E4FF),
    onPrimaryContainer = Color(0xFF001C48),
    secondary = Color(0xFF7847BD),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFECDCFF),
    onSecondaryContainer = Color(0xFF260059),
    tertiary = Color(0xFF118C74),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF5F6FA),
    onBackground = Color(0xFF283047),
    surface = Color(0xFFF5F6FA),
    onSurface = Color(0xFF283047),
    surfaceVariant = Color(0xFFE6E8F2),
    onSurfaceVariant = Color(0xFF565F89),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEEF0F7),
    surfaceContainer = Color(0xFFE5E8F2),
    surfaceContainerHigh = Color(0xFFDCE0EC),
    surfaceContainerHighest = Color(0xFFD2D7E5),
    outline = Color(0xFF7C85A6),
    outlineVariant = Color(0xFFCBD0E0),
)

fun StudioPreset.swatchColor(): Color = when (this) {
    StudioPreset.TERMINAL -> Color(0xFF4EC9B0)
    StudioPreset.CLAUDE -> Color(0xFFD97757)
    StudioPreset.BLUE_WAVE -> Color(0xFF99B9FF)
    StudioPreset.VSCODE -> Color(0xFF4FC3F7)
    StudioPreset.CATPPUCCIN -> Color(0xFFCBA6F7)
    StudioPreset.TOKYO_NIGHT -> Color(0xFF7AA2F7)
    StudioPreset.SUNNY_GLOW -> Color(0xFFE6BE9A)
    StudioPreset.EMERALD -> Color(0xFF5CE0A8)
}

fun StudioPreset.triSwatches(): Triple<Color, Color, Color> = when (this) {
    StudioPreset.TERMINAL -> Triple(Color(0xFFD97757), Color(0xFF4EC9B0), Color(0xFF1E1E1E))
    StudioPreset.CLAUDE -> Triple(Color(0xFFD97757), Color(0xFFF4F1EA), Color(0xFF262623))
    StudioPreset.BLUE_WAVE -> Triple(Color(0xFF99B9FF), Color(0xFFB8C4DC), Color(0xFF64D9A2))
    StudioPreset.VSCODE -> Triple(Color(0xFF4FC3F7), Color(0xFFB0BEC5), Color(0xFF64D9A2))
    StudioPreset.CATPPUCCIN -> Triple(Color(0xFFCBA6F7), Color(0xFF89B4FA), Color(0xFFA6E3A1))
    StudioPreset.TOKYO_NIGHT -> Triple(Color(0xFF7AA2F7), Color(0xFFBB9AF7), Color(0xFF73DACA))
    StudioPreset.SUNNY_GLOW -> Triple(Color(0xFFE6BE9A), Color(0xFFD6C3B6), Color(0xFF64D9A2))
    StudioPreset.EMERALD -> Triple(Color(0xFF5CE0A8), Color(0xFF8CC8FF), Color(0xFFB4F8D7))
}

private fun studioColorScheme(preset: StudioPreset, isDark: Boolean): ColorScheme = when (preset) {
    StudioPreset.TERMINAL -> if (isDark) TerminalDark else TerminalLight
    StudioPreset.CLAUDE -> if (isDark) ClaudeDark else ClaudeLight
    StudioPreset.BLUE_WAVE -> if (isDark) BlueWaveDark else BlueWaveLight
    StudioPreset.VSCODE -> if (isDark) VsCodeDark else VsCodeLight
    StudioPreset.CATPPUCCIN -> if (isDark) CatppuccinDark else CatppuccinLight
    StudioPreset.TOKYO_NIGHT -> if (isDark) TokyoNightDark else TokyoNightLight
    StudioPreset.SUNNY_GLOW -> if (isDark) SunnyGlowDark else SunnyGlowLight
    StudioPreset.EMERALD -> if (isDark) EmeraldDark else EmeraldLight
}

private val StudioTypography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = FontFamily.SansSerif),
        displayMedium = base.displayMedium.copy(fontFamily = FontFamily.SansSerif),
        displaySmall = base.displaySmall.copy(fontFamily = FontFamily.SansSerif),
        headlineLarge = base.headlineLarge.copy(fontFamily = FontFamily.SansSerif),
        headlineMedium = base.headlineMedium.copy(fontFamily = FontFamily.SansSerif),
        headlineSmall = base.headlineSmall.copy(fontFamily = FontFamily.SansSerif),
        titleLarge = base.titleLarge.copy(fontFamily = FontFamily.SansSerif),
        titleMedium = base.titleMedium.copy(fontFamily = FontFamily.SansSerif),
        titleSmall = base.titleSmall.copy(fontFamily = FontFamily.SansSerif),
        bodyLarge = base.bodyLarge.copy(fontFamily = FontFamily.SansSerif, lineHeight = 24.sp),
        bodyMedium = base.bodyMedium.copy(fontFamily = FontFamily.SansSerif, lineHeight = 22.sp),
        bodySmall = base.bodySmall.copy(fontFamily = FontFamily.SansSerif, lineHeight = 18.sp),
        labelLarge = base.labelLarge.copy(fontFamily = FontFamily.SansSerif),
        labelMedium = base.labelMedium.copy(fontFamily = FontFamily.SansSerif),
        labelSmall = base.labelSmall.copy(fontFamily = FontFamily.SansSerif),
    )
}

private val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

enum class AppThemeMode { SYSTEM, DARK, LIGHT }

@Composable
fun PocketTheme(themeMode: AppThemeMode = AppThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val preset by UiPrefs.studioPreset.collectAsStateWithLifecycle()
    val isDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !isDark
            insetsController.isAppearanceLightNavigationBars = !isDark
        }
    }

    MaterialTheme(
        colorScheme = studioColorScheme(preset, isDark),
        typography = StudioTypography,
        shapes = StudioShapes,
        content = content,
    )
}
