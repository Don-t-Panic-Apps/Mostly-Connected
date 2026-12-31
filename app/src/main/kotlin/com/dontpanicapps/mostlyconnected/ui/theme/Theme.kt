package com.dontpanicapps.mostlyconnected.ui.theme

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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dontpanicapps.mostlyconnected.R
import com.dontpanicapps.mostlyconnected.game.ThemeMode

/**
 * Una palette sobria: fondo caldo e neutro, un colore principale per azioni e progressi, un accento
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
    /** Il colore di Ed, del nodo finale nel logo e delle novità. */
    val sun: Color,
    /** Testo sopra [primary], [accent], [ok] e [ink]. */
    val onStrong: Color,
) {
    fun faded(alpha: Float) = ink.copy(alpha = alpha)
    val line get() = faded(if (dark) 0.28f else 0.2f)

    /** Tinta tenue per distinguere le componenti: la prima è neutra. */
    /** Il colore pieno di un iperarco, da disegnare in trasparenza. */
    fun set(i: Int) = GroupHues[1 + i % (GroupHues.size - 1)]
    fun group(i: Int) = if (i % GroupHues.size == 0) paper else lerp(paper, GroupHues[i % GroupHues.size], if (dark) 0.5f else 0.42f)
}

private val Light = Palette(
    dark = false, ground = Color(0xFFF8F1E7), paper = Color(0xFFFFFDF9), ink = Color(0xFF2E2825), primary = Color(0xFF23605F),
    accent = Color(0xFFB0432A), ok = Color(0xFF3B6E45), star = Color(0xFFCB8A1E), sun = Color(0xFFF0A35B), onStrong = Color(0xFFFFFDF9),
)
private val Dark = Palette(
    dark = true, ground = Color(0xFF1A1614), paper = Color(0xFF28221F), ink = Color(0xFFF0E7DC), primary = Color(0xFF97CEC6),
    accent = Color(0xFFF29C7E), ok = Color(0xFF9CCB98), star = Color(0xFFE6B768), sun = Color(0xFFF0A35B), onStrong = Color(0xFF1A1614),
)

fun paletteOf(dark: Boolean) = if (dark) Dark else Light

/** Inchiostro del viso di Ed: resta scuro anche nel tema scuro. */
val FaceInk = Color(0xFF2E2825)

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
    Font(R.font.figtree_extrabold, FontWeight.ExtraBold),
)

private fun style(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = AppFont, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight)

private val Type = Typography(
    displaySmall = style(30, 34, FontWeight.ExtraBold),
    headlineMedium = style(25, 29, FontWeight.ExtraBold),
    titleLarge = style(19, 24, FontWeight.SemiBold),
    titleMedium = style(16, 21, FontWeight.SemiBold),
    bodyLarge = style(16, 23),
    bodyMedium = style(15, 20),
    labelLarge = style(16, 20, FontWeight.Medium),
    labelMedium = style(14, 17, FontWeight.Medium),
)

/** Dimensione per i testi che devono stare su una riga: segue le preferenze, ma non oltre [limit]. */
@Composable
fun capped(size: Int, limit: Float = 1.25f) = LocalDensity.current.let { with(it) { (size.dp * it.fontScale.coerceAtMost(limit)).toSp() } }

@Composable
fun GraphTheme(mode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val still = remember { Global.getFloat(context.contentResolver, Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
    val p = paletteOf(dark)
    val scheme = if (dark) darkColorScheme(primary = p.primary, onPrimary = p.onStrong, background = p.ground, onBackground = p.ink, surface = p.paper, onSurface = p.ink, error = p.accent)
    else lightColorScheme(primary = p.primary, onPrimary = p.onStrong, background = p.ground, onBackground = p.ink, surface = p.paper, onSurface = p.ink, error = p.accent)
    CompositionLocalProvider(LocalReducedMotion provides still, LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme, typography = Type, content = content)
    }
}
