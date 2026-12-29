package com.dontpanicapps.graphsudoku.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import com.dontpanicapps.graphsudoku.ui.theme.LocalPalette

/**
 * Il logo: una griglia 3×3, come un riquadro di sudoku, in cui un cammino visita tutti i nodi una
 * volta sola e disegna una G. L'ultimo nodo, al centro, è Edgar.
 */
val LogoPath = listOf(2 to 0, 1 to 0, 0 to 0, 0 to 1, 0 to 2, 1 to 2, 2 to 2, 2 to 1, 1 to 1)

/**
 * @param progress da 0 (griglia vuota) a 1 (logo completo)
 * @param center falso quando il nodo centrale è diventato Edgar
 */
@Composable
fun LogoMark(size: Dp, modifier: Modifier = Modifier, progress: Float = 1f, center: Boolean = true) {
    val p = LocalPalette.current
    Canvas(modifier.size(size)) {
        val r = this.size.minDimension * 0.1f
        val step = (this.size.minDimension - 3f * r) / 2
        fun at(i: Int) = LogoPath[i].let { (x, y) -> Offset(1.5f * r + x * step, 1.5f * r + y * step) }
        val walk = progress * (LogoPath.size - 1)
        for (i in 0 until LogoPath.size - 1) {
            val t = (walk - i).coerceIn(0f, 1f)
            if (t > 0f) drawLine(p.ink, at(i), at(i) + (at(i + 1) - at(i)) * t, r * 0.62f, StrokeCap.Round)
        }
        for (i in LogoPath.indices) {
            val t = if (i == 0) (progress * 20).coerceAtMost(1f) else ((walk - i + 0.35f) / 0.35f).coerceIn(0f, 1f)
            // Il nodo raggiunto si gonfia un attimo, poi si assesta.
            val pop = 1f + 0.5f * t * (1f - t) * 2f
            val last = i == LogoPath.lastIndex
            if (last && !center) {
                drawCircle(p.faded(0.22f), r * 0.5f, at(i))
                continue
            }
            if (t < 1f) drawCircle(p.faded(0.22f), r * 0.5f, at(i))
            if (t > 0f) drawCircle(if (last) p.sun else p.primary, r * (if (last) 1.45f else 1f) * pop * t, at(i))
        }
    }
}
