package com.dontpanicapps.mostlyconnected.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.dontpanicapps.mostlyconnected.R
import com.dontpanicapps.mostlyconnected.content.Content
import com.dontpanicapps.mostlyconnected.engine.ConstraintType
import com.dontpanicapps.mostlyconnected.engine.Level
import com.dontpanicapps.mostlyconnected.engine.Play
import com.dontpanicapps.mostlyconnected.game.Decor
import com.dontpanicapps.mostlyconnected.game.Point
import com.dontpanicapps.mostlyconnected.game.Progress
import com.dontpanicapps.mostlyconnected.game.Unlock
import com.dontpanicapps.mostlyconnected.ui.ActionButton
import com.dontpanicapps.mostlyconnected.ui.AppIcons
import com.dontpanicapps.mostlyconnected.ui.AppViewModel
import com.dontpanicapps.mostlyconnected.ui.Ed
import com.dontpanicapps.mostlyconnected.ui.arrival.ArrivalWorlds
import com.dontpanicapps.mostlyconnected.ui.IconTile
import com.dontpanicapps.mostlyconnected.ui.Mood
import com.dontpanicapps.mostlyconnected.ui.StarRow
import com.dontpanicapps.mostlyconnected.ui.UiState
import com.dontpanicapps.mostlyconnected.ui.texts
import com.dontpanicapps.mostlyconnected.ui.theme.LocalPalette
import com.dontpanicapps.mostlyconnected.ui.theme.capped
import com.dontpanicapps.mostlyconnected.ui.theme.LocalReducedMotion
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * La forma di un mondo racconta il suo tema. [extra] sono archi di sfondo, [squares] i livelli
 * disegnati come quadrati. Un mondo senza forma propria usa [Default].
 */
private class WorldShape(points: String, extra: String = "", val arrows: Boolean = false, val squares: Set<Int> = emptySet()) {
    val points = points.split(' ').map { p -> p.split(',').let { (x, y) -> Point(x.toFloat() / 100, y.toFloat() / 100) } }
    val extra = extra.split(' ').filter { it.isNotEmpty() }.map { e -> e.split('-').let { (a, b) -> a.toInt() to b.toInt() } }
}

private val Default = WorldShape("12,6 50,2 88,10 78,30 42,28 12,42 32,60 70,56 90,76 52,94")

