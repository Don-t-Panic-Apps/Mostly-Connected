package com.dontpanicapps.graphsudoku.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dontpanicapps.graphsudoku.engine.Metric
import com.dontpanicapps.graphsudoku.ui.theme.Honey
import com.dontpanicapps.graphsudoku.ui.theme.LocalPalette
import kotlin.math.max

/** Pulsante spesso, che si schiaccia quando lo premi. */
@Composable
fun ChunkyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    strong: Boolean = false,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val p = LocalPalette.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val drop by animateDpAsState(if (pressed || !enabled) 1.dp else 4.dp, label = "drop")
    val shape = RoundedCornerShape(16.dp)
    Box(modifier.alpha(if (enabled) 1f else 0.45f).clickable(source, null, enabled, role = Role.Button, onClick = onClick)) {
        Box(Modifier.matchParentSize().padding(top = 4.dp).background(if (strong) p.faded(0.45f) else p.ink, shape))
        Row(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp)
                .offset(y = 4.dp - drop)
                .heightIn(min = 48.dp)
                .background(if (strong) p.ink else p.paper, shape)
                .border(2.dp, p.ink, shape)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val ink = if (strong) p.onStrong else p.ink
            if (icon != null) Icon(icon, null, Modifier.size(20.dp), tint = ink)
            Text(text, color = ink, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
        }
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
            .background(if (active) p.ink else p.paper)
            .border(2.dp, p.ink, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, Modifier.size(22.dp), tint = if (active) p.onStrong else p.ink) }
}

@Composable
fun Sheet(modifier: Modifier = Modifier, padding: Dp = 16.dp, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPalette.current
    Column(
        modifier.fillMaxWidth().background(p.paper, RoundedCornerShape(20.dp)).padding(padding),
        verticalArrangement = Arrangement.spacedBy(8.dp), content = content,
    )
}

/** Tre stelle: piene quelle ottenute, vuote le altre. */
@Composable
fun StarRow(count: Int, size: Dp, modifier: Modifier = Modifier, ink: Color = LocalPalette.current.ink, gold: Boolean = false) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(size / 8)) {
        for (i in 1..3) StarIcon(i <= count, size, ink, gold)
    }
}

@Composable
fun StarIcon(on: Boolean, size: Dp, ink: Color = LocalPalette.current.ink, gold: Boolean = true) {
    Box(Modifier.size(size)) {
        Icon(AppIcons.Star, null, Modifier.size(size).alpha(if (on) 1f else 0.25f), tint = ink)
        if (on && gold) Icon(AppIcons.Star, null, Modifier.align(Alignment.Center).size(size * 0.68f), tint = Honey)
    }
}

private class Glyph(nodes: String, edges: String, val hotNodes: String = "", hotEdges: String = "", val arrows: Boolean = false, val squares: String = "") {
    val nodes = nodes.split(' ').map { it.split(',').let { (x, y) -> Offset(x.toFloat() / 10, y.toFloat() / 10) } }
    val edges = edges.split(' ').filter { it.isNotEmpty() }.map { it[0].digitToInt() to it[1].digitToInt() }
    val hot = hotEdges.split(' ').filter { it.isNotEmpty() }.map { it[0].digitToInt() to it[1].digitToInt() }.toSet()
}

/** Ogni metrica ha un piccolo grafo che la racconta. */
private fun glyph(m: Metric): Glyph = when (m) {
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
    Metric.DIRECTED -> Glyph("0,9 10,1", "01", hotEdges = "01", arrows = true)
    Metric.DIRECTED_PATH -> Glyph("0,9 5,2 10,9", "01 12", "02", "01 12", arrows = true)
    Metric.STRONG_COMPONENTS -> Glyph("5,0 0,9 10,9", "01 12 20", "012", arrows = true)
    Metric.RECIPROCITY -> Glyph("0,3 10,3 0,8 10,8", "01 32", hotEdges = "01 32", arrows = true)
    Metric.ACYCLIC -> Glyph("5,0 0,5 10,5 5,10", "01 02 13 23", arrows = true)
    Metric.BIPARTITE -> Glyph("1,1 1,9 9,1 9,9", "02 03 13", squares = "23")
    Metric.FOUR_CYCLES -> Glyph("1,1 1,9 9,1 9,9", "02 03 12 13", hotEdges = "02 03 12 13", squares = "23")
    Metric.PROJECTION -> Glyph("1,1 1,9 9,5", "02 12 01", hotEdges = "01", squares = "2")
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
            val c = if (e in g.hot) p.accent else p.ink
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
            val c = if (i.digitToChar() in g.hotNodes) p.accent else p.ink
            if (i.digitToChar() in g.squares) drawRoundRect(c, at(i) - Offset(r, r), Size(2 * r, 2 * r), CornerRadius(r * 0.3f))
            else {
                drawCircle(c, r, at(i))
                if (c == p.ink) drawCircle(p.paper, r * 0.5f, at(i))
            }
            if (c == p.accent) drawCircle(p.ink, r * 1.25f, at(i), style = Stroke(r * 0.35f))
        }
    }
}
