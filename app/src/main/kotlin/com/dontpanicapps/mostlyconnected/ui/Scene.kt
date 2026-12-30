package com.dontpanicapps.mostlyconnected.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import com.dontpanicapps.mostlyconnected.content.Layer

/** Un disegno fatto di forme colorate, largo [width] unità: avatar e schede. */
@Composable
fun Scene(ground: Char, layers: List<Layer>, width: Float, modifier: Modifier = Modifier) {
    val paths = remember(layers) { layers.map { PathParser().parsePathString(it.path).toPath() } }
    Canvas(modifier) {
        drawRect(Inks.getValue(ground))
        scale(size.width / width, pivot = Offset.Zero) {
            layers.forEachIndexed { i, l ->
                drawPath(paths[i], Inks.getValue(l.color), style = if (l.stroke > 0f) Stroke(l.stroke, cap = StrokeCap.Round, join = StrokeJoin.Round) else Fill)
            }
        }
    }
}

/** Colori dei disegni: gli stessi nel tema chiaro e in quello scuro. */
private val Inks = mapOf(
    'I' to Color(0xFF2E2825),
    'S' to Color(0xFFF0A35B),
    'P' to Color(0xFF23605F),
    'W' to Color(0xFFFFFDF9),
    'R' to Color(0xFFC8674B),
    'M' to Color(0xFF97CEC6),
    'B' to Color(0xFF8A5A3C),
    'G' to Color(0xFF8F9BA0),
    'Y' to Color(0xFFE9BE62),
    'L' to Color(0xFFDCE9E5),
    'O' to Color(0xFFF6DFC6),
    'V' to Color(0xFFE8DDE9),
    'D' to Color(0xFF4A3F3A),
    'H' to Color(0xFFC4D6DB),
    'N' to Color(0xFF6FA287),
    'E' to Color(0xFFBFD8B8),
    'A' to Color(0xFF5B93A6),
    'T' to Color(0xFFE9D9BF),
)
