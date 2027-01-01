package com.dontpanicapps.mostlyconnected.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dontpanicapps.mostlyconnected.R
import com.dontpanicapps.mostlyconnected.ui.arrival.ComposePen
import com.dontpanicapps.mostlyconnected.ui.arrival.OPENING_END
import com.dontpanicapps.mostlyconnected.ui.arrival.OPENING_TITLE
import com.dontpanicapps.mostlyconnected.ui.arrival.opening
import com.dontpanicapps.mostlyconnected.ui.arrival.part
import com.dontpanicapps.mostlyconnected.ui.arrival.spring
import com.dontpanicapps.mostlyconnected.ui.theme.LocalPalette
import com.dontpanicapps.mostlyconnected.ui.theme.LocalReducedMotion
import com.dontpanicapps.mostlyconnected.ui.theme.capped

/** Apertura: Ed disegna la M saltando di nodo in nodo, poi la rete si accende e arriva il nome. Meno di quattro secondi, e si salta con un tocco. */
@Composable
fun OpeningScreen(mascot: Boolean, onEnd: () -> Unit) {
    val p = LocalPalette.current
    val still = LocalReducedMotion.current
    var time by remember { mutableFloatStateOf(0f) }
    val leave = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (still) return@LaunchedEffect onEnd()
        var last = withFrameNanos { it }
        // I primi fotogrammi possono essere lenti: il tempo avanza a piccoli passi, così non si perde l'inizio.
        while (time < OPENING_END) withFrameNanos { now -> time += ((now - last) / 1e9f).coerceIn(0f, 0.05f); last = now }
        leave.animateTo(1f, tween(260, easing = FastOutLinearInEasing))
        onEnd()
    }
    val skip = stringResource(R.string.opening_skip)
    BoxWithConstraints(
        Modifier.fillMaxSize().background(p.ground).testTag("opening")
            .clickable(remember { MutableInteractionSource() }, null, onClickLabel = skip, onClick = onEnd),
    ) {
        val unit = minOf(maxWidth / 360, maxHeight / 560)
        val middle = maxHeight * 0.46f
        val path = remember { Path() }
        Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = 1 - leave.value; scaleX = 1 + 0.25f * leave.value; scaleY = scaleX }.clearAndSetSemantics { }) {
            val k = unit.toPx()
            val center = Offset(size.width / 2, middle.toPx())
            withTransform({ translate(center.x, center.y); scale(k, k, Offset.Zero) }) { ComposePen(this, path, -center.x / k, (size.width - center.x) / k, -center.y / k, (size.height - center.y) / k, !mascot).opening(time, p.dark) }
        }
        Column(
            Modifier.fillMaxWidth().padding(top = middle + unit * 84).graphicsLayer { alpha = 1 - leave.value },
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val name = stringResource(R.string.app_name)
            // Le lettere arrivano una alla volta, come nodi che si agganciano.
            Row(Modifier.clearAndSetSemantics { contentDescription = name }) {
                name.forEachIndexed { i, c ->
                    Text(
                        "$c", Modifier.graphicsLayer {
                            val q = part(time, OPENING_TITLE + 0.035f * i, OPENING_TITLE + 0.035f * i + 0.38f)
                            alpha = part(q, 0f, 0.3f)
                            translationY = (1 - spring(q)) * 34.dp.toPx()
                            rotationZ = (1 - spring(q)) * (if (i % 2 == 0) -24f else 24f)
                        },
                        color = p.ink, style = MaterialTheme.typography.displaySmall, fontSize = capped(32, 1.1f), maxLines = 1, softWrap = false,
                    )
                }
            }
            Text(
                stringResource(R.string.tagline), Modifier.padding(horizontal = 32.dp).graphicsLayer { val q = part(time, OPENING_TITLE + 0.6f, OPENING_TITLE + 1f); alpha = q; translationY = (1 - q) * 10.dp.toPx() },
                color = p.faded(0.85f), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
            )
        }
    }
}