private val Shapes = listOf(
    Default,
    // Cammini: una strada lunga, con le scorciatoie in vista.
    WorldShape("8,4 38,8 68,2 94,16 74,34 40,32 8,44 24,68 60,62 88,90", "1-6 3-5 5-9 7-8"),
    // Cicli e percorsi: un disegno a penna continua che torna vicino all'inizio.
    WorldShape("50,50 22,24 6,52 24,80 50,96 76,80 94,52 78,24 62,2 38,4", "10-2 8-1 1-4 1-6 10-8"),
    // Struttura: triangoli uniti da ponti.
    WorldShape("50,2 14,16 86,16 50,36 14,56 50,64 86,52 86,80 14,86 50,98", "1-3 2-4 5-7 4-6 8-10 7-9"),
    // Centralità: una spirale verso il centro, dove sta la prova finale.
    WorldShape("50,2 82,12 97,38 90,68 66,92 34,92 10,68 3,38 18,12 50,50", "1-10 2-10 3-10 4-10 5-10 6-10 7-10 8-10"),
    // Affinità e legami: due gruppi fitti uniti da un legame solo.
    WorldShape("22,2 6,20 34,16 14,40 46,36 58,60 88,56 66,80 94,82 78,98", "1-3 2-4 3-5 1-4 2-3 6-8 7-9 8-10 7-8 9-10 6-7"),
    // Amici e nemici: due schieramenti divisi da una linea.
    WorldShape("30,2 8,18 34,34 10,52 36,66 64,40 90,24 68,8 92,60 66,92", "1-3 2-4 3-5 6-7 7-8 7-9 9-10"),
    // Resilienza: un anello doppio, con sempre un'altra strada.
    WorldShape("50,2 86,16 96,48 84,80 50,96 16,80 4,48 14,16 40,34 60,62", "8-1 9-1 9-7 10-3 10-5 9-2 10-6"),
    // Nuclei e crolli: anelli concentrici, dal bordo al centro.
    WorldShape("50,2 90,20 94,62 62,94 20,86 4,46 26,20 66,34 60,66 40,48", "1-7 2-8 3-9 4-9 5-10 8-10 7-10"),
    // Previsioni: due sponde e i legami che mancano.
    WorldShape("12,4 40,18 84,6 66,36 92,54 52,58 10,46 26,76 66,82 90,98", "2-4 1-7 3-5 6-8 5-9 2-7 6-9"),
    // Diretti: un anello di frecce.
    WorldShape("28,4 62,2 90,18 94,46 82,74 54,92 22,86 5,60 12,30 48,46", arrows = true),
    // Motivi: tre triangoli di frecce.
    WorldShape("30,2 8,24 52,24 74,8 92,32 62,48 26,50 8,76 48,76 78,94", arrows = true),
    // Bipartiti: due colonne, tondi e quadrati.
    WorldShape("16,4 84,4 16,27 84,27 16,50 84,50 16,73 84,73 16,96 84,96", "1-4 3-6 5-8 7-10 2-5 4-7", squares = setOf(2, 4, 6, 8, 10)),
    // Colori e flussi: tubi che si dividono e si riuniscono.
    WorldShape("6,50 28,18 28,82 50,50 50,8 50,94 72,24 72,76 94,38 94,66", "1-3 2-5 3-6 4-7 4-8 5-7 6-8 7-9 8-10"),
    // Matrici: una griglia, con la diagonale in evidenza.
    WorldShape("12,6 50,6 88,6 88,36 50,36 12,36 12,66 50,66 88,66 88,96", "1-6 2-5 3-4 4-9 5-8 6-7 1-5 5-9"),
    // Modelli di rete: un anello con due scorciatoie.
    WorldShape("50,2 82,12 97,36 92,64 72,88 42,96 16,84 4,58 8,30 26,10", "1-10 1-6 3-8"),
    // Vista da vicino: un centro e ciò che ha intorno.
    WorldShape("50,48 50,8 84,22 94,56 74,88 38,92 10,72 6,36 24,14 4,2", "1-3 1-4 1-5 1-6 1-7 1-8 1-9 2-10"),
    // Comunità: tre gruppi fitti e pochi legami tra loro.
    WorldShape("22,4 6,24 38,26 62,42 94,40 78,62 52,60 22,72 6,92 40,96", "1-3 4-6 5-7 4-7 8-10 5-6"),
    // Algoritmi: triangoli che condividono un lato, come le k-clique.
    WorldShape("12,4 40,14 14,30 44,40 72,26 90,50 62,60 84,82 52,86 24,96", "1-3 2-4 4-7 5-7 6-8 7-9 2-5 7-8"),
    // Contagi: onde che si allargano da un punto.
    WorldShape("50,50 34,38 66,36 72,62 40,68 12,54 20,16 62,8 94,26 90,90", "1-3 1-4 1-5 2-7 3-8 4-10"),
    // Soglie: gradini, ognuno più alto del precedente.
    WorldShape("8,96 26,96 26,76 46,76 46,54 66,54 66,32 86,32 86,8 60,8", "1-3 3-5 5-7 7-9"),
    // Opinioni: due schieramenti che si avvicinano.
    WorldShape("8,4 92,8 14,26 84,30 26,46 72,50 36,66 62,70 50,84 50,98", "1-3 2-4 3-5 4-6 5-7 6-8"),
    // Folle e piattaforme: una fila che si piega tutta dalla stessa parte.
    WorldShape("6,10 24,6 42,12 60,8 78,16 92,34 82,54 60,62 36,70 12,90", "1-3 2-4 3-5 4-6 5-7 6-8 7-9"),
    // Reti nel tempo: una linea che va avanti, senza ritorni.
    WorldShape("8,4 44,6 84,4 92,28 54,32 14,38 10,64 48,66 88,68 60,94", arrows = true),
    // Comunità nel tempo: due gruppi che si uniscono e poi si dividono.
    WorldShape("10,4 32,14 88,4 66,16 50,34 50,54 28,72 10,92 70,72 90,94", "2-5 3-4 6-9 1-2"),
    // Reti a strati: due piani, uniti da passaggi.
    WorldShape("8,20 36,8 66,14 92,4 78,30 72,72 92,56 58,64 30,60 6,76", "1-10 2-9 3-8 4-7 1-3 6-8"),
    // Ipergrafi: insiemi che si sovrappongono.
    WorldShape("30,4 8,22 34,36 58,20 86,28 74,52 46,58 18,72 40,94 78,88", "1-3 3-4 4-6 3-7 6-7 7-9 6-10 8-9"),
    // Facce e buchi: triangoli attorno a un vuoto.
    WorldShape("50,2 20,14 38,34 6,46 30,64 14,90 50,96 66,68 88,84 94,40", "1-3 2-4 3-5 4-6 5-7 6-7 7-9 8-10 1-10 3-8"),
)

