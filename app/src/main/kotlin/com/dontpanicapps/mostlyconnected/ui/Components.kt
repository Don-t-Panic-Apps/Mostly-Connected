package com.dontpanicapps.mostlyconnected.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dontpanicapps.mostlyconnected.engine.Metric
import com.dontpanicapps.mostlyconnected.ui.theme.LocalPalette
import kotlin.math.max

/** Pulsante: pieno per l'azione principale, a contorno per le altre. */
@Composable
fun ActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    strong: Boolean = false,
    enabled: Boolean = true,
) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier
            .alpha(if (enabled) 1f else 0.4f)
            .heightIn(min = 50.dp)
            .clip(shape)
            .background(if (strong) p.primary else p.paper)
            .border(1.dp, if (strong) p.primary else p.line, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, color = if (strong) p.onStrong else p.ink, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

@Composable
fun IconTile(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, active: Boolean = false) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier
            .size(48.dp)
            .alpha(if (enabled) 1f else 0.35f)
            .clip(shape)
            .background(if (active) p.primary else p.paper)
            .border(1.dp, p.line, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, Modifier.size(22.dp), tint = if (active) p.onStrong else p.ink) }
}

@Composable
fun Sheet(modifier: Modifier = Modifier, padding: Dp = 16.dp, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPalette.current
    Column(
        modifier.fillMaxWidth().background(p.paper, RoundedCornerShape(18.dp)).padding(padding),
        verticalArrangement = Arrangement.spacedBy(8.dp), content = content,
    )
}

/** Tre stelle: piene quelle ottenute, sbiadite le altre. */
@Composable
fun StarRow(count: Int, size: Dp, modifier: Modifier = Modifier, tint: Color = LocalPalette.current.star) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(size / 8)) {
        for (i in 1..3) StarIcon(i <= count, size, tint)
    }
}

@Composable
fun StarIcon(on: Boolean, size: Dp, tint: Color = LocalPalette.current.star) {
    val p = LocalPalette.current
    Icon(AppIcons.Star, null, Modifier.size(size), tint = if (on) tint else tint.copy(alpha = 0.3f).takeIf { tint != p.star } ?: p.faded(0.22f))
}

private class Glyph(nodes: String, edges: String, val hotNodes: String = "", hotEdges: String = "", val arrows: Boolean = false, val squares: String = "") {
    val nodes = nodes.split(' ').map { it.split(',').let { (x, y) -> Offset(x.toFloat() / 10, y.toFloat() / 10) } }
    val edges = edges.split(' ').filter { it.isNotEmpty() }.map { it[0].digitToInt() to it[1].digitToInt() }
    val hot = hotEdges.split(' ').filter { it.isNotEmpty() }.map { it[0].digitToInt() to it[1].digitToInt() }.toSet()
}

