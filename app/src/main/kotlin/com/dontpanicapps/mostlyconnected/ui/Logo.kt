package com.dontpanicapps.mostlyconnected.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import com.dontpanicapps.mostlyconnected.ui.theme.LocalPalette

/**
 * Il logo: in una griglia 3×3 sette nodi sono collegati e disegnano una M, due restano fuori.
 * La rete è quasi tutta connessa, come dice il nome. Il nodo al centro è Ed.
 */
val LogoPath = listOf(0 to 2, 0 to 1, 0 to 0, 1 to 1, 2 to 0, 2 to 1, 2 to 2)
private val LogoAlone = listOf(1 to 0, 1 to 2)
private const val LOGO_ED = 3

/**
 * @param progress da 0 (griglia vuota) a 1 (logo completo)
 * @param center falso quando il nodo centrale è diventato Ed
 */
@Composable
fun LogoMark(size: Dp, modifier: Modifier = Modifier, progress: Float = 1f, center: Boolean = true) {
    val p = LocalPalette.current
    Canvas(modifier.size(size)) {
        val r = this.size.minDimension * 0.1f
        val step = (this.size.minDimension - 3f * r) / 2
        fun spot(q: Pair<Int, Int>) = Offset(1.5f * r + q.first * step, 1.5f * r + q.second * step)
        fun at(i: Int) = spot(LogoPath[i])
        for (q in LogoAlone) drawCircle(p.faded(0.3f), r * 0.7f, spot(q))
        val walk = progress * (LogoPath.size - 1)
        for (i in 0 until LogoPath.size - 1) {
            val t = (walk - i).coerceIn(0f, 1f)
            if (t > 0f) drawLine(p.ink, at(i), at(i) + (at(i + 1) - at(i)) * t, r * 0.62f, StrokeCap.Round)
        }
        for (i in LogoPath.indices) {
            val t = if (i == 0) (progress * 20).coerceAtMost(1f) else ((walk - i + 0.35f) / 0.35f).coerceIn(0f, 1f)
            // Il nodo raggiunto si gonfia un attimo, poi si assesta.
            val pop = 1f + 0.5f * t * (1f - t) * 2f
            val ed = i == LOGO_ED
            if (ed && !center) {
                drawCircle(p.faded(0.22f), r * 0.5f, at(i))
                continue
            }
            if (t < 1f) drawCircle(p.faded(0.22f), r * 0.5f, at(i))
            if (t > 0f) drawCircle(if (ed) p.sun else p.primary, r * (if (ed) 1.45f else 1f) * pop * t, at(i))
        }
    }
}
