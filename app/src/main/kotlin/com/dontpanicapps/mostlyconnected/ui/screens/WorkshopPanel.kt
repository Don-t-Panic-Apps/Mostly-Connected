package com.dontpanicapps.mostlyconnected.ui.screens

import com.dontpanicapps.mostlyconnected.engine.Steps
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dontpanicapps.mostlyconnected.R
import com.dontpanicapps.mostlyconnected.engine.Metrics
import com.dontpanicapps.mostlyconnected.engine.Layers
import com.dontpanicapps.mostlyconnected.engine.Signed
import com.dontpanicapps.mostlyconnected.engine.Communities
import com.dontpanicapps.mostlyconnected.engine.Evidence
import com.dontpanicapps.mostlyconnected.engine.Graph
import com.dontpanicapps.mostlyconnected.engine.Hypergraph
import com.dontpanicapps.mostlyconnected.engine.Level
import com.dontpanicapps.mostlyconnected.engine.Marks
import com.dontpanicapps.mostlyconnected.engine.Matrices
import com.dontpanicapps.mostlyconnected.engine.Metric
import com.dontpanicapps.mostlyconnected.engine.Play
import com.dontpanicapps.mostlyconnected.engine.Setting
import com.dontpanicapps.mostlyconnected.game.Bench
import com.dontpanicapps.mostlyconnected.game.Decor
import com.dontpanicapps.mostlyconnected.game.LabTool
import com.dontpanicapps.mostlyconnected.game.MatrixView
import com.dontpanicapps.mostlyconnected.game.Splitter
import com.dontpanicapps.mostlyconnected.game.Unlock
import com.dontpanicapps.mostlyconnected.game.Spread
import com.dontpanicapps.mostlyconnected.game.Workshop
import com.dontpanicapps.mostlyconnected.game.letter
import com.dontpanicapps.mostlyconnected.ui.AppIcons
import com.dontpanicapps.mostlyconnected.ui.AppViewModel
import com.dontpanicapps.mostlyconnected.ui.IconTile
import com.dontpanicapps.mostlyconnected.ui.UiState
import com.dontpanicapps.mostlyconnected.ui.board.Board
import com.dontpanicapps.mostlyconnected.ui.board.BoardModel
import com.dontpanicapps.mostlyconnected.ui.decimal
import com.dontpanicapps.mostlyconnected.ui.theme.LocalPalette

@get:StringRes
val LabTool.title: Int
    get() = when (this) {
        LabTool.MEASURES -> R.string.tool_measures
        LabTool.MATRICES -> R.string.tool_matrices
        LabTool.COMMUNITIES -> R.string.tool_communities
        LabTool.CONTAGION -> R.string.tool_contagion
        LabTool.OPINIONS -> R.string.tool_opinions
        LabTool.TIME -> R.string.tool_time
        LabTool.ALGORITHMS -> R.string.tool_algorithms
        LabTool.SIGNS -> R.string.tool_signs
        LabTool.COLLAPSE -> R.string.tool_collapse
        LabTool.LAYERS -> R.string.tool_layers
        LabTool.HYPERGRAPHS -> R.string.tool_hypergraphs
    }

/** Le modalità del laboratorio già aperte. Le altre non compaiono: si annunciano quando arrivano. */
@Composable
fun ToolRow(state: UiState, vm: AppViewModel) {
    val open = LabTool.entries.filter { it.isOpen(state.progress) }
    if (open.size == 1) return Note(R.string.tools_later)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (t in open) {
            val into = remember { BringIntoViewRequester() }
            if (state.lab.bench.tool == t) LaunchedEffect(t) { into.bringIntoView() }
            Choice(
                stringResource(t.title), state.lab.bench.tool == t, Modifier.bringIntoViewRequester(into).testTag("tool-$t"),
                fresh = Unlock.Tool(t).key in state.progress.fresh && state.lab.bench.tool != t,
            ) { vm.labTool(t) }
        }
    }
}