/** Il viaggio: un mondo per pagina. Funziona con qualsiasi numero di mondi. */
@Composable
fun JourneyScreen(state: UiState, vm: AppViewModel, padding: PaddingValues) {
    val p = LocalPalette.current
    // Si vedono solo i mondi aperti, più una pagina che dice come aprire il prossimo.
    val open = state.progress.openWorlds
    val here = open.lastOrNull { Unlock.World(it).key in state.progress.fresh } ?: state.progress.current?.let { Content.worldOf(it) } ?: open.last()
    val pager = rememberPagerState(initialPage = open.indexOf(here).coerceAtLeast(0)) { open.size + 1 }
    val scope = rememberCoroutineScope()
    fun go(page: Int) { scope.launch { pager.animateScrollToPage(page.coerceIn(0, open.size)) } }

    Column(Modifier.fillMaxSize().background(p.ground).padding(padding).testTag("journey"), horizontalAlignment = Alignment.CenterHorizontally) {
        WorldStrip(state.progress, open, pager.currentPage, ::go)
        HorizontalPager(pager, Modifier.weight(1f)) { page ->
            if (page < open.size) WorldPage(open[page], state, vm, page == pager.currentPage) else MoreWorlds(state.progress)
        }
    }
}

/** I mondi aperti come nodi di una catena: quello scelto è più grande, i completati sono pieni. L'ultimo nodo è quello che verrà. */
@Composable
private fun WorldStrip(progress: Progress, open: List<Int>, page: Int, go: (Int) -> Unit) {
    val p = LocalPalette.current
    val worlds = open.size
    val scroll = rememberScrollState()
    val step = with(LocalDensity.current) { 48.dp.toPx() }
    LaunchedEffect(page) { scroll.animateScrollTo(max(0f, (page - 2) * step).roundToInt()) }
    Row(Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconTile(AppIcons.Back, stringResource(R.string.journey_previous), { go(page - 1) }, enabled = page > 0)
        Row(Modifier.weight(1f).horizontalScroll(scroll), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            for (i in 0..worlds) {
                val here = i < worlds
                val done = here && Content.worlds[open[i] - 1].levels.all { progress.solved(it.id) }
                val name = stringResource(if (here) worldName(open[i]) else if (progress.nextWorld != null) R.string.journey_next_world else R.string.journey_more)
                val on = i == page
                Box(
                    Modifier.size(width = 40.dp, height = 48.dp).clickable(role = Role.Tab) { go(i) }
                        .semantics { contentDescription = name; selected = on },
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.fillMaxSize().clearAndSetSemantics { }) {
                        val line = if (here) p.primary else p.faded(0.25f)
                        if (i > 0) drawLine(line, Offset(0f, center.y), center, 2.5.dp.toPx())
                        if (i < worlds) drawLine(if (i + 1 < worlds) p.primary else p.faded(0.25f), center, Offset(size.width, center.y), 2.5.dp.toPx())
                        val r = (if (on) 12.dp else 7.dp).toPx()
                        drawCircle(if (on) p.sun else if (done) p.primary else p.ground, r, center)
                        drawCircle(if (here || on) p.primary else p.faded(0.35f), r, center, style = androidx.compose.ui.graphics.drawscope.Stroke(2.5.dp.toPx()))
                    }
                }
            }
        }
        IconTile(AppIcons.Forward, stringResource(R.string.journey_next), { go(page + 1) }, enabled = page < worlds)
    }
}

@Composable
private fun WorldPage(world: Int, state: UiState, vm: AppViewModel, visible: Boolean) {
    val p = LocalPalette.current
    val progress = state.progress
    val levels = Content.worlds[world - 1].levels
    val current = progress.current?.takeIf { Content.worldOf(it) == world }?.let { id -> levels.indexOfFirst { it.id == id } } ?: -1
    var chosen by rememberSaveable(world, current) { mutableIntStateOf(if (current >= 0) current else 0) }
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val graph = (maxHeight - 248.dp).coerceIn(290.dp, 560.dp)
        Column(
            Modifier.widthIn(max = 640.dp).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row {
                Text(stringResource(R.string.journey_world, world), Modifier.weight(1f), color = p.primary, style = MaterialTheme.typography.labelMedium)
                Text(stringResource(R.string.journey_progress, progress.worldStars(world), 3 * levels.size), color = p.ink, style = MaterialTheme.typography.labelMedium)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(worldName(world)), Modifier.weight(1f), color = p.ink, style = MaterialTheme.typography.displaySmall, fontSize = capped(30), maxLines = 1)
                if (world in ArrivalWorlds) IconTile(AppIcons.Play, stringResource(R.string.arrive_again), { vm.watchArrival(world) }, Modifier.testTag("arrival-again"))
            }
            Text(stringResource(worldAbout(world)), color = p.ink, style = MaterialTheme.typography.bodyLarge)
            WorldGraph(world, progress, current, chosen, visible, graph) { chosen = it }
            LevelPanel(world, chosen, progress, vm)
        }
    }
}