/** Ogni metrica ha un piccolo grafo che la racconta. */
private fun glyph(m: Metric): Glyph = if (m.note) glyph(m.opener) else when (m) {
    Metric.EDGES -> Glyph("1,8 9,2", "01", hotEdges = "01")
    Metric.DEGREE -> Glyph("5,5 1,1 9,1 5,10", "01 02 03", "0", "01 02 03")
    Metric.DENSITY -> Glyph("1,1 9,1 9,9 1,9", "01 12 23 30 02 13", hotEdges = "01 12 02")
    Metric.COMPONENTS -> Glyph("1,2 4,8 7,2 9,8", "01 23", "01")
    Metric.SHORTEST_PATH -> Glyph("0,5 5,5 10,5 5,0", "01 12 03 32", "02", "01 12")
    Metric.PATH -> Glyph("0,8 2,1 6,5 8,0 10,8", "01 12 23 34 04", "04", "01 12 23 34")
    Metric.SHORTEST_COUNT -> Glyph("0,5 5,0 5,10 10,5", "01 13 02 23", "03", "01 13 02 23")
    Metric.ECCENTRICITY -> Glyph("0,5 5,5 10,5 5,0", "01 12 13", "0", "01 12")
    Metric.DIAMETER -> Glyph("0,9 3,3 7,7 10,1", "01 12 23", "03", "01 12 23")
    Metric.TRIANGLES -> Glyph("5,1 0,9 10,9", "01 12 02", hotEdges = "01 12 02")
    Metric.CLUSTERING -> Glyph("5,1 0,9 10,9", "01 12 02", "0", "12")
    Metric.BRIDGE -> Glyph("0,1 0,9 3,5 7,5 10,1 10,9", "01 02 12 23 34 35 45", hotEdges = "23")
    Metric.ARTICULATION -> Glyph("0,1 0,9 5,5 10,1 10,9", "01 02 12 23 24 34", "2")
    Metric.DEGREE_CENTRALITY -> Glyph("5,5 0,2 5,0 10,2 2,10 8,10", "01 02 03 04 05", "0")
    Metric.CLOSENESS -> Glyph("5,5 0,5 10,5 2,0 8,10", "01 02 03 04", "0", "01 02 03 04")
    Metric.BETWEENNESS -> Glyph("5,5 0,1 0,9 10,1 10,9", "01 02 03 04", "0", "01 04")
    Metric.EDGE_BETWEENNESS -> Glyph("3,5 7,5 0,0 0,10 10,0 10,10", "01 20 30 14 15", hotEdges = "01")
    Metric.AVERAGE_DEGREE -> Glyph("0,8 3,3 6,7 10,2", "01 12 23", "12")
    Metric.HARMONIC -> Glyph("5,5 1,1 9,1 0,10 10,10", "01 02", "0", "01 02")
    Metric.PAGERANK -> Glyph("5,5 0,1 10,1 0,10 10,10", "10 20 30 40", "0", arrows = true)
    Metric.CYCLE -> Glyph("5,0 10,4 8,10 2,10 0,4", "01 12 23 34 40", hotEdges = "01 12 23 34 40")
    Metric.TREE -> Glyph("5,0 2,5 8,5 0,10 4,10 8,10", "01 02 13 14 25", "0")
    Metric.EULER -> Glyph("5,0 1,4 9,4 1,10 9,10", "01 02 12 13 24 34 14 23", "34", "01 02 13 24")
    Metric.HAMILTON -> Glyph("1,1 9,1 9,9 1,9 5,5", "01 12 23 30 04 24", "4", "01 12 23 04")
    Metric.HOMOPHILY -> Glyph("1,1 1,9 5,5 9,1 9,9", "01 12 02 34 23", "34", "34")
    Metric.TIE_STRENGTH -> Glyph("1,5 9,5 5,0 5,10", "01 02 12 03 13", hotEdges = "01")
    Metric.CLOSURE -> Glyph("5,1 0,9 10,9", "01 02 12", hotEdges = "12")
    Metric.ASSORTATIVITY -> Glyph("2,1 2,7 6,4 10,1 10,9 6,10", "01 12 02 45", "012")
    Metric.EDGE_FAULTS -> Glyph("1,1 9,1 9,9 1,9", "01 12 23 30", hotEdges = "01 23")
    Metric.NODE_FAULTS -> Glyph("0,5 5,1 5,9 10,5", "01 02 13 23", "12")
    Metric.ATTACK -> Glyph("5,5 0,1 0,9 10,1 10,9", "13 24", "0")
    Metric.COMMON_NEIGHBOURS -> Glyph("0,5 10,5 5,1 5,9", "02 12 03 13", "23")
    Metric.JACCARD -> Glyph("1,3 9,3 5,3 1,10 9,10", "02 12 03 14", "2", "02 12")
    Metric.PREFERENTIAL -> Glyph("3,5 7,5 0,1 0,9 10,1 10,9", "02 03 14 15", "01")
    Metric.ADAMIC_ADAR -> Glyph("0,4 10,4 5,0 5,7 2,10 8,10", "02 12 03 13 34 35", "2", "02 12")
    Metric.DIRECTED -> Glyph("0,9 10,1", "01", hotEdges = "01", arrows = true)
    Metric.DIRECTED_PATH -> Glyph("0,9 5,2 10,9", "01 12", "02", "01 12", arrows = true)
    Metric.STRONG_COMPONENTS -> Glyph("5,0 0,9 10,9", "01 12 20", "012", arrows = true)
    Metric.RECIPROCITY -> Glyph("0,3 10,3 0,8 10,8", "01 32", hotEdges = "01 32", arrows = true)
    Metric.ACYCLIC -> Glyph("5,0 0,5 10,5 5,10", "01 02 13 23", arrows = true)
    Metric.BIPARTITE -> Glyph("1,1 1,9 9,1 9,9", "02 03 13", squares = "23")
    Metric.FOUR_CYCLES -> Glyph("1,1 1,9 9,1 9,9", "02 03 12 13", hotEdges = "02 03 12 13", squares = "23")
    Metric.PROJECTION -> Glyph("1,1 1,9 9,5", "02 12 01", hotEdges = "01", squares = "2")
    Metric.STRONG_TIES -> Glyph("0,9 5,1 10,9 5,6", "01 12 02 13", hotEdges = "01 12")
    Metric.PARTITION -> Glyph("0,1 0,9 4,5 7,5 10,1 10,9", "01 02 12 34 35 45", "012")
    Metric.CONDUCTANCE -> Glyph("0,1 0,9 4,5 7,5 10,1 10,9", "01 02 12 23 34 35 45", "012", "23")
    Metric.MODULARITY -> Glyph("0,1 0,9 4,5 7,5 10,1 10,9", "01 02 12 23 34 35 45", hotEdges = "01 02 12 34 35 45")
    Metric.GIRVAN_NEWMAN -> Glyph("1,1 1,9 9,1 9,9", "01 23", "01")
    Metric.RANDOM_GRAPH -> Glyph("2,0 9,2 10,8 4,10 0,5", "02 14 23")
    Metric.DEGREE_DISTRIBUTION -> Glyph("5,5 5,0 0,3 1,10 9,10 10,3", "01 02 03 04 05", "12345")
    Metric.AVERAGE_DISTANCE -> Glyph("0,8 4,3 7,7 10,2", "01 12 23", hotEdges = "01 12 23")
    Metric.SMALL_WORLD -> Glyph("5,0 10,4 8,10 2,10 0,4", "01 12 23 34 40 02", hotEdges = "02")
    Metric.ATTACHMENT -> Glyph("7,5 10,0 10,10 6,10 0,5", "01 02 03 40", "0", "40")
    Metric.SPREADING -> Glyph("5,5 1,1 9,1 1,9 9,9", "01 02 03 04", "0", "01 02 03 04", arrows = true)
    Metric.IMMUNITY -> Glyph("0,5 5,5 10,1 10,9", "12 13", "0")
    Metric.THRESHOLD -> Glyph("5,5 0,1 0,9 10,1 10,9", "01 02 03 04", "12", "01 02")
    Metric.BLOCKING -> Glyph("0,5 4,5 7,1 10,5 7,9", "01 12 23 34 41 24", "1234", "12 23 34 41")
    Metric.VOTER -> Glyph("0,5 10,5", "01", "0", "01", arrows = true)
    Metric.MAJORITY -> Glyph("5,8 0,2 5,0 10,2", "10 20 30", "123", arrows = true)
    Metric.BOUNDED_CONFIDENCE -> Glyph("0,5 5,5 10,5", "01 21", "1", "01 21", arrows = true)
    Metric.TIMED_PATH -> Glyph("0,9 3,3 7,7 10,1", "01 12 23", "03", "01 12 23", arrows = true)
    Metric.BEST_TIMED -> Glyph("0,5 5,0 10,5 3,10 7,10", "01 12 03 34 42", "02", "01 12", arrows = true)
    Metric.INFLUENCE -> Glyph("0,5 5,1 5,9 10,1 10,9", "01 02 13", "0123", "01 02 13", arrows = true)
    Metric.MATCHING -> Glyph("1,1 1,9 9,1 9,9", "02 13 12", hotEdges = "02")
    Metric.EVENTS -> Glyph("0,1 0,9 5,5 10,5", "02 12 23", "3", "02 12", arrows = true)
    Metric.SMOOTHNESS -> Glyph("0,3 5,3 10,3 0,8 5,8 10,8", "03 14 25", "25", "25")
    Metric.HYPEREDGE -> Glyph("5,5 5,0 0,9 10,9", "01 02 03", "123", squares = "0")
    Metric.HYPER_OVERLAP -> Glyph("2,5 8,5 0,0 5,1 5,9 10,10", "02 03 04 13 14 15", "34", "03 04 13 14", squares = "01")
    Metric.CLIQUE_PROJECTION -> Glyph("5,6 5,0 0,10 10,10", "12 23 13", hotEdges = "12 23 13", squares = "0")
    Metric.HYPER_DISTANCE -> Glyph("0,3 3,8 5,3 7,8 10,3", "01 12 23 34", hotEdges = "01 12 23 34", squares = "024")
    Metric.ADJACENCY -> Glyph("1,1 5,1 9,1 1,5 5,5 9,5 1,9 5,9 9,9", "", "1357", squares = "012345678")
    Metric.MATRIX_READING -> Glyph("1,1 5,1 9,1 1,5 5,5 9,5 1,9 5,9 9,9", "34 45", "345", "34 45", squares = "012345678")
    Metric.BLOCK_FORM -> Glyph("1,1 4,1 1,4 4,4 7,7 10,7 7,10 10,10", "", "01234567", squares = "01234567")
    Metric.WALKS -> Glyph("0,8 5,2 10,8", "01 12", "02", "01 12", arrows = true)
    Metric.KATZ -> Glyph("5,5 1,3 9,3 0,9 3,10 7,10 10,9", "01 02 13 14 25 26", "0", "01 02")
    Metric.LAPLACIAN -> Glyph("1,1 5,1 9,1 1,5 5,5 9,5 1,9 5,9 9,9", "", "048", squares = "012345678")
    Metric.SPECTRAL -> Glyph("0,3 3,0 4,5 7,5 8,10 10,7", "01 12 02 23 34 45 35", "012", "23")
    Metric.K_CLIQUE -> Glyph("0,8 3,1 5,8 8,1 10,8", "01 12 02 13 23 34 24", "1", "01 12 02 13 23")
    Metric.LABEL_PROPAGATION -> Glyph("5,5 5,0 0,5 5,10 10,5", "10 20 30 40", "123", "10 20 30", arrows = true)
    Metric.PING_PONG -> Glyph("0,3 10,3 0,7 10,7", "01 32", "03", "01 32", arrows = true)
    Metric.LOUVAIN -> Glyph("0,1 0,6 4,3 10,9", "01 12 02 32", "012", "32", arrows = true)
    Metric.MUTUAL_INFORMATION -> Glyph("1,1 1,5 1,9 9,1 9,5 9,9", "03 14 25", "024", "03 14 25")
    Metric.RECOVERY -> Glyph("0,5 5,5 10,5", "01 12", "1", "01", arrows = true)
    Metric.REINFECTION -> Glyph("0,5 5,1 10,5 5,9", "01 12 23 30", "1", "01 12 23 30", arrows = true)
    Metric.THRESHOLD_NODE -> Glyph("1,10 1,8 5,10 5,7 5,4 9,10 9,7 9,4 9,1", "", "1348", squares = "02567")
    Metric.THRESHOLD_PARITY -> Glyph("0,5 3,2 3,8 7,5 10,1 10,5 10,9", "01 02 34 35 36", "0", "01 02", squares = "3")
    Metric.THRESHOLD_TIME -> Glyph("0,1 4,1 4,5 8,5 8,9 10,9", "01 12 23 34 45", hotEdges = "01 12 23 34 45")
    Metric.BLOCKED -> Glyph("0,5 5,5 10,5", "01 12", "02", squares = "1")
    Metric.COORDINATION -> Glyph("5,1 0,3 10,3 0,8 10,6 5,10", "01 02 13 24 05", "3")
    Metric.SZNAJD -> Glyph("3,5 7,5 0,1 0,9 10,1 10,9", "01 02 03 14 15", "01", "01")
    Metric.TEMPORAL_DEGREE -> Glyph("0,5 3,5 5,5 7,5 10,5 5,0", "01 12 23 34 15 25 35", "5", "15 25 35")
    Metric.INCIDENCE -> Glyph("1,1 5,1 1,4 5,4 1,7 5,7 1,10 5,10 9,4 9,7", "", "024579", squares = "01234567")
    Metric.LINE_GRAPH -> Glyph("1,2 5,8 9,2", "01 12", hotEdges = "01 12", squares = "012")
    Metric.SIMPLICIAL -> Glyph("5,0 0,9 10,9 2,4 8,4 5,9", "03 31 04 42 15 52", "012", squares = "345")
    Metric.SPAN -> Glyph("0,6 10,6 2,1 8,1", "01 02 23 31", hotNodes = "01", hotEdges = "02 23 31")
    Metric.BALANCE -> Glyph("5,1 0,9 10,9", "01 12 02", hotNodes = "0", hotEdges = "12")
    Metric.FACTIONS -> Glyph("1,1 1,9 9,1 9,9", "01 23 02 13", hotNodes = "01", hotEdges = "01 23")
    Metric.FRUSTRATION -> Glyph("5,0 0,5 10,5 5,10", "01 02 12 13 23", hotNodes = "12", hotEdges = "12")
    Metric.K_CORE -> Glyph("4,3 8,6 3,9 0,0 10,0", "01 12 02 03 14", hotNodes = "012", hotEdges = "01 12 02")
    Metric.CORENESS -> Glyph("5,5 2,2 8,2 5,9 0,10", "01 02 12 03 34", hotNodes = "0", hotEdges = "01 02 12")
    Metric.OVERLOAD -> Glyph("0,5 5,5 10,1 10,9", "01 12 13", hotNodes = "01", hotEdges = "12 13")
    Metric.TRIAD -> Glyph("0,9 5,1 10,9", "10 12", hotNodes = "1", hotEdges = "10 12", arrows = true)
    Metric.FEED_FORWARD -> Glyph("0,9 5,1 10,9", "01 12 02", hotNodes = "2", hotEdges = "02", arrows = true)
    Metric.FEEDBACK -> Glyph("0,9 5,1 10,9", "01 12 20", hotEdges = "01 12 20", arrows = true)
    Metric.COLOURING -> Glyph("5,0 0,5 10,5 5,10", "01 02 13 23", hotNodes = "03")
    Metric.CHROMATIC -> Glyph("5,1 0,9 10,9", "01 12 02", hotNodes = "1")
    Metric.PAIRING -> Glyph("1,1 9,1 1,9 9,9", "01 23 02 13", hotEdges = "01 23")
    Metric.FLOW -> Glyph("0,5 5,1 5,9 10,5", "01 02 13 23", hotNodes = "03", hotEdges = "01 13", arrows = true)
    Metric.MIN_CUT -> Glyph("0,5 4,1 4,9 10,5", "01 02 13 23", hotNodes = "0", hotEdges = "13 23", arrows = true)
    Metric.CONFIGURATION -> Glyph("5,5 0,2 10,2 5,10", "01 02 03", hotNodes = "0")
    Metric.GREEDY -> Glyph("0,9 4,6 9,1 0,2 10,9", "01 12 03 14", hotNodes = "2", hotEdges = "01 12", arrows = true)
    Metric.EGO -> Glyph("5,5 0,1 0,7 10,1 10,7", "01 02 03 04 12 34", hotNodes = "0", hotEdges = "12 34")
    Metric.Q_VOTER -> Glyph("0,1 0,9 10,5", "02 12", hotNodes = "01", hotEdges = "02 12", arrows = true)
    Metric.HERDING -> Glyph("0,5 3,5 6,5 9,5 10,1", "01 12 23", hotNodes = "012", hotEdges = "01 12 23", arrows = true)
    Metric.FEED -> Glyph("0,5 4,5 10,5", "01", hotNodes = "01", hotEdges = "01", arrows = true)
    Metric.COEVOLVING -> Glyph("0,9 5,1 10,9", "01 02", hotNodes = "02", hotEdges = "02")
    Metric.MULTIPLEX -> Glyph("1,1 9,1 1,9 9,9", "01 23 02 13", hotNodes = "01", hotEdges = "01")
    Metric.LAYER_PATH -> Glyph("0,2 5,2 5,8 10,8", "01 12 23", hotNodes = "03", hotEdges = "01 12 23")
    Metric.MUTUAL -> Glyph("1,1 9,1 5,5 1,9 9,9", "01 02 12 34 23", hotNodes = "012", hotEdges = "01 02 12")
    Metric.COMPLEX -> Glyph("5,1 0,9 10,9 5,6", "01 12 02 03 13 23", hotEdges = "01 12 02")
    Metric.FACES -> Glyph("0,9 4,1 8,9 10,2", "01 12 02 13 23", hotEdges = "01 12 02 13 23")
    Metric.HOLES -> Glyph("5,0 10,5 5,10 0,5", "01 12 23 30", hotEdges = "01 12 23 30")
    else -> error("Misura senza icona: $m")
}

