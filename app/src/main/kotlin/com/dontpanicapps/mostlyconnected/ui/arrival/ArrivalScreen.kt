package com.dontpanicapps.mostlyconnected.ui.arrival

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.dontpanicapps.mostlyconnected.R
import com.dontpanicapps.mostlyconnected.ui.ActionButton
import com.dontpanicapps.mostlyconnected.ui.AppViewModel
import com.dontpanicapps.mostlyconnected.ui.Arrival
import com.dontpanicapps.mostlyconnected.ui.screens.worldName
import com.dontpanicapps.mostlyconnected.ui.theme.LocalPalette
import com.dontpanicapps.mostlyconnected.ui.theme.LocalReducedMotion
import com.dontpanicapps.mostlyconnected.ui.theme.capped
import kotlin.math.hypot
import kotlinx.coroutines.launch

/** Quando l'azione è finita e compaiono i pulsanti. */
private const val READY = HERO + 0.5f

/**
 * Ed arriva in un mondo nuovo, o compie un'impresa: una scena a schermo pieno, poi il titolo e i pulsanti.
 * Un tocco salta all'arrivo. Con le animazioni spente nel telefono si vede subito l'ultima immagine.
 */
@Composable
fun ArrivalScreen(arrival: Arrival, mascot: Boolean, vm: AppViewModel) {
    val p = LocalPalette.current
    val still = LocalReducedMotion.current
    val world = arrival.world
    val feat = arrival.feat
    val scene = feat?.scene ?: world
    val night = scene in NightScenes
    val ink = if (night) Color(Hue.WHITE) else Color(Hue.INK)
    val scope = rememberCoroutineScope()
    // Il tempo si legge solo nel disegno: niente ricomposizioni a ogni fotogramma.
    var time by remember(arrival) { mutableFloatStateOf(if (still) READY + 1.4f else 0f) }
    var ready by remember(arrival) { mutableStateOf(still) }
    val iris = remember(arrival) { Animatable(if (still) 1f else 0f) }

    LaunchedEffect(arrival) {
        if (still) return@LaunchedEffect vm.arrivalCue(arrival, landed = true)
        vm.arrivalCue(arrival, landed = false)
        launch { iris.animateTo(1f, tween(650, easing = FastOutSlowInEasing)) }
        var last = withFrameNanos { it }
        var landed = false
        fun step(now: Long) {
            // Dopo una pausa dell'app la scena riprende da dov'era.
            time += ((now - last) / 1e9f).coerceIn(0f, 0.1f)
            last = now
            if (!landed && time >= HERO - 0.25f) { landed = true; vm.arrivalCue(arrival, landed = true) }
        }
        while (time < READY) withFrameNanos(::step)
        ready = true
        while (true) withInfiniteAnimationFrameNanos(::step)
    }
    val activity = LocalActivity.current
    DisposableEffect(activity, night) {
        fun icons(dark: Boolean) { activity?.window?.let { WindowCompat.getInsetsController(it, it.decorView).apply { isAppearanceLightStatusBars = !dark; isAppearanceLightNavigationBars = !dark } } }
        icons(night)
        onDispose { icons(p.dark) }
    }
    fun end(explore: Boolean) { scope.launch { if (!still) iris.animateTo(0f, tween(320)); vm.endArrival(explore) } }

    val skip = stringResource(R.string.opening_skip)
    BoxWithConstraints(
        Modifier.fillMaxSize().background(p.ground).testTag("arrival").then(
            if (ready) Modifier else Modifier.clickable(remember { MutableInteractionSource() }, null, onClickLabel = skip) { if (time < READY) time = READY },
        ),
    ) {
        val low = maxHeight < 480.dp
        val path = remember { Path() }
        val hole = remember { Path() }
        Canvas(Modifier.fillMaxSize().clearAndSetSemantics { }) {
            val center = Offset(size.width / 2, size.height * 0.55f)
            hole.rewind()
            hole.addOval(Rect(center, iris.value * hypot(size.width, size.height)))
            clipPath(hole) {
                val k = minOf(size.width / 360f, size.height / 640f)
                withTransform({ translate(center.x, center.y); scale(k, k, Offset.Zero) }) { ComposePen(this, path, -center.x / k, (size.width - center.x) / k, -center.y / k, (size.height - center.y) / k, !mascot).scene(scene, time) }
                // Un velo in alto, perché il titolo si legga su qualunque scena.
                val veil = Color(if (night) Hue.NIGHT else Hue.WHITE)
                drawRect(Brush.verticalGradient(listOf(veil.copy(alpha = 0.82f * shown(time)), veil.copy(alpha = 0.6f * shown(time)), veil.copy(alpha = 0f)), endY = size.height * 0.46f))
            }
        }
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp, vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).widthIn(max = 480.dp).graphicsLayer {
                    val s = shown(time)
                    alpha = s * iris.value
                    translationY = (1 - spring(s)) * -28.dp.toPx()
                }.then(if (ready) Modifier.testTag("arrival-title").semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite } else Modifier.clearAndSetSemantics { }),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(if (feat == null) stringResource(R.string.journey_world, world) else stringResource(if (feat is Feat.Streak || feat is Feat.StreakOver) R.string.series_title else R.string.daily_title), color = ink, style = MaterialTheme.typography.titleMedium)
                Text(
                    if (feat == null) stringResource(worldName(world)) else title(feat), Modifier.graphicsLayer { val s = 0.7f + 0.3f * spring(shown(time)); scaleX = s; scaleY = s },
                    color = ink, style = MaterialTheme.typography.displaySmall, fontSize = capped(36), lineHeight = capped(40), textAlign = TextAlign.Center,
                )
                Text(stringResource(if (feat == null) arrivalLine(world) else featLine(feat.scene)), color = ink, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            }
            if (ready) {
                val whole = Modifier.widthIn(max = if (low) 560.dp else 420.dp).fillMaxWidth().graphicsLayer { alpha = iris.value }
                val stay = stringResource(if (arrival.then == Arrival.Then.NEXT_LEVEL) R.string.next_level else R.string.arrive_continue)
                val buttons: @Composable (Modifier) -> Unit = { m ->
                    if (arrival.then != Arrival.Then.NOTHING) ActionButton(stringResource(R.string.arrive_explore), { end(true) }, m.testTag("arrival-explore"), strong = true)
                    ActionButton(stay, { end(false) }, m.testTag("arrival-continue"), strong = arrival.then == Arrival.Then.NOTHING)
                }
                // Con il telefono in orizzontale i pulsanti stanno affiancati, per lasciare spazio alla scena.
                if (low) Row(whole, horizontalArrangement = Arrangement.spacedBy(8.dp)) { buttons(Modifier.weight(1f)) }
                else Column(whole, verticalArrangement = Arrangement.spacedBy(8.dp)) { buttons(Modifier.fillMaxWidth()) }
            }
        }
    }
}

