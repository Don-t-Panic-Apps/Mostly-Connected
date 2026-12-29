package com.dontpanicapps.graphsudoku.ui.theme

import android.provider.Settings.Global
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.dontpanicapps.graphsudoku.R
import com.dontpanicapps.graphsudoku.game.ThemeMode

/** Colori piatti e decisi: uno sfondo per mondo, inchiostro viola scuro, un solo accento. */
@Immutable
data class Palette(
    val dark: Boolean,
    val ground: Color,
    val ink: Color,
    val paper: Color,
    val accent: Color,
    val ok: Color,
    /** Testo sopra [accent], [ok] e [ink]. */
    val onStrong: Color,
) {
    fun faded(alpha: Float) = ink.copy(alpha = alpha)
}

val Ink = Color(0xFF2A1F45)
val Cream = Color(0xFFFFF3DC)
val Rose = Color(0xFFFF5C8F)
val Honey = Color(0xFFFFC83D)

private val Light = Palette(false, Honey, Ink, Color.White, Color(0xFFB00042), Color(0xFF0B6B4B), Color.White)
private val Dark = Palette(true, Ink, Cream, Color(0xFF3A2D59), Color(0xFFFF8FB3), Color(0xFF5FE0B0), Ink)

private val WorldLight = listOf(0xFFB9A4FF, 0xFFFFC83D, 0xFFFF9468, 0xFF4FCDB4, 0xFFFF9EC0, 0xFF7CC4FF, 0xFFCBE066).map { Color(it) }
private val WorldDark = listOf(0xFF2A1F45, 0xFF4A3608, 0xFF5A2612, 0xFF0E463C, 0xFF5C1F3B, 0xFF143C5E, 0xFF3C4710).map { Color(it) }

/** Colori delle componenti: sempre accompagnati da un contorno e dal numero del nodo. */
val GroupColors = listOf(
    Color.White, Color(0xFFFF9EC0), Color(0xFF9FD8FF), Color(0xFFC9F28B), Color(0xFFFFD98A), Color(0xFFD9C2FF),
    Color(0xFFFFB48F), Color(0xFFA8F0E0), Color(0xFFE6E6E6), Color(0xFFF7A8A8),
)

val LocalPalette = staticCompositionLocalOf { Light }
val LocalReducedMotion = staticCompositionLocalOf { false }

val Fredoka = FontFamily(
    Font(R.font.fredoka_regular, FontWeight.Normal),
    Font(R.font.fredoka_medium, FontWeight.Medium),
    Font(R.font.fredoka_semibold, FontWeight.SemiBold),
)

private fun style(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = Fredoka, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight)

private val Type = Typography(
    displaySmall = style(36, 38, FontWeight.SemiBold),
    headlineMedium = style(28, 31, FontWeight.SemiBold),
    titleLarge = style(21, 25, FontWeight.SemiBold),
    titleMedium = style(17, 21, FontWeight.SemiBold),
    bodyLarge = style(16, 23),
    bodyMedium = style(15, 20),
    labelLarge = style(16, 20, FontWeight.Medium),
    labelMedium = style(14, 17, FontWeight.Medium),
)

@Composable
fun GraphTheme(mode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val still = remember { Global.getFloat(context.contentResolver, Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
    CompositionLocalProvider(LocalReducedMotion provides still) {
        World(0, if (dark) Dark else Light, content)
    }
}

/** Applica il colore di un mondo (0 = sfide e pagine comuni) a tutto il contenuto. */
@Composable
fun World(world: Int, base: Palette = LocalPalette.current, content: @Composable () -> Unit) {
    val p = base.copy(ground = worldColor(world, base.dark))
    val scheme = if (p.dark) darkColorScheme(primary = p.ink, onPrimary = p.onStrong, background = p.ground, onBackground = p.ink, surface = p.paper, onSurface = p.ink, error = p.accent)
    else lightColorScheme(primary = p.ink, onPrimary = p.onStrong, background = p.ground, onBackground = p.ink, surface = p.paper, onSurface = p.ink, error = p.accent)
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme, typography = Type, content = content)
    }
}

fun worldColor(world: Int, dark: Boolean) = (if (dark) WorldDark else WorldLight)[world]