@Composable
private fun WorldGraph(world: Int, progress: Progress, current: Int, chosen: Int, visible: Boolean, height: Dp, onChoose: (Int) -> Unit) {
    val p = LocalPalette.current
    val still = LocalReducedMotion.current
    val levels = Content.worlds[world - 1].levels
    val shape = Shapes.getOrElse(world - 1) { Default }
    val node = 48.dp
    // Ed arriva saltando dal livello precedente; intanto l'arco appena conquistato si disegna.
    val hop = remember(world, current) { Animatable(if (still || current < 1) 1f else 0f) }
    LaunchedEffect(visible, current) { if (visible && hop.value < 1f) hop.animateTo(1f, tween(900, 250, FastOutSlowInEasing)) }

    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 26.dp).height(height)) {
        val density = LocalDensity.current
        val w = with(density) { (maxWidth - node).toPx() }
        val h = with(density) { (this@BoxWithConstraints.maxHeight - node).toPx() }
        val half = with(density) { node.toPx() / 2 }
        fun corner(i: Int) = shape.points[i].let { Offset(it.x * w, it.y * h) }
        fun at(i: Int) = corner(i) + Offset(half, half)
        Canvas(Modifier.fillMaxSize().clearAndSetSemantics { }) {
            for ((a, b) in shape.extra) drawLine(p.faded(0.13f), at(a - 1), at(b - 1), 2.dp.toPx(), StrokeCap.Round)
            for (i in 0 until levels.size - 1) {
                val a = at(i)
                val d = at(i + 1) - a
                val solved = progress.solved(levels[i].id)
                drawLine(p.faded(0.32f), a, a + d, 2.5.dp.toPx(), StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(1f, 9.dp.toPx())))
                val t = if (!solved) 0f else if (i + 1 == current) hop.value else 1f
                if (t > 0f) drawLine(p.primary, a, a + d * t, 5.dp.toPx(), StrokeCap.Round)
                if (shape.arrows) {
                    val u = d / max(1f, d.getDistance())
                    val tip = a + d / 2f + u * 8.dp.toPx()
                    val n = Offset(-u.y, u.x) * 7.dp.toPx()
                    val base = tip - u * 13.dp.toPx()
                    drawPath(Path().apply { moveTo(tip.x, tip.y); lineTo(base.x + n.x, base.y + n.y); lineTo(base.x - n.x, base.y - n.y); close() }, if (t > 0.6f) p.primary else p.faded(0.4f))
                }
            }
        }
        levels.forEachIndexed { i, l ->
            LevelNode(
                l.id, i + 1, progress, current == i, chosen == i, i + 1 in shape.squares, i == levels.lastIndex,
                Modifier.offset { corner(i).let { IntOffset(it.x.roundToInt(), it.y.roundToInt()) } }.size(node),
            ) { onChoose(i) }
        }
        if (progress.settings.mascot && current >= 0) {
            val size = 56.dp
            Ed(
                if (hop.value < 1f) Mood.HAPPY else Mood.IDLE, size,
                Modifier.offset {
                    val t = hop.value
                    val from = corner(if (current > 0) current - 1 else 0)
                    val to = corner(current)
                    val o = from + (to - from) * t
                    val arc = 4 * t * (1 - t) * 36.dp.toPx()
                    IntOffset((o.x + half - size.toPx() / 2).roundToInt(), (o.y - size.toPx() * 0.86f - arc).roundToInt())
                },
            )
        }
    }
}