@Composable
fun MetricIcon(metric: Metric, size: Dp, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val g = remember(metric) { glyph(metric) }
    Canvas(modifier.size(size)) {
        val r = this.size.minDimension * 0.105f
        val inner = this.size.minDimension - 2.6f * r
        fun at(i: Int) = Offset(1.3f * r + g.nodes[i].x * inner, 1.3f * r + g.nodes[i].y * inner)
        val w = r * 0.62f
        for (e in g.edges) {
            val c = if (e in g.hot) p.primary else p.faded(0.75f)
            val a = at(e.first)
            val b = at(e.second)
            if (g.arrows) {
                val d = (b - a).let { it / max(1f, it.getDistance()) }
                val tip = b - d * r * 1.3f
                val base = tip - d * r * 1.7f
                val n = Offset(-d.y, d.x) * r * 1.1f
                drawLine(c, a, base, w)
                drawPath(Path().apply { moveTo(tip.x, tip.y); lineTo(base.x + n.x, base.y + n.y); lineTo(base.x - n.x, base.y - n.y); close() }, c)
            } else drawLine(c, a, b, if (e in g.hot) w * 1.5f else w, StrokeCap.Round)
        }
        for (i in g.nodes.indices) {
            val c = if (i.digitToChar() in g.hotNodes) p.primary else p.ink
            if (i.digitToChar() in g.squares) drawRoundRect(c, at(i) - Offset(r, r), Size(2 * r, 2 * r), CornerRadius(r * 0.3f))
            else {
                drawCircle(c, r, at(i))
                if (c == p.ink) drawCircle(p.paper, r * 0.5f, at(i))
            }
        }
    }
}
