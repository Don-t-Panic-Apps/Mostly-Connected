package com.dontpanicapps.graphsudoku.game

import com.dontpanicapps.graphsudoku.engine.Checker
import com.dontpanicapps.graphsudoku.engine.ConstraintType
import com.dontpanicapps.graphsudoku.engine.Edge
import com.dontpanicapps.graphsudoku.engine.Graph
import com.dontpanicapps.graphsudoku.engine.Metric
import com.dontpanicapps.graphsudoku.engine.Metrics
import com.dontpanicapps.graphsudoku.engine.Play
import com.dontpanicapps.graphsudoku.engine.Prng
import com.dontpanicapps.graphsudoku.engine.Puzzle
import com.dontpanicapps.graphsudoku.engine.Solver

/** Osservazioni mostrate dopo una vittoria, legate a ciò che è appena successo. */
sealed interface Insight {
    data class CloseWithFewEdges(val node: Int, val degree: Int) : Insight
    data class BridgeNodeWithFewEdges(val node: Int, val degree: Int) : Insight
    data class LongAndShort(val a: Int, val b: Int, val short: Int, val long: Int) : Insight
    data class CutWithoutBridges(val node: Int) : Insight
    data class OneWay(val a: Int, val b: Int) : Insight
    data class BusySquare(val node: Int, val pairs: Int) : Insight
    data class Tree(val nodes: Int) : Insight
    data class SpareBudget(val edges: Int) : Insight
    data class Handshake(val edges: Int) : Insight
    data class EulerEnds(val odd: Int) : Insight
    data object NoHamiltonCycle : Insight
    /** Dopo un attacco: quanto resta, e quanto resterebbe in media con guasti casuali. */
    data class TargetedAttack(val left: Int, val random: Double) : Insight
    data class ManyForecasts(val pairs: Int) : Insight
    data class EdgesSafeNodesNot(val node: Int) : Insight
}

object Coach {
    /** Dai vincoli che condizionano di più il disegno a quelli che si aggiustano alla fine. */
    private val PRIORITY = listOf(
        Metric.BIPARTITE, Metric.TREE, Metric.HAMILTON, Metric.EULER, Metric.NODE_FAULTS, Metric.EDGE_FAULTS, Metric.ATTACK, Metric.CYCLE, Metric.COMPONENTS, Metric.STRONG_COMPONENTS, Metric.ACYCLIC, Metric.PATH, Metric.DIRECTED_PATH,
        Metric.DIAMETER, Metric.SHORTEST_PATH, Metric.ECCENTRICITY, Metric.SHORTEST_COUNT, Metric.CLUSTERING, Metric.FOUR_CYCLES,
        Metric.TRIANGLES, Metric.PROJECTION, Metric.BRIDGE, Metric.ARTICULATION, Metric.BETWEENNESS, Metric.CLOSENESS,
        Metric.EDGE_BETWEENNESS, Metric.HARMONIC, Metric.PAGERANK, Metric.DEGREE_CENTRALITY, Metric.TIE_STRENGTH, Metric.JACCARD, Metric.ADAMIC_ADAR,
        Metric.COMMON_NEIGHBOURS, Metric.PREFERENTIAL, Metric.CLOSURE, Metric.ASSORTATIVITY, Metric.HOMOPHILY, Metric.RECIPROCITY, Metric.DEGREE, Metric.DIRECTED, Metric.DENSITY, Metric.AVERAGE_DEGREE, Metric.EDGES,
    )

    /** Il prossimo aiuto. Il terzo passo usa il risolutore: va chiamato fuori dal thread principale. */
    fun nextHint(s: GameState): Hint? {
        if (s.play != Play.BUILD) return nextPuzzleHint(s)
        val g = s.graph
        val pending = s.level.constraints.withIndex().filterNot { Checker.isSatisfied(g, it.value) }
        if (pending.isEmpty()) return null
        val first = pending.minBy { PRIORITY.indexOf(it.value.metric) }.index
        return when (s.hintsUsed) {
            0 -> Hint.Focus(first)
            1 -> Hint.Tip(first)
            else -> nextMove(s)
        }
    }

    private fun nextMove(s: GameState): Hint.Move? {
        val now = s.edges.toSet()
        fun distance(target: List<Edge>) = target.count { it !in now } + now.count { it !in target }
        val near = (1..6).mapNotNull { Solver.solve(s.level, Prng(it), 6000, start = s.edges)?.edges }
        val plan = (listOfNotNull(s.plan.ifEmpty { null }) + near + listOf(s.level.solution)).minBy { distance(it) }
        val target = plan.toSet()
        // Prima ciò che va tolto: libera budget.
        return s.edges.firstOrNull { it !in target }?.let { Hint.Move(it, add = false, plan) }
            ?: target.firstOrNull { it !in now }?.let { Hint.Move(it, add = true, plan) }
    }