@Composable
private fun LevelNode(
    id: String, number: Int, progress: Progress, current: Boolean, chosen: Boolean, square: Boolean, boss: Boolean, modifier: Modifier, onClick: () -> Unit,
) {
    val p = LocalPalette.current
    val open = progress.isOpen(id)
    val stars = progress.stars[id] ?: 0
    val shape = if (square) RoundedCornerShape(14.dp) else CircleShape
    val status = when {
        stars > 0 -> pluralStringResource(R.plurals.stars, stars, stars)
        open -> stringResource(R.string.cd_level_open)
        else -> stringResource(R.string.cd_level_locked)
    }
    val label = stringResource(R.string.cd_level, stringResource(worldName(Content.worldOf(id))), number, status)
    Column(
        modifier
            .then(if (chosen) Modifier.border(3.dp, p.sun, shape).padding(5.dp) else Modifier.padding(2.dp))
            .clip(shape)
            .background(if (stars > 0) p.primary else p.paper)
            .border(if (current) 3.dp else 1.5.dp, if (open) p.primary else p.faded(0.35f), shape)
            .testTag("level-$id")
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label; selected = chosen },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        val color = if (stars > 0) p.onStrong else if (open) p.primary else p.faded(0.65f)
        if (boss) Icon(AppIcons.Flag, null, Modifier.size(18.dp), tint = color)
        else Text("$number", Modifier.clearAndSetSemantics { }, color = color, style = MaterialTheme.typography.titleMedium, fontSize = capped(16), lineHeight = capped(19))
        if (stars > 0) StarRow(stars, 8.dp, tint = p.onStrong)
    }
}

@Composable
private fun levelSummary(l: Level): String = when (l.play) {
    Play.BUILD -> stringResource(R.string.journey_size, l.shape.n, l.maxEdges)
    Play.TRACE -> stringResource(if (l.setting.times.isEmpty()) R.string.journey_trace else R.string.journey_timed)
    Play.ATTACK -> stringResource(R.string.journey_attack)
    Play.PREDICT -> stringResource(R.string.journey_predict)
    Play.COLOUR -> stringResource(if (l.constraints.any { it.type == ConstraintType.PROPER }) R.string.journey_colours else if (l.constraints.any { it.type == ConstraintType.FACTIONS }) R.string.journey_factions else R.string.journey_colour)
    Play.SELECT -> stringResource(
        when {
            !l.cutsEdges -> R.string.journey_select
            l.constraints.any { it.type == ConstraintType.STRONG_CLOSURE } -> R.string.journey_strong
            l.constraints.any { it.type == ConstraintType.LAYERS_CONNECTED } -> R.string.journey_split
            l.constraints.any { it.type in Decor.SIGNED } -> R.string.journey_signs
            else -> R.string.journey_edges
        },
    )
    Play.ORDER -> stringResource(R.string.journey_order)
    Play.HYPER -> stringResource(if (l.constraints.any { it.type == ConstraintType.COMPLEX }) R.string.journey_faces else if (l.given.isEmpty()) R.string.journey_hyper else R.string.journey_cliques)
    Play.MATRIX -> stringResource(R.string.journey_matrix)
    Play.READ -> stringResource(R.string.journey_read)
}

/** Cosa aspettarsi dal livello scelto, prima di entrarci. */
@Composable
private fun LevelPanel(world: Int, index: Int, progress: Progress, vm: AppViewModel) {
    val p = LocalPalette.current
    val levels = Content.worlds[world - 1].levels
    val level = levels[index]
    val open = progress.isOpen(level.id)
    val fresh = level.metrics.filter { it !in progress.seen }
    Row(
        Modifier.fillMaxWidth().padding(top = 18.dp).background(p.paper, RoundedCornerShape(20.dp)).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (index == levels.lastIndex) stringResource(R.string.journey_boss) else stringResource(R.string.journey_level, index + 1), color = p.ink, style = MaterialTheme.typography.titleMedium)
                progress.stars[level.id]?.let { StarRow(it, 15.dp) }
            }
            Text(levelSummary(level), color = p.ink, style = MaterialTheme.typography.bodyMedium)
            when {
                !open -> Text(stringResource(R.string.journey_locked, index), color = p.ink, style = MaterialTheme.typography.bodyMedium)
                fresh.isNotEmpty() -> Text(
                    stringResource(R.string.journey_new, fresh.map { stringResource(it.texts.title) }.joinToString(", ")),
                    color = p.primary, style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        ActionButton(stringResource(R.string.journey_play), { vm.play(level.id) }, Modifier.width(104.dp).testTag("play-level"), strong = true, enabled = open)
    }
}

@Composable
private fun MoreWorlds(progress: Progress) {
    val p = LocalPalette.current
    val next = progress.nextWorld
    Column(
        Modifier.fillMaxSize().padding(28.dp).testTag("next-world"), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        if (progress.settings.mascot) Ed(Mood.THINK, 170.dp)
        Text(stringResource(if (next == null) R.string.journey_more else R.string.journey_next_world), color = p.ink, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Text(
            next?.let { (world, left) -> pluralStringResource(R.plurals.journey_next_world_about, left, left, stringResource(worldName(world - 1))) } ?: stringResource(R.string.journey_more_about),
            Modifier.widthIn(max = 340.dp), color = p.ink, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
    }
}
