package com.dontpanicapps.mostlyconnected.ui.board

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dontpanicapps.mostlyconnected.R
import com.dontpanicapps.mostlyconnected.engine.Edge
import com.dontpanicapps.mostlyconnected.engine.Evidence
import com.dontpanicapps.mostlyconnected.engine.Shape
import com.dontpanicapps.mostlyconnected.game.BoardStyle
import com.dontpanicapps.mostlyconnected.game.Decor
import com.dontpanicapps.mostlyconnected.game.NodeLook
import com.dontpanicapps.mostlyconnected.game.Point
import com.dontpanicapps.mostlyconnected.game.letter
import com.dontpanicapps.mostlyconnected.ui.decimal
import com.dontpanicapps.mostlyconnected.ui.theme.AppFont
import com.dontpanicapps.mostlyconnected.ui.theme.LocalPalette
import com.dontpanicapps.mostlyconnected.ui.theme.LocalReducedMotion
import com.dontpanicapps.mostlyconnected.ui.theme.Palette
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class Drag { NONE, BAND, MOVE, IGNORE }

/** Tutto ciò che serve a disegnare la tavola, comune a partita, schede e laboratorio. */
data class BoardModel(
    val shape: Shape,
    val edges: List<Edge>,
    val positions: List<Point>,
    val picked: Int = 0,
    val evidence: Evidence = Evidence(),
    val happy: Boolean = false,
    val enabled: Boolean = true,
    val look: NodeLook = NodeLook.PLAIN,
    val style: BoardStyle = BoardStyle.PLAIN,
    val decor: Decor = Decor(),
    /** Percorsi: trascinando si attraversano i nodi uno dopo l'altro. */
    val sweep: Boolean = false,
) {
    /** Nodi e archi tolti restano visibili, ma spenti. */
    val removed get() = decor.removed
    val cut get() = decor.cut
    fun gone(e: Edge) = e in cut || removed.any { e.touches(it) }
}

/**
 * La tavola: nodi ed elastici tesi tra loro. Con gli aspetti sbloccabili i nodi hanno una faccia.
 *
 * Gesti: tocco su due nodi oppure trascinamento da uno all'altro per collegare; tocco su un elastico
 * per toglierlo; pressione lunga e trascinamento per spostare un nodo.
 */