    private fun nextPuzzleHint(s: GameState): Hint? {
        val open = s.evaluate().indexOfFirst { !it.ok }
        if (open < 0) return null
        if (s.hintsUsed == 0) return Hint.Focus(open)
        if (s.hintsUsed == 1) return Hint.Tip(open)
        val m = s.marks
        return when (s.play) {
            Play.TRACE -> Hint.Next(Puzzle.finishTrail(s.level, m.trail)?.getOrNull(m.trail.size))
            Play.ATTACK -> {
                val a = s.level.answer
                // Prima ciò che è stato tolto di troppo, poi ciò che manca.
                (m.nodes - a.nodes.toSet()).firstOrNull()?.let { Hint.Remove(it) } ?: (m.edges - a.edges.toSet()).firstOrNull()?.let { Hint.Cut(it) }
                    ?: (a.nodes - m.nodes.toSet()).firstOrNull()?.let { Hint.Remove(it) } ?: (a.edges - m.edges.toSet()).firstOrNull()?.let { Hint.Cut(it) }
            }
            else -> Hint.Guess(open, Puzzle.predictions(s.level).getValue(open).first())
        }
    }

    private fun puzzleInsight(s: GameState): Insight? {
        val g = Graph(s.level.shape, s.level.given)
        return when (s.play) {
            Play.TRACE -> when {
                !s.countsNodes -> Insight.EulerEnds(Metrics.oddNodes(g).size)
                !Metrics.hasHamiltonCycle(g) -> Insight.NoHamiltonCycle
                else -> null
            }
            Play.ATTACK -> if (s.level.cutsEdges) null else Insight.TargetedAttack(
                (s.checks?.firstOrNull()?.reading as? com.dontpanicapps.graphsudoku.engine.Reading.Count)?.value ?: return null,
                Puzzle.randomFailure(s.level.shape, s.level.given, s.marks.nodes.size),
            )
            Play.PREDICT -> s.marks.pairs.values.toSet().size.takeIf { it > 1 }?.let { Insight.ManyForecasts(it) }
            Play.BUILD -> null
        }
    }

    fun insight(s: GameState): Insight? {
        if (s.status != Status.WON) return null
        if (s.play != Play.BUILD) return puzzleInsight(s)
        val g = s.graph
        val shape = s.level.shape
        val c = s.level.constraints
        fun node(t: ConstraintType) = c.firstOrNull { it.type == t }?.a
        fun maxDegree() = (1..shape.n).maxOf { Metrics.degree(g, it) }

        node(ConstraintType.CLOSENESS_MAX)?.let { a ->
            if (Metrics.degree(g, a) < maxDegree()) return Insight.CloseWithFewEdges(a, Metrics.degree(g, a))
        }
        node(ConstraintType.BETWEENNESS_MAX)?.let { a ->
            if (Metrics.degree(g, a) < maxDegree()) return Insight.BridgeNodeWithFewEdges(a, Metrics.degree(g, a))
        }
        c.firstOrNull { it.type == ConstraintType.PATH }?.let {
            val d = Metrics.distances(g, it.a)[it.b]
            if (d < it.v) return Insight.LongAndShort(it.a, it.b, d, it.v)
        }
        node(ConstraintType.IS_ARTICULATION)?.let { if (Metrics.bridges(g).isEmpty()) return Insight.CutWithoutBridges(it) }
        if (c.any { it.type == ConstraintType.NODE_CONNECTIVITY && it.v == 1 } && Metrics.bridges(g).isEmpty())
            Metrics.articulationPoints(g).firstOrNull()?.let { return Insight.EdgesSafeNodesNot(it) }
        c.firstOrNull { it.type == ConstraintType.UNREACHABLE }?.let {
            if (Metrics.shortestPath(g, it.b, it.a) != null) return Insight.OneWay(it.b, it.a)
        }
        if (c.any { it.metric == Metric.PROJECTION }) {
            val b = (1..shape.n).filter { it !in shape.sideA }.maxBy { Metrics.degree(g, it) }
            val k = Metrics.degree(g, b)
            if (k >= 3) return Insight.BusySquare(b, k * (k - 1) / 2)
        }
        if (!shape.directed && s.edges.size == shape.n - 1 && Metrics.distances(g, 1).drop(1).none { it > shape.n })
            return Insight.Tree(shape.n)
        if (s.level.maxEdges - s.edges.size >= 2) return Insight.SpareBudget(s.level.maxEdges - s.edges.size)
        if (c.count { it.type == ConstraintType.DEGREE } >= 2) return Insight.Handshake(s.edges.size)
        return null
    }
}