@Composable
private fun Line(name: String, value: String) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth().heightIn(min = 36.dp).padding(horizontal = 8.dp).semantics(mergeDescendants = true) { }, verticalAlignment = Alignment.CenterVertically) {
        Text(name, Modifier.weight(1f), color = p.ink, style = MaterialTheme.typography.bodyLarge)
        Text(value, color = p.ink, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
internal fun Note(@StringRes text: Int) = Text(stringResource(text), Modifier.padding(horizontal = 8.dp), color = LocalPalette.current.faded(0.85f), style = MaterialTheme.typography.bodyMedium)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Choices(content: @Composable () -> Unit) =
    FlowRow(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { content() }

private fun ratio(r: com.dontpanicapps.mostlyconnected.engine.Reading.Ratio) = com.dontpanicapps.mostlyconnected.ui.ratio(r.p, r.q)

/** Tavola e comandi delle modalità diverse dalle misure. */
@Composable
fun ColumnScope.WorkshopPanel(state: UiState, vm: AppViewModel) {
    val p = LocalPalette.current
    val lab = state.lab
    val b = lab.bench
    val n = lab.shape.n
    val g = remember(lab.shape, lab.edges) { Graph(lab.shape, lab.edges) }
    val sick = remember(g, b.seeds, b.step, b.spread) { Workshop.infected(g, b) }
    val arrivals = remember(n, b.times, b.source) { Workshop.arrivals(n, b) }
    val hyper = b.tool == LabTool.HYPERGRAPHS
    val camps = remember(g, b.hostile) { Signed.best(n, g.edges(), b.hostile) }
    val falls = remember(g, b.broken, b.margin) { Workshop.falls(g, b) }
    val layers = remember(g, b.second, b.both) { Workshop.layers(lab.edges, b) }
    val mutual = remember(g, b.second, b.both) { Layers.mutual(n, layers).first().takeIf { it.size > 1 }.orEmpty() }
    val steps = remember(g, b.algorithm, b.source, b.tool) { if (b.tool == LabTool.ALGORITHMS) Steps.of(b.algorithm, g, b.source) else emptyList() }
    val decor = when (b.tool) {
        LabTool.MEASURES, LabTool.MATRICES -> Decor()
        LabTool.COMMUNITIES -> Decor(groups = Workshop.groups(n, b))
        LabTool.CONTAGION -> Decor(chosen = sick.first - b.seeds, sources = sick.first.intersect(b.seeds), removed = sick.second)
        LabTool.OPINIONS -> Decor(groups = Workshop.opinions(n, b))
        LabTool.TIME -> Decor(times = b.times, sources = setOf(b.source), chosen = arrivals.keys)
        LabTool.SIGNS -> Decor(signs = lab.edges.associateWith { it in b.hostile }, groups = camps.second)
        LabTool.COLLAPSE -> Decor(sources = setOf(b.broken), removed = falls.filterValues { it <= b.step }.keys - b.broken, labels = Workshop.loads(g).zip(Workshop.limits(g, b)).withIndex().associate { (i, x) -> i + 1 to "${x.first}/${x.second}" })
        LabTool.LAYERS -> Decor(layers = layers, chosen = mutual.toSet())
        LabTool.HYPERGRAPHS -> Decor(sets = b.sets, active = b.active)
        LabTool.ALGORITHMS -> decorOf(steps[b.step.coerceIn(steps.indices)])
    }.copy(oneTap = hyper)
    if (hyper) {
        val holder = remember(n) { Level("lab", com.dontpanicapps.mostlyconnected.engine.Shape(n), 99, emptyList(), emptyList(), Play.HYPER, setting = Setting(groups = Bench.SETS)) }
        SetChips(holder, Marks(sets = b.sets), b.active) { k -> vm.labBench { it.copy(active = k) } }
    }
    // Con il dito si trascina sempre un arco; con i tocchi bisogna scegliere cosa fare.
    if (!hyper && b.tool != LabTool.MATRICES) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for ((draw, name) in listOf(false to (if (b.tool.onEdges) R.string.lab_act_edges else R.string.lab_act), true to R.string.lab_draw))
            Choice(stringResource(name), b.drawing == draw, Modifier.weight(1f).testTag("lab-draw-$draw")) { vm.labBench { it.copy(drawing = draw) } }
    }
    Board(
        BoardModel(
            // Nell'ipergrafo gli archi della rete non c'entrano: si nascondono, senza perderli.
            lab.shape, if (hyper) emptyList() else lab.edges, lab.positions, lab.picked, if (b.tool == LabTool.TIME) Evidence(nodeValues = arrivals.mapValues { it.value.toDouble() }) else if (steps.isNotEmpty()) evidenceOf(steps[b.step.coerceIn(steps.indices)]) else Evidence(),
            look = state.progress.settings.look, style = state.progress.settings.board, decor = decor,
        ),
        onTap = vm::labTap, onLink = { u, v -> if (!hyper) vm.labLink(u, v) }, onMove = vm::labMove, modifier = Modifier.weight(1f).fillMaxWidth(),
    )
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        IconTile(AppIcons.Minus, stringResource(R.string.lab_fewer), { vm.labShape(lab.shape.kind, n - 1) }, enabled = n > 3)
        IconTile(AppIcons.Plus, stringResource(R.string.lab_more), { vm.labShape(lab.shape.kind, n + 1) }, enabled = n < 10)
        Text(stringResource(R.string.lab_nodes, n), Modifier.weight(1f), color = p.ink, style = MaterialTheme.typography.labelLarge)
        IconTile(AppIcons.Undo, stringResource(R.string.undo), vm::labUndo, enabled = lab.undo.isNotEmpty() && !hyper)
        IconTile(AppIcons.Arrange, stringResource(R.string.arrange), vm::labArrange)
        IconTile(AppIcons.Dice, stringResource(R.string.lab_random), vm::labRandom, enabled = !hyper)
    }
    Column(
        Modifier.fillMaxWidth().fillMaxHeight(when (b.tool) { LabTool.MATRICES -> 0.52f; LabTool.ALGORITHMS -> 0.48f; else -> 0.42f }).background(p.paper, RoundedCornerShape(18.dp)).verticalScroll(rememberScrollState()).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        when (b.tool) {
            LabTool.MEASURES -> Unit
            LabTool.ALGORITHMS -> AlgorithmPanel(steps, state, vm)
            LabTool.MATRICES -> {
                Choices {
                    for ((v, name) in listOf(MatrixView.ADJACENCY to R.string.lab_view_a, MatrixView.SQUARE to R.string.lab_view_a2, MatrixView.LAPLACIAN to R.string.lab_view_l))
                        if (v != MatrixView.LAPLACIAN || !lab.shape.directed) Choice(stringResource(name), b.matrix == v) { vm.labBench { it.copy(matrix = v) } }
                }
                val view = if (lab.shape.directed && b.matrix == MatrixView.LAPLACIAN) MatrixView.ADJACENCY else b.matrix
                val names = (1..n).map { "$it" }
                MatrixGrid(names, names, Workshop.matrix(g, view), Modifier.fillMaxWidth(), onCell = if (view != MatrixView.ADJACENCY) null else { i, j -> if (i != j) vm.labLink(i + 1, j + 1) })
                if (view == MatrixView.LAPLACIAN && Metric.SPECTRAL in state.progress.pool) Line(stringResource(R.string.lab_zeros), "${Workshop.pieces(g)}")
                Note(R.string.lab_matrix_hint)
            }
            LabTool.COMMUNITIES -> {
                val k = Workshop.groups(n, b)
                val parts = Communities.groups(g, k)
                Line(stringResource(R.string.lab_groups), "${parts.size}")
                Line(stringResource(R.string.lab_now_modularity), decimal(Communities.modularity(g, k)))
                Line(stringResource(R.string.lab_min_density), ratio(parts.map(Communities::density).minBy { it.p.toDouble() / it.q }))
                Line(stringResource(R.string.lab_max_conductance), ratio(parts.map(Communities::conductance).maxBy { it.p.toDouble() / it.q }))
                Choices {
                    for ((how, name) in listOf(Splitter.BEST to R.string.lab_split_best, Splitter.LABELS to R.string.lab_split_labels, Splitter.SPECTRAL to R.string.lab_split_spectral))
                        if (how.metric in state.progress.pool) Choice(stringResource(name), false, Modifier.testTag("split-$how")) { vm.labSplit(how) }
                }
            }
            LabTool.CONTAGION -> {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconTile(AppIcons.Minus, stringResource(R.string.lab_step_less), { vm.labBench { it.copy(step = it.step - 1) } }, enabled = b.step > 0)
                    Text(stringResource(R.string.lab_step, b.step), Modifier.weight(1f), color = p.ink, style = MaterialTheme.typography.titleMedium)
                    IconTile(AppIcons.Plus, stringResource(R.string.lab_step_more), { vm.labBench { it.copy(step = it.step + 1) } }, enabled = b.step < Bench.STEPS)
                }
                Choices {
                    for ((s, name) in listOf(Spread.SIMPLE to R.string.lab_spread_simple, Spread.THIRD to R.string.lab_spread_third, Spread.HALF to R.string.lab_spread_half, Spread.SIR to R.string.lab_spread_sir, Spread.SIS to R.string.lab_spread_sis))
                        Choice(stringResource(name), b.spread == s) { vm.labBench { it.copy(spread = s, step = 0) } }
                }
                Line(stringResource(R.string.lab_infected), "${sick.first.size}")
                if (b.spread == Spread.SIR) Line(stringResource(R.string.lab_immune), "${sick.second.size}")
                Note(R.string.lab_seed_hint)
            }
            LabTool.OPINIONS -> {
                val x = Workshop.opinions(n, b)
                for (side in 1..2) Line(stringResource(R.string.lab_side, letter(side)), "${x.count { it == side }}")
                Choices { Choice(stringResource(R.string.lab_follow), false, Modifier.testTag("lab-follow"), onClick = vm::labFollow) }
                Note(R.string.lab_opinion_hint)
            }
            LabTool.TIME -> {
                Line(stringResource(R.string.lab_reached), "${arrivals.size}")
                Line(stringResource(R.string.lab_last), arrivals.values.maxOrNull()?.toString() ?: "–")
                Choices { Choice(stringResource(R.string.lab_times), false, onClick = vm::labTimes) }
                Note(R.string.lab_time_hint)
            }
            LabTool.SIGNS -> {
                Line(stringResource(R.string.lab_enemies), "${b.hostile.size}")
                Line(stringResource(R.string.lab_tense), "${Signed.tense(g, b.hostile).size}")
                Line(stringResource(R.string.lab_frustration), "${camps.first}")
                Note(R.string.lab_sign_hint)
            }
            LabTool.COLLAPSE -> {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconTile(AppIcons.Minus, stringResource(R.string.lab_step_less), { vm.labBench { it.copy(step = it.step - 1) } }, enabled = b.step > 0)
                    Text(stringResource(R.string.lab_step, b.step), Modifier.weight(1f), color = p.ink, style = MaterialTheme.typography.titleMedium)
                    IconTile(AppIcons.Plus, stringResource(R.string.lab_step_more), { vm.labBench { it.copy(step = it.step + 1) } }, enabled = b.step < (falls.values.maxOrNull() ?: 0))
                }
                Line(stringResource(R.string.lab_fallen), "${falls.count { it.value <= b.step }}")
                Line(stringResource(R.string.lab_fallen_end), "${falls.size}")
                Text(stringResource(R.string.lab_margin), Modifier.padding(horizontal = 8.dp), color = p.ink, style = MaterialTheme.typography.labelLarge)
                Choices { for ((k, name) in listOf(2 to "1/3", 3 to "1/2", 6 to "1")) Choice(name, b.margin == k) { vm.labBench { it.copy(margin = k, step = 0) } } }
                Note(R.string.lab_collapse_hint)
            }
            LabTool.LAYERS -> {
                for (k in 1..2) Line(stringResource(R.string.lab_layer_pieces, letter(k)), "${Metrics.components(Layers.layer(n, layers, k)).size}")
                Line(stringResource(R.string.lab_mutual), "${mutual.size}")
                Note(R.string.lab_layer_hint)
            }
            LabTool.HYPERGRAPHS -> {
                Line(stringResource(R.string.lab_top_degree), "${(1..n).maxOf { Hypergraph.degree(b.sets, it) }}")
                Line(stringResource(R.string.lab_projection), "${Hypergraph.projection(b.sets).size}")
                if (Metric.HYPER_OVERLAP in state.progress.pool) Line(stringResource(R.string.lab_shared), "${Hypergraph.shared(b.sets, 1, 2).size}")
                if (Metric.SIMPLICIAL in state.progress.pool) {
                    Line(stringResource(R.string.lab_open), "${Hypergraph.triples(b.sets, closed = false).size}")
                    Line(stringResource(R.string.lab_closed), "${Hypergraph.triples(b.sets, closed = true).size}")
                }
                MatrixGrid((1..n).map { "$it" }, (1..Bench.SETS).map(::letter), Matrices.incidence(n, b.sets), Modifier.fillMaxWidth().height(34.dp * (n + 1)))
            }
        }
    }
}