@Composable
fun Board(
    model: BoardModel,
    onTap: (Int) -> Unit,
    onLink: (Int, Int) -> Unit,
    onMove: (Int, Point) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val still = LocalReducedMotion.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val locale = Locale.forLanguageTag(stringResource(R.string.locale))
    val measurer = rememberTextMeasurer(cacheSize = 64)
    val current by rememberUpdatedState(model)
    val tap by rememberUpdatedState(onTap)
    val link by rememberUpdatedState(onLink)
    val move by rememberUpdatedState(onMove)

    BoxWithConstraints(modifier) {
        val width = with(density) { maxWidth.toPx() }
        val height = with(density) { maxHeight.toPx() }
        val radiusDp: Dp = if (min(maxWidth.value, maxHeight.value) < 260f || model.shape.n > 9) 18.dp else 21.dp
        val radius = with(density) { radiusDp.toPx() }
        val margin = radius * 1.35f
        val geometry = Geometry(width, height, margin, radius)
        val geo by rememberUpdatedState(geometry)

        var drag by remember { mutableStateOf(Drag.NONE) }
        var from by remember { mutableIntStateOf(0) }
        var finger by remember { mutableStateOf(Offset.Zero) }

        // Gli elastici nuovi vibrano quando si agganciano.
        val twang = remember { mutableStateMapOf<Edge, Animatable<Float, *>>() }
        var known by remember { mutableStateOf(model.edges.toSet()) }
        LaunchedEffect(model.edges) {
            val fresh = model.edges.toSet() - known
            known = model.edges.toSet()
            twang.keys.retainAll(known)
            if (!still) for (e in fresh) launch {
                val a = Animatable(1f)
                twang[e] = a
                a.animateTo(0f, tween(520, easing = LinearEasing))
                twang.remove(e)
            }
        }

        val jump = remember { Animatable(0f) }
        LaunchedEffect(model.happy) {
            jump.snapTo(0f)
            if (model.happy && !still) jump.animateTo(1f, tween(1300, easing = LinearEasing))
        }

        var blinking by remember { mutableIntStateOf(0) }
        if (!still && model.look != NodeLook.PLAIN) LaunchedEffect(model.shape.n) {
            var k = 3
            while (true) {
                delay(1700)
                k = k * 7 % 97
                blinking = 1 + k % model.shape.n
                delay(130)
                blinking = 0
            }
        }

        val pointer = Modifier.pointerInput(Unit) {
            val hit = 27.dp.toPx()
            val edgeHit = 16.dp.toPx()
            awaitEachGesture {
                val down = awaitFirstDown()
                if (!current.enabled) return@awaitEachGesture
                val node = geo.nodeAt(current.positions, down.position, hit)
                from = node
                finger = down.position
                drag = Drag.NONE
                var last = down.uptimeMillis
                var at = node
                while (true) {
                    val wait = viewConfiguration.longPressTimeoutMillis - (last - down.uptimeMillis)
                    val event = if (drag == Drag.NONE && node != 0) withTimeoutOrNull(max(1L, wait)) { awaitPointerEvent() } else awaitPointerEvent()
                    if (event == null) {
                        drag = Drag.MOVE
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        continue
                    }
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    last = change.uptimeMillis
                    if (change.changedToUp()) {
                        change.consume()
                        when (drag) {
                            Drag.NONE -> if (node != 0) tap(node) else geo.edgeAt(current, change.position, edgeHit)?.let { link(it.u, it.v) }
                            Drag.BAND -> if (!current.sweep) geo.nodeAt(current.positions, change.position, hit * 1.2f).let { if (it != 0 && it != node) link(node, it) }
                            Drag.MOVE, Drag.IGNORE -> Unit
                        }
                        break
                    }
                    if (!change.pressed) break
                    if (drag == Drag.NONE && (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                        drag = if (node != 0 && (current.sweep || !current.decor.oneTap)) Drag.BAND else Drag.IGNORE
                        // Il percorso riparte dal nodo sotto il dito, se non è già l'ultimo.
                        if (current.sweep && node != 0 && node != current.picked) tap(node)
                    }
                    finger = change.position
                    if (drag == Drag.BAND && current.sweep) {
                        val next = geo.nodeAt(current.positions, change.position, hit * 0.8f)
                        if (next != 0 && next != at && current.shape.edge(at, next) in current.edges) { at = next; tap(next) }
                    }
                    if (drag == Drag.MOVE) move(node, geo.toPoint(change.position))
                    if (drag != Drag.IGNORE) change.consume()
                }
                drag = Drag.NONE
                from = 0
            }
        }

        Box(Modifier.fillMaxSize().then(pointer)) {
            Canvas(Modifier.fillMaxSize()) {
                val painter = BoardPainter(this, model, geometry, palette, measurer, locale)
                painter.background()
                painter.sets()
                painter.faces()
                painter.projection()
                painter.suggestion()
                painter.predictions()
                for (e in model.edges) {
                    val a = twang[e]?.value ?: 0f
                    painter.edge(e, if (a > 0f) a * sin(a * 26f) * radius * 0.35f else 0f)
                }
                if (drag == Drag.BAND && from != 0) {
                    val target = geometry.nodeAt(model.positions, finger, radius * 1.7f)
                    painter.band(if (model.sweep && model.picked != 0) model.picked else from, if (target != 0 && target != from) geometry.at(model.positions, target) else finger, target != 0 && target != from)
                }
                for (i in 1..model.shape.n) {
                    val phase = (jump.value * 1.6f - i * 0.05f).coerceIn(0f, 1f)
                    val lift = if (model.happy) -sin(phase * 2 * PI.toFloat()).coerceAtLeast(0f) * radius * 0.4f else 0f
                    val gaze = when {
                        drag == Drag.BAND -> finger
                        model.picked != 0 && model.picked != i -> geometry.at(model.positions, model.picked)
                        else -> model.edges.lastOrNull { it.touches(i) }?.let { geometry.at(model.positions, if (it.u == i) it.v else it.u) }
                    }
                    painter.node(i, lift, gaze, blink = blinking == i, lifted = drag == Drag.MOVE && from == i)
                }
                painter.badges()
                painter.values()
                painter.times()
                painter.flows()
                painter.signs()
                painter.labels()
                if (model.decor.times.isEmpty()) painter.steps()
            }
            // Un elemento per nodo, invisibile, per TalkBack e per i test: i gesti restano alla tavola.
            for (i in 1..model.shape.n) NodeSemantics(model, i, geometry, density.density, onTap, onLink)
        }
    }
}

@Composable
private fun NodeSemantics(model: BoardModel, i: Int, geo: Geometry, density: Float, onTap: (Int) -> Unit, onLink: (Int, Int) -> Unit) {
    val near = model.edges.filter { it.touches(i) && !model.gone(it) }
    val base = if (model.shape.directed) stringResource(R.string.cd_node_directed, i, near.count { it.v == i }, near.count { it.u == i })
    else stringResource(R.string.cd_node, i, near.size)
    val side = when {
        model.shape.sideA.isEmpty() -> null
        i in model.shape.sideA -> stringResource(R.string.cd_node_side_a)
        else -> stringResource(R.string.cd_node_side_b)
    }
    val kind = when {
        i in model.removed -> stringResource(R.string.cd_node_removed)
        i in model.shape.typeB -> stringResource(R.string.cd_node_type_b)
        model.shape.typeB.isNotEmpty() -> stringResource(R.string.cd_node_type_a)
        else -> null
    }
    val d = model.decor
    val extra = listOfNotNull(
        d.groups.getOrNull(i - 1)?.takeIf { it > 0 }?.let { stringResource(R.string.cd_node_group, letter(it)) },
        d.before.getOrNull(i - 1)?.let { stringResource(R.string.cd_node_before, letter(it)) },
        d.opinions.getOrNull(i - 1)?.let { stringResource(R.string.cd_node_opinion, decimal(it)) },
        if (i in d.sources) stringResource(R.string.cd_node_source) else null,
        if (i in d.chosen) stringResource(R.string.cd_node_chosen) else null,
        if (i in d.blocked) stringResource(R.string.cd_node_blocked) else null,
        d.values[i]?.let { stringResource(R.string.cd_node_value, decimal(it)) },
        if (i in d.spent) stringResource(R.string.cd_node_spent) else null,
        d.sets.indices.filter { i in d.sets[it] }.takeIf { it.isNotEmpty() }?.let { s -> stringResource(R.string.cd_node_sets, s.joinToString(", ") { letter(it + 1) }) },
        d.labels[i]?.let { stringResource(R.string.cd_node_label, it) },
        near.filter { d.signs[it] == true }.takeIf { it.isNotEmpty() }?.let { l -> stringResource(R.string.cd_node_enemies, l.joinToString(", ") { "${if (it.u == i) it.v else it.u}" }) },
        near.filter { (d.layers[it] ?: 0) >= 2 }.takeIf { it.isNotEmpty() }?.let { l -> stringResource(R.string.cd_node_layer, l.joinToString(", ") { "${if (it.u == i) it.v else it.u}" }) },
        near.mapNotNull { e -> d.flows[e]?.let { t -> stringResource(R.string.cd_edge_flow, if (e.u == i) e.v else e.u, t) } }.takeIf { it.isNotEmpty() }?.joinToString(", "),
        near.mapNotNull { e -> d.times[e]?.let { t -> stringResource(R.string.cd_edge_time, if (e.u == i) e.v else e.u, t) } }.takeIf { it.isNotEmpty() }?.joinToString(", "),
    )
    val linked = near.map { if (it.u == i) it.v else it.u }.distinct().sorted()
    val to = if (linked.isEmpty()) null else stringResource(R.string.cd_node_neighbours, linked.joinToString(", "))
    val action = if (model.picked == 0 || model.picked == i) stringResource(R.string.cd_node_select) else stringResource(if (model.sweep) R.string.cd_node_step else R.string.cd_node_link, model.picked)
    val c = geo.at(model.positions, i)
    val half = 24 * density
    Box(
        Modifier
            .offset { IntOffset((c.x - half).roundToInt(), (c.y - half).roundToInt()) }
            .size(48.dp)
            .testTag("node-$i")
            .semantics {
                contentDescription = (listOfNotNull(base, kind, side, to) + extra).joinToString(", ")
                role = Role.Button
                selected = model.picked == i
                if (model.enabled) onClick(action) {
                    if (model.picked != 0 && model.picked != i) onLink(model.picked, i) else onTap(i)
                    true
                }
            },
    )
}

/** Conversioni tra posizioni 0..1 e pixel, e ricerca di nodi e archi sotto il dito. */
internal class Geometry(val width: Float, val height: Float, val margin: Float, val radius: Float) {
    fun at(p: List<Point>, i: Int) = p[i - 1].let { Offset(margin + it.x * (width - 2 * margin), margin + it.y * (height - 2 * margin)) }
    fun toPoint(o: Offset) = Point(((o.x - margin) / (width - 2 * margin)).coerceIn(0f, 1f), ((o.y - margin) / (height - 2 * margin)).coerceIn(0f, 1f))

    fun nodeAt(p: List<Point>, o: Offset, hit: Float): Int =
        (1..p.size).minByOrNull { (at(p, it) - o).getDistance() }?.takeIf { (at(p, it) - o).getDistance() <= hit } ?: 0

    fun edgeAt(m: BoardModel, o: Offset, hit: Float): Edge? = m.edges
        .map { e -> e to (2..18).minOf { t -> (curve(m, e, 0f).point(t / 20f) - o).getDistance() } }
        .filter { it.second <= hit }.minByOrNull { it.second }?.first

    /** Arco come curva: dritto, oppure piegato se esiste anche il verso opposto. */
    fun curve(m: BoardModel, e: Edge, bend: Float): Curve {
        val a = at(m.positions, e.u)
        val b = at(m.positions, e.v)
        val d = b - a
        val l = max(1f, d.getDistance())
        val twin = m.shape.directed && Edge(e.v, e.u) in m.edges
        val k = (if (twin) min(radius * 1.6f, l * 0.22f) else 0f) + bend
        return Curve(a, Offset((a.x + b.x) / 2 - d.y / l * k, (a.y + b.y) / 2 + d.x / l * k), b)
    }
}

internal class Curve(val a: Offset, val c: Offset, val b: Offset) {
    fun point(t: Float) = a * ((1 - t) * (1 - t)) + c * (2 * t * (1 - t)) + b * (t * t)
}

private class BoardPainter(
    private val scope: DrawScope,
    private val m: BoardModel,
    private val geo: Geometry,
    private val p: Palette,
    private val measurer: TextMeasurer,
    private val locale: Locale,
) {
    private val r = geo.radius
    private val lit = m.evidence.edges.toSet()
    private val litNodes = m.evidence.nodes.toSet()

    fun background() = with(scope) {
        val c = p.faded(0.07f)
        val step = 26.dp.toPx()
        when (m.style) {
            BoardStyle.PLAIN -> Unit
            BoardStyle.DOTS -> {
                var y = step / 2
                while (y < size.height) {
                    var x = step / 2
                    while (x < size.width) { drawCircle(c, 2.dp.toPx(), Offset(x, y)); x += step }
                    y += step
                }
            }
            BoardStyle.GRID -> {
                var x = step / 2
                while (x < size.width) { drawLine(c, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx()); x += step }
                var y = step / 2
                while (y < size.height) { drawLine(c, Offset(0f, y), Offset(size.width, y), 1.dp.toPx()); y += step }
            }
            BoardStyle.WAVES -> {
                var y = step
                while (y < size.height) {
                    val path = Path().apply {
                        moveTo(0f, y)
                        var x = 0f
                        while (x < size.width) { relativeQuadraticTo(step / 2, -step / 2, step, 0f); relativeQuadraticTo(step / 2, step / 2, step, 0f); x += 2 * step }
                    }
                    drawPath(path, c, style = Stroke(2.dp.toPx()))
                    y += step
                }
            }
        }
    }

    fun projection() = with(scope) {
        for (e in m.evidence.projected) {
            val a = geo.at(m.positions, e.u)
            val b = geo.at(m.positions, e.v)
            val bow = min(size.width * 0.28f, kotlin.math.abs(b.y - a.y) * 0.4f + r)
            val path = Path().apply { moveTo(a.x, a.y); quadraticTo((a.x + b.x) / 2 + bow, (a.y + b.y) / 2, b.x, b.y) }
            drawPath(path, p.accent, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(1f, 9.dp.toPx()))))
        }
    }

    /**
     * Gli iperarchi: una macchia che collega i nodi a un centro con la sua lettera. Un contorno attorno ai nodi
     * racchiuderebbe anche chi non ne fa parte.
     */
    fun sets() = with(scope) {
        val taken = (1..m.shape.n).map { geo.at(m.positions, it) }.toMutableList()
        m.decor.sets.forEachIndexed { k, set ->
            if (set.isEmpty()) return@forEachIndexed
            if (m.decor.overGraph) return@forEachIndexed
            val at = set.map { geo.at(m.positions, it) }
            val mid = at.fold(Offset.Zero) { a, b -> a + b } / at.size.toFloat()
            val reach = min(size.width, size.height) * 0.16f
            val hub = (listOf(mid) + (0 until 8).flatMap { a -> listOf(0.5f, 1f).map { q -> mid + Offset(cos(a * PI.toFloat() / 4), sin(a * PI.toFloat() / 4)) * (reach * q) } })
                .map { Offset(it.x.coerceIn(r, size.width - r), it.y.coerceIn(r, size.height - r)) }
                .maxBy { q -> min(taken.minOf { (it - q).getDistance() }, 2.4f * r) - (q - mid).getDistance() * 0.15f }
            taken += hub
            val on = m.decor.active == k + 1
            val hue = p.set(k)
            val blob = Path().apply { for (q in at) { moveTo(hub.x, hub.y); lineTo(q.x, q.y) } }
            drawPath(blob, hue.copy(alpha = if (on) 0.62f else 0.34f), style = Stroke(r * (if (on) 1.5f else 1.1f), cap = StrokeCap.Round, join = StrokeJoin.Round))
            hubs += Triple(hub, k + 1, on)
        }
    }

    private val hubs = mutableListOf<Triple<Offset, Int, Boolean>>()

    /** Lettere di gruppi e iperarchi. */
    fun badges() = with(scope) {
        for ((at, k, on) in hubs) badge(letter(k), at, 10.5.dp.toPx(), if (on) p.primary else p.ink, p.onStrong)
        for (i in 1..m.shape.n) {
            val c = geo.at(m.positions, i)
            m.decor.groups.getOrNull(i - 1)?.takeIf { it > 0 }?.let { badge(letter(it), c + Offset(r * 0.85f, r * 0.8f), 9.dp.toPx(), p.ink, p.onStrong) }
            // Sopra un grafo gli insiemi si leggono dalle lettere: a destra, a sinistra, in alto.
            if (m.decor.overGraph) m.decor.sets.indices.filter { i in m.decor.sets[it] }.forEachIndexed { at, k ->
                val side = listOf(Offset(0.95f, 0.75f), Offset(-0.95f, 0.75f), Offset(0.95f, -0.75f), Offset(-0.95f, -0.75f))[at % 4]
                badge(letter(k + 1), c + side * r, 9.5.dp.toPx(), if (m.decor.active == k + 1) p.primary else p.ink, p.onStrong)
            }
            if (i in m.decor.blocked) lock(c + Offset(-r * 0.9f, -r * 0.8f))
            if (i in m.decor.spent) badge("…", c + Offset(-r * 0.9f, -r * 0.8f), 7.5.dp.toPx(), p.ground, p.ink, border = true)
            m.decor.before.getOrNull(i - 1)?.let { badge(letter(it), c + Offset(-r * 0.9f, -r * 0.8f), 7.5.dp.toPx(), p.ground, p.ink, border = true) }
        }
    }

    private fun lock(at: Offset) = with(scope) {
        val s = 6.5.dp.toPx()
        drawCircle(p.ground, s * 1.75f, at)
        drawArc(p.ink, 180f, 180f, false, Offset(at.x - s * 0.55f, at.y - s * 1.15f), Size(s * 1.1f, s * 1.4f), style = Stroke(2.dp.toPx()))
        drawRoundRect(p.ink, Offset(at.x - s, at.y - s * 0.4f), Size(s * 2, s * 1.5f), CornerRadius(2.dp.toPx()))
    }

    private fun badge(text: String, at: Offset, size: Float, fill: Color, ink: Color, border: Boolean = false) = with(scope) {
        drawCircle(fill, size, at)
        if (border) drawCircle(ink, size, at, style = Stroke(1.dp.toPx())) else drawCircle(p.ground, size, at, style = Stroke(1.5.dp.toPx()))
        val t = measurer.measure(text, TextStyle(fontFamily = AppFont, fontWeight = FontWeight.SemiBold, fontSize = (size * 1.3f).toSp(), color = ink))
        drawText(t, topLeft = Offset(at.x - t.size.width / 2f, at.y - t.size.height / 2f))
    }

    /** Quando è attivo ogni arco. L'etichetta è chiara: quella scura indica i passi. */
    fun times() = with(scope) {
        val busy = (1..m.shape.n).map { geo.at(m.positions, it) }.toMutableList()
        val size = 10.5.dp.toPx()
        for ((e, k) in m.decor.times) {
            val at = clear(e, busy, size)
            busy += at
            val on = e in lit
            drawCircle(if (on) p.accent else p.paper, size, at)
            drawCircle(if (on) p.accent else p.ink, size, at, style = Stroke(1.3.dp.toPx()))
            val t = measurer.measure("$k", TextStyle(fontFamily = AppFont, fontWeight = FontWeight.SemiBold, fontSize = 13.dp.toSp(), color = if (on) p.onStrong else p.ink))
            drawText(t, topLeft = Offset(at.x - t.size.width / 2f, at.y - t.size.height / 2f))
        }
    }

    /** Il punto di un arco dove un'etichetta copre meno. */
    private fun clear(e: Edge, busy: List<Offset>, size: Float): Offset {
        val c = geo.curve(m, e, 0f)
        val others = m.edges.filter { it != e }.map { o -> geo.curve(m, o, 0f) }
        return listOf(0.5f, 0.42f, 0.58f, 0.35f, 0.65f, 0.28f, 0.72f).map { c.point(it) }.maxBy { q ->
            val nodes = busy.minOf { (it - q).getDistance() }
            val lines = others.minOfOrNull { o -> (1..19).minOf { (o.point(it / 20f) - q).getDistance() } } ?: Float.MAX_VALUE
            min(nodes, 3 * size) + min(lines, 1.6f * size)
        }
    }

    /** Un arco evidenziato che ancora non c'è, come quello proposto da un aiuto: tratteggiato. */
    fun suggestion() = with(scope) {
        for (e in m.evidence.edges) if (e !in m.edges) {
            val a = geo.at(m.positions, e.u)
            val b = geo.at(m.positions, e.v)
            val dash = PathEffect.dashPathEffect(floatArrayOf(9.dp.toPx(), 8.dp.toPx()))
            drawLine(p.accent, a, b, 4.dp.toPx(), StrokeCap.Round, dash)
            if (m.shape.directed) {
                val d = (b - a) / max(1f, (b - a).getDistance())
                val tip = b - d * (r + 3.dp.toPx())
                val base = tip - d * 12.dp.toPx()
                val n = Offset(-d.y, d.x) * 7.dp.toPx()
                drawPath(Path().apply { moveTo(tip.x, tip.y); lineTo(base.x + n.x, base.y + n.y); lineTo(base.x - n.x, base.y - n.y); close() }, p.accent)
            }
        }
    }

    /** Coppie non collegate con il loro punteggio. */
    fun predictions() = with(scope) {
        val dash = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 7.dp.toPx()))
        for (e in m.evidence.pairValues.keys) if (e !in m.evidence.edges)
            drawLine(p.primary, geo.at(m.positions, e.u), geo.at(m.positions, e.v), 3.5.dp.toPx(), StrokeCap.Round, dash)
    }

    /** L'ordine in cui il cammino attraversa gli archi. Il numero si sposta lungo l'arco per non coprire altro. */
    fun steps() = with(scope) {
        val busy = (1..m.shape.n).map { geo.at(m.positions, it) }.toMutableList()
        val size = 9.5.dp.toPx()
        for ((e, k) in m.evidence.steps.entries.sortedBy { it.value }) {
            if (e !in m.edges) continue
            val at = clear(e, busy, size)
            busy += at
            drawCircle(p.accent, size, at)
            drawCircle(p.ground, size, at, style = Stroke(1.5.dp.toPx()))
            val t = measurer.measure("$k", TextStyle(fontFamily = AppFont, fontWeight = FontWeight.SemiBold, fontSize = 12.dp.toSp(), color = p.onStrong))
            drawText(t, topLeft = Offset(at.x - t.size.width / 2f, at.y - t.size.height / 2f))
        }
    }

    /** Facce riempite: il poligono dei loro nodi, sopra lo sfondo e sotto gli archi. */
    fun faces() = with(scope) {
        if (!m.decor.faces) return@with
        m.decor.sets.forEachIndexed { k, set ->
            if (set.size < 3) return@forEachIndexed
            val at = set.map { geo.at(m.positions, it) }
            val mid = at.fold(Offset.Zero) { a, b -> a + b } / at.size.toFloat()
            // In ordine attorno al centro, altrimenti il contorno si incrocia.
            val round = at.sortedBy { atan2(it.y - mid.y, it.x - mid.x) }
            drawPath(Path().apply { round.forEachIndexed { i, q -> if (i == 0) moveTo(q.x, q.y) else lineTo(q.x, q.y) }; close() }, p.set(k).copy(alpha = if (m.decor.active == k + 1) 0.6f else 0.34f))
        }
    }

    /** Il segno di ogni legame. Quelli già decisi hanno il fondo scuro. */
    fun signs() = with(scope) {
        val size = 9.5.dp.toPx()
        val busy = (1..m.shape.n).map { geo.at(m.positions, it) }.toMutableList()
        for ((e, hostile) in m.decor.signs) {
            val at = clear(e, busy, size)
            busy += at
            val firm = e in m.decor.fixed
            badge(if (hostile) "−" else "+", at, size, if (firm) p.ink else p.paper, if (firm) p.onStrong else if (hostile) p.accent else p.ink, border = !firm)
        }
    }

    /** Capacità e unità spinte. */
    fun flows() = with(scope) {
        val busy = (1..m.shape.n).map { geo.at(m.positions, it) }.toMutableList()
        for ((e, text) in m.decor.flows) clear(e, busy, 13.dp.toPx()).let { busy += it; tag(text, it) }
    }

    /** Scritte sotto i nodi: carico e limite, mezzi archi rimasti. Se c'è già un valore stanno di lato. */
    fun labels() = with(scope) {
        for ((i, text) in m.decor.labels) {
            val c = geo.at(m.positions, i)
            val taken = i in m.evidence.nodeValues
            tag(text, Offset(c.x, if ((c.y + r * 2.4f < size.height) != taken) c.y + r * 1.6f else c.y - r * 1.6f))
        }
    }

    fun edge(e: Edge, bend: Float) = with(scope) {
        val on = e in lit
        val firm = e in m.decor.strong
        // Nemici e strato B si riconoscono dal tratteggio, non solo dal colore.
        val hostile = m.decor.signs[e] == true
        val layer = m.decor.layers[e] ?: 0
        if (!m.gone(e) && !m.shape.directed && (hostile || layer >= 2)) {
            val q = geo.curve(m, e, bend)
            val hue = if (on || hostile) p.accent else p.primary
            val dash = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 7.dp.toPx()))
            if (layer != 3) return@with drawLine(hue, q.a, q.b, (if (on) 6.dp else 4.dp).toPx(), StrokeCap.Butt, dash)
            // In entrambi gli strati: una linea piena e una tratteggiata, affiancate.
            val side = (q.b - q.a).let { Offset(-it.y, it.x) / max(1f, it.getDistance()) } * 3.5.dp.toPx()
            drawLine(if (on) p.accent else p.faded(0.8f), q.a + side, q.b + side, 3.dp.toPx())
            return@with drawLine(hue, q.a - side, q.b - side, 4.dp.toPx(), StrokeCap.Butt, dash)
        }
        val color = if (on) p.accent else if (firm) p.primary else p.faded(if (m.decor.strong.isEmpty()) 0.8f else 0.5f)
        val w = (if (firm) 8.dp else if (on) 5.5.dp else 3.dp).toPx()
        val c = geo.curve(m, e, bend)
        if (m.gone(e)) {
            drawLine(p.faded(0.3f), c.a, c.b, 2.dp.toPx(), StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 7.dp.toPx())))
            if (e in m.cut && e !in m.evidence.steps) cross(c.point(0.5f), 7.dp.toPx())
            return@with
        }
        if (!m.shape.directed) {
            drawPath(Path().apply { moveTo(c.a.x, c.a.y); quadraticTo(c.c.x, c.c.y, c.b.x, c.b.y) }, color, style = Stroke(w, cap = StrokeCap.Round))
            return@with
        }
        val dir = (c.b - c.c).let { it / max(1f, it.getDistance()) }
        val tip = c.b - dir * (r + 3.dp.toPx())
        val head = 11.dp.toPx()
        val base = tip - dir * head
        val normal = Offset(-dir.y, dir.x) * (if (on) 7.dp else 5.5.dp).toPx()
        drawPath(Path().apply { moveTo(c.a.x, c.a.y); quadraticTo(c.c.x, c.c.y, base.x, base.y) }, color, style = Stroke(w * 0.9f))
        drawPath(
            Path().apply {
                moveTo(tip.x, tip.y)
                lineTo(base.x + normal.x, base.y + normal.y)
                lineTo(base.x - normal.x, base.y - normal.y)
                close()
            },
            color, style = Fill,
        )
    }

    /** L'elastico teso dal nodo al dito: più è lungo, più si assottiglia. */
    fun band(from: Int, to: Offset, snapped: Boolean) = with(scope) {
        val a = geo.at(m.positions, from)
        val stretch = ((to - a).getDistance() / size.minDimension).coerceIn(0f, 1f)
        drawLine(p.primary, a, to, (5f - 2.5f * stretch).dp.toPx(), StrokeCap.Round)
        if (snapped) drawCircle(p.primary, r * 1.4f, to, style = Stroke(3.dp.toPx()))
        else drawCircle(p.primary, 5.dp.toPx(), to)
    }

    private fun cross(at: Offset, s: Float) = with(scope) {
        for (k in listOf(1f, -1f)) drawLine(p.accent, at - Offset(s, s * k), at + Offset(s, s * k), 3.dp.toPx(), StrokeCap.Round)
    }

    fun node(i: Int, lift: Float, gaze: Offset?, blink: Boolean, lifted: Boolean) = with(scope) {
        val home = geo.at(m.positions, i)
        val c = home + Offset(0f, lift - if (lifted) r * 0.25f else 0f)
        val square = m.shape.sideA.isNotEmpty() && i !in m.shape.sideA
        val group = m.evidence.groups.indexOfFirst { i in it }
        val d = m.decor
        val full = i in d.sources || i in d.chosen
        val fill = when {
            i in d.chosen -> p.primary
            i in d.sources -> p.accent
            i in d.blocked -> androidx.compose.ui.graphics.lerp(p.paper, p.ink, 0.25f)
            group >= 0 -> p.group(group)
            d.groups.isNotEmpty() -> p.group(d.groups[i - 1])
            d.opinions.isNotEmpty() -> lerp(p.group(1), p.group(2), (d.opinions[i - 1] / 100).toFloat().coerceIn(0f, 1f))
            i in m.shape.typeB -> p.group(1)
            else -> p.paper
        }
        val hot = i in litNodes
        fun body(at: Offset, color: Color, grow: Float = 0f, stroke: Stroke? = null) {
            val q = r * 0.92f + grow
            if (square) drawRoundRect(color, at - Offset(q, q), Size(2 * q, 2 * q), CornerRadius(r * 0.35f + grow), style = stroke ?: Fill)
            else drawCircle(color, r + grow, at, style = stroke ?: Fill)
        }
        if (i in m.removed) {
            body(c, p.ground)
            body(c, p.faded(0.35f), stroke = Stroke(1.8.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx()))))
            number(i, c, r * 0.95f)
            return@with cross(c + Offset(r * 0.8f, -r * 0.8f), r * 0.3f)
        }
        body(home + Offset(0f, r * (if (lifted) 0.35f else 0.18f)), Color.Black.copy(alpha = if (p.dark) 0.4f else 0.12f))
        if (m.picked == i) body(c, p.primary, r * 0.35f, Stroke(4.dp.toPx()))
        ears(c)
        body(c, fill)
        body(c, if (hot) p.accent else p.ink, stroke = Stroke((if (hot) 3.5.dp else 1.8.dp).toPx()))
        // Il secondo tipo si riconosce anche senza colore: ha un doppio anello.
        if (i in m.shape.typeB) body(c, if (hot) p.accent else p.ink, -5.dp.toPx(), Stroke(1.5.dp.toPx()))
        if (full) number(i, c, r * 0.95f, p.onStrong) else face(i, c, gaze, blink)
    }

    private fun ears(c: Offset) = with(scope) {
        when (m.look) {
            NodeLook.CAT -> for (s in listOf(-1f, 1f)) {
                val ear = Path().apply {
                    moveTo(c.x + s * r * 0.95f, c.y - r * 0.35f)
                    lineTo(c.x + s * r * 0.82f, c.y - r * 1.38f)
                    lineTo(c.x + s * r * 0.2f, c.y - r * 0.9f)
                    close()
                }
                drawPath(ear, p.group(2))
                drawPath(ear, p.ink, style = Stroke(2.5.dp.toPx()))
            }
            NodeLook.ROBOT -> {
                drawLine(p.ink, c - Offset(0f, r), c - Offset(0f, r * 1.35f), 2.5.dp.toPx())
                drawCircle(p.group(2), r * 0.17f, c - Offset(0f, r * 1.42f))
                drawCircle(p.ink, r * 0.17f, c - Offset(0f, r * 1.42f), style = Stroke(2.dp.toPx()))
                for (s in listOf(-1f, 1f)) drawLine(p.ink, c + Offset(s * r * 1.12f, -r * 0.2f), c + Offset(s * r * 1.12f, r * 0.2f), 4.dp.toPx(), StrokeCap.Round)
            }
            NodeLook.CROWN -> {
                val k = Path().apply {
                    moveTo(c.x - r * 0.6f, c.y - r * 0.75f)
                    lineTo(c.x - r * 0.7f, c.y - r * 1.4f)
                    lineTo(c.x - r * 0.3f, c.y - r * 1.1f)
                    lineTo(c.x, c.y - r * 1.5f)
                    lineTo(c.x + r * 0.3f, c.y - r * 1.1f)
                    lineTo(c.x + r * 0.7f, c.y - r * 1.4f)
                    lineTo(c.x + r * 0.6f, c.y - r * 0.75f)
                    close()
                }
                drawPath(k, p.star)
                drawPath(k, p.ink, style = Stroke(2.dp.toPx()))
            }
            NodeLook.PLAIN, NodeLook.FACE -> Unit
        }
    }

    private fun number(i: Int, at: Offset, size: Float, color: Color = p.ink) = with(scope) {
        val label = measurer.measure("$i", TextStyle(fontFamily = AppFont, fontWeight = FontWeight.SemiBold, fontSize = size.toSp(), color = color))
        drawText(label, topLeft = Offset(at.x - label.size.width / 2f, at.y - label.size.height / 2f))
    }

    private fun face(i: Int, c: Offset, gaze: Offset?, blink: Boolean) = with(scope) {
        if (m.look == NodeLook.PLAIN) return@with number(i, c, r * 0.95f)
        val look = gaze?.let { g ->
            val a = atan2(g.y - c.y, g.x - c.x)
            Offset(cos(a), sin(a) * 0.7f) * (r * 0.09f)
        } ?: Offset.Zero
        val eye = Offset(r * 0.32f, -r * 0.42f)
        for (s in listOf(-1f, 1f)) {
            val at = Offset(c.x + s * eye.x, c.y + eye.y) + look
            when {
                m.happy -> drawArc(p.ink, 180f, 180f, false, at - Offset(r * 0.14f, r * 0.08f), Size(r * 0.28f, r * 0.26f), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                blink -> drawLine(p.ink, at - Offset(r * 0.12f, 0f), at + Offset(r * 0.12f, 0f), 2.dp.toPx(), StrokeCap.Round)
                else -> drawCircle(p.ink, r * 0.115f, at)
            }
        }
        number(i, c + Offset(0f, r * 0.28f), r * 0.85f)
    }

    /** Valori delle centralità accanto a nodi e archi. */
    fun values() = with(scope) {
        val shown = m.decor.opinions.withIndex().associate { (i, x) -> i + 1 to x } + m.decor.values + m.evidence.nodeValues
        for ((i, x) in shown) {
            val c = geo.at(m.positions, i)
            val below = c.y + r * 2.4f < size.height
            tag(decimal(x, locale), Offset(c.x, if (below) c.y + r * 1.75f else c.y - r * 1.75f))
        }
        for ((e, x) in m.evidence.edgeValues) tag(decimal(x, locale), geo.curve(m, e, 0f).point(0.5f))
        for ((e, x) in m.evidence.pairValues) tag(decimal(x, locale), geo.at(m.positions, e.u) * 0.55f + geo.at(m.positions, e.v) * 0.45f)
    }

    private fun tag(text: String, at: Offset) = with(scope) {
        val t = measurer.measure(text, TextStyle(fontFamily = AppFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = p.onStrong, shadow = Shadow.None))
        val pad = Offset(5.dp.toPx(), 1.dp.toPx())
        val s = Size(t.size.width + 2 * pad.x, t.size.height + 2 * pad.y)
        val o = Offset((at.x - s.width / 2).coerceIn(0f, max(0f, size.width - s.width)), (at.y - s.height / 2).coerceIn(0f, max(0f, size.height - s.height)))
        drawRoundRect(p.ink, o, s, CornerRadius(s.height / 2))
        drawText(t, topLeft = o + pad)
    }
}
