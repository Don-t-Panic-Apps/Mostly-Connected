package com.dontpanicapps.mostlyconnected.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dontpanicapps.mostlyconnected.R
import com.dontpanicapps.mostlyconnected.ui.Ed
import com.dontpanicapps.mostlyconnected.ui.LogoMark
import com.dontpanicapps.mostlyconnected.ui.Mood
import com.dontpanicapps.mostlyconnected.ui.theme.LocalPalette
import com.dontpanicapps.mostlyconnected.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Apertura: il cammino percorre la griglia e disegna la M, poi il nodo al centro salta fuori: è Ed.
 * Dura circa due secondi e si salta con un tocco.
 */
@Composable
fun OpeningScreen(mascot: Boolean, onEnd: () -> Unit) {
    val p = LocalPalette.current
    val still = LocalReducedMotion.current
    val path = remember { Animatable(0f) }
    val name = remember { Animatable(0f) }
    val leap = remember { Animatable(0f) }
    var mood by remember { mutableStateOf(Mood.HAPPY) }
    LaunchedEffect(Unit) {
        if (still) return@LaunchedEffect onEnd()
        path.animateTo(1f, tween(1050, easing = FastOutSlowInEasing))
        launch { name.animateTo(1f, tween(350)) }
        if (mascot) {
            leap.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 170f))
            mood = Mood.HELLO
            delay(900)
        } else delay(900)
        onEnd()
    }
    val skip = stringResource(R.string.opening_skip)
    Box(
        Modifier.fillMaxSize().background(p.ground).testTag("opening")
            .clickable(remember { MutableInteractionSource() }, null, onClickLabel = skip, onClick = onEnd),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(210.dp), contentAlignment = Alignment.Center) {
                LogoMark(150.dp, progress = path.value, center = leap.value == 0f)
                if (mascot && leap.value > 0f) Ed(
                    mood, 130.dp,
                    Modifier.graphicsLayer {
                        // Dal centro del logo al bordo della parola, crescendo.
                        val s = 0.2f + 0.8f * leap.value
                        scaleX = s
                        scaleY = s
                        translationX = leap.value * 74.dp.toPx()
                        translationY = leap.value * 58.dp.toPx() - 4 * leap.value * (1 - leap.value) * 70.dp.toPx()
                    },
                )
            }
            Text(
                stringResource(R.string.app_name),
                Modifier.graphicsLayer { alpha = name.value; translationY = (1 - name.value) * 14.dp.toPx(); clip = false }.padding(vertical = 4.dp),
                color = p.ink, style = MaterialTheme.typography.displaySmall,
            )
            Text(
                stringResource(R.string.tagline), Modifier.padding(horizontal = 32.dp).graphicsLayer { alpha = name.value },
                color = p.faded(0.85f), style = MaterialTheme.typography.bodyLarge, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}