/** Quanto si vede del titolo. */
private fun shown(t: Float) = part(t, HERO - 0.15f, HERO + 0.35f)

/** La frase di coraggio di ogni mondo. */
internal fun arrivalLine(world: Int): Int = when (world) {
    2 -> R.string.arrive_line_2
    3 -> R.string.arrive_line_3
    4 -> R.string.arrive_line_4
    5 -> R.string.arrive_line_5
    6 -> R.string.arrive_line_6
    7 -> R.string.arrive_line_7
    8 -> R.string.arrive_line_8
    9 -> R.string.arrive_line_9
    10 -> R.string.arrive_line_10
    11 -> R.string.arrive_line_11
    12 -> R.string.arrive_line_12
    13 -> R.string.arrive_line_13
    14 -> R.string.arrive_line_14
    15 -> R.string.arrive_line_15
    16 -> R.string.arrive_line_16
    17 -> R.string.arrive_line_17
    18 -> R.string.arrive_line_18
    19 -> R.string.arrive_line_19
    20 -> R.string.arrive_line_20
    21 -> R.string.arrive_line_21
    22 -> R.string.arrive_line_22
    23 -> R.string.arrive_line_23
    24 -> R.string.arrive_line_24
    25 -> R.string.arrive_line_25
    26 -> R.string.arrive_line_26
    27 -> R.string.arrive_line_27
    else -> R.string.arrive_line_28
}

@Composable
private fun title(feat: Feat): String = when (feat) {
    is Feat.Streak -> stringResource(R.string.feat_streak, feat.run)
    is Feat.StreakOver -> stringResource(R.string.feat_streak_over, feat.run)
    is Feat.DailyWon -> stringResource(R.string.feat_daily_won)
    is Feat.DailyLost -> stringResource(R.string.feat_daily_lost)
}

internal fun featLine(scene: Int): Int = when (scene) {
    101 -> R.string.feat_line_101
    102 -> R.string.feat_line_102
    103 -> R.string.feat_line_103
    104 -> R.string.feat_line_104
    105 -> R.string.feat_line_105
    111 -> R.string.feat_line_111
    112 -> R.string.feat_line_112
    113 -> R.string.feat_line_113
    114 -> R.string.feat_line_114
    else -> R.string.feat_line_115
}

/** La penna su un Canvas di Compose. Il tracciato è uno solo e si riusa: niente oggetti nuovi per ogni forma. */
internal class ComposePen(
    private val g: DrawScope, private val path: Path,
    override val left: Float, override val right: Float, override val top: Float, override val bottom: Float, override val plain: Boolean,
) : Pen, Track {
    override fun sky(high: Long, low: Long) = g.drawRect(Brush.verticalGradient(listOf(Color(high), Color(low)), top, bottom), Offset(left - 1, top - 1), Size(right - left + 2, bottom - top + 2))

    override fun shape(color: Long, alpha: Float, width: Float, draw: Track.() -> Unit) {
        path.rewind()
        draw()
        g.drawPath(path, Color(color), alpha.coerceIn(0f, 1f), if (width > 0f) Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round) else Fill)
    }

    override fun oval(x: Float, y: Float, rx: Float, ry: Float, color: Long, alpha: Float, width: Float) {
        if (rx > 0f && ry > 0f) g.drawOval(Color(color), Offset(x - rx, y - ry), Size(2 * rx, 2 * ry), alpha.coerceIn(0f, 1f), if (width > 0f) Stroke(width) else Fill)
    }

    override fun glow(x: Float, y: Float, r: Float, color: Long, alpha: Float) {
        if (r > 0.01f) g.drawCircle(Brush.radialGradient(listOf(Color(color).copy(alpha = alpha.coerceIn(0f, 1f)), Color(color).copy(alpha = 0f)), Offset(x, y), r), r, Offset(x, y))
    }

    override fun at(x: Float, y: Float, scale: Float, turn: Float, draw: () -> Unit) {
        if (scale > 0f) g.withTransform({ translate(x, y); rotate(turn, Offset.Zero); scale(scale, scale, Offset.Zero) }) { draw() }
    }

    override fun inside(x: Float, y: Float, r: Float, draw: () -> Unit) = g.clipPath(Path().apply { addOval(Rect(Offset(x, y), r)) }) { draw() }

    override fun go(x: Float, y: Float) = path.moveTo(x, y)
    override fun line(x: Float, y: Float) = path.lineTo(x, y)
    override fun quad(cx: Float, cy: Float, x: Float, y: Float) = path.quadraticTo(cx, cy, x, y)
    override fun close() = path.close()
}
