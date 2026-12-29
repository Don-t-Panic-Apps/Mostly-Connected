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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.dontpanicapps.graphsudoku.R
import com.dontpanicapps.graphsudoku.game.ThemeMode

/**
 * Una palette sobria: fondo neutro, un colore principale per azioni e progressi, un accento
 * riservato a errori ed evidenze. I mondi si distinguono per nome e metriche, non per colore.
 */
@Immutable
data class Palette(
    val dark: Boolean,
    val ground: Color,
    val paper: Color,
    val ink: Color,
    /** Azioni principali, livelli risolti, nodo scelto. */
    val primary: Color,
    val accent: Color,
    val ok: Color,
    val star: Color,
    /** Testo sopra [primary], [accent], [ok] e [ink]. */
    val onStrong: Color,
) {
    fun faded(alpha: Float) = ink.copy(alpha = alpha)
    val line get() = faded(if (dark) 0.28f else 0.2f)

    /** Tinta tenue per distinguere le componenti: la prima è neutra. */
    fun group(i: Int) = if (i % GroupHues.size == 0) paper else lerp(paper, GroupHues[i % GroupHues.size], if (dark) 0.5f else 0.42f)
}

private val Light = Palette(
    dark = false, ground = Color(0xFFF1F3F2), paper = Color(0xFFFFFFFF), ink = Color(0xFF1D2B32), primary = Color(0xFF24566A),
    accent = Color(0xFFAD4326), ok = Color(0xFF2C6E52), star = Color(0xFFC2922E), onStrong = Color(0xFFFFFFFF),
)
private val Dark = Palette(
    dark = true, ground = Color(0xFF11181C), paper = Color(0xFF1C262B), ink = Color(0xFFDFE6E6), primary = Color(0xFF93C3D1),
    accent = Color(0xFFEB9A7D), ok = Color(0xFF86C7A6), star = Color(0xFFDDB968), onStrong = Color(0xFF11181C),
)

private val GroupHues = listOf(
    Color.White, Color(0xFF5B93A6), Color(0xFFC98B5E), Color(0xFF7FA06A), Color(0xFF9581AE), Color(0xFFBFA24C),
    Color(0xFF5FA594), Color(0xFFB87586), Color(0xFF7C8A91), Color(0xFF8C8FC4),
)

val LocalPalette = staticCompositionLocalOf { Light }
val LocalReducedMotion = staticCompositionLocalOf { false }

val AppFont = FontFamily(
    Font(R.font.figtree_regular, FontWeight.Normal),
    Font(R.font.figtree_medium, FontWeight.Medium),
    Font(R.font.figtree_semibold, FontWeight.SemiBold),
)

private fun style(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = AppFont, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight)

private val Type = Typography(
    displaySmall = style(30, 35, FontWeight.SemiBold),
    headlineMedium = style(24, 29, FontWeight.SemiBold),
    titleLarge = style(19, 24, FontWeight.SemiBold),
    titleMedium = style(16, 21, FontWeight.SemiBold),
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
    val p = if (dark) Dark else Light
    val scheme = if (dark) darkColorScheme(primary = p.primary, onPrimary = p.onStrong, background = p.ground, onBackground = p.ink, surface = p.paper, onSurface = p.ink, error = p.accent)
    else lightColorScheme(primary = p.primary, onPrimary = p.onStrong, background = p.ground, onBackground = p.ink, surface = p.paper, onSurface = p.ink, error = p.accent)
    CompositionLocalProvider(LocalReducedMotion provides still, LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme, typography = Type, content = content)
    }
}
