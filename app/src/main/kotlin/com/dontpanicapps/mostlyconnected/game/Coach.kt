package com.dontpanicapps.mostlyconnected.game

import com.dontpanicapps.mostlyconnected.engine.Arena
import com.dontpanicapps.mostlyconnected.engine.Checker
import com.dontpanicapps.mostlyconnected.engine.ConstraintType
import com.dontpanicapps.mostlyconnected.engine.Edge
import com.dontpanicapps.mostlyconnected.engine.Graph
import com.dontpanicapps.mostlyconnected.engine.Matrices
import com.dontpanicapps.mostlyconnected.engine.Metric
import com.dontpanicapps.mostlyconnected.engine.Metrics
import com.dontpanicapps.mostlyconnected.engine.Play
import com.dontpanicapps.mostlyconnected.engine.Prng
import com.dontpanicapps.mostlyconnected.engine.Puzzle
import com.dontpanicapps.mostlyconnected.engine.Solver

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
        Metric.ADJACENCY, Metric.SMALL_WORLD, Metric.AVERAGE_DISTANCE, Metric.DEGREE_DISTRIBUTION, Metric.ATTACHMENT, Metric.RANDOM_GRAPH,
        Metric.DIAMETER, Metric.SHORTEST_PATH, Metric.ECCENTRICITY, Metric.SHORTEST_COUNT, Metric.CLUSTERING, Metric.FOUR_CYCLES,
        Metric.TRIANGLES, Metric.PROJECTION, Metric.BRIDGE, Metric.ARTICULATION, Metric.BETWEENNESS, Metric.CLOSENESS,
        Metric.EDGE_BETWEENNESS, Metric.HARMONIC, Metric.KATZ, Metric.PAGERANK, Metric.DEGREE_CENTRALITY, Metric.TIE_STRENGTH, Metric.JACCARD, Metric.ADAMIC_ADAR,
        Metric.COMMON_NEIGHBOURS, Metric.PREFERENTIAL, Metric.CLOSURE, Metric.ASSORTATIVITY, Metric.HOMOPHILY, Metric.RECIPROCITY, Metric.DEGREE, Metric.DIRECTED, Metric.DENSITY, Metric.AVERAGE_DEGREE, Metric.EDGES,
        Metric.CONFIGURATION, Metric.CHROMATIC, Metric.K_CORE, Metric.CORENESS, Metric.PAIRING, Metric.FEEDBACK, Metric.FEED_FORWARD, Metric.TRIAD, Metric.EGO, Metric.SPAN, Metric.GREEDY,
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
        val failing = s.evaluate().indexOfFirst { !it.ok }
        // I contatti devono avvenire tutti, anche se i vincoli sono già rispettati.
        if (failing < 0 && !(s.level.usesAll && s.used < s.total)) return null
        val open = maxOf(0, failing)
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
            Play.COLOUR -> {
                val now = Arena.colours(s.level, m)
                val goal = Arena.closestColours(s.level, m)
                goal.indices.firstOrNull { goal[it] != now[it] }?.let { Hint.Paint(it + 1, goal[it]) }
            }
            Play.SELECT -> if (s.level.cutsEdges) {
                val a = s.level.answer.edges
                m.edges.firstOrNull { it !in a }?.let { Hint.PickEdge(it, add = false) } ?: a.firstOrNull { it !in m.edges }?.let { Hint.PickEdge(it, add = true) }
            } else {
                val a = Arena.closestPicks(s.level, m)
                m.nodes.firstOrNull { it !in a }?.let { Hint.Pick(it, add = false) } ?: a.firstOrNull { it !in m.nodes }?.let { Hint.Pick(it, add = true) }
            }
            Play.ORDER -> {
                val a = s.level.answer.moves
                // Se finora si è seguita la soluzione nota non serve cercarne un'altra.
                val plan = if (a.take(m.moves.size) == m.moves) a else Arena.finish(s.level, m.moves)
                Hint.Step(plan?.getOrNull(m.moves.size))
            }
            Play.HYPER -> {
                val now = Arena.sets(s.level, m)
                val goal = Arena.closestSets(s.level, m)
                goal.indices.firstNotNullOfOrNull { i -> now[i].firstOrNull { it !in goal[i] }?.let { Hint.Member(i + 1, it, add = false) } }
                    ?: goal.indices.firstNotNullOfOrNull { i -> goal[i].firstOrNull { it !in now[i] }?.let { Hint.Member(i + 1, it, add = true) } }
            }
            Play.MATRIX -> if (Arena.reorders(s.level)) {
                // Il primo posto occupato da un nodo di troppo: ci va quello della soluzione.
                val now = Arena.order(s.level, m)
                val goal = s.level.answer.order
                now.indices.firstOrNull { now[it] != goal[it] }?.let { Hint.Swap(now[it], goal[it]) }
            } else Arena.wrongCells(s.level, m).firstOrNull()?.let { (i, j) -> Hint.Cell(i, j, Matrices.target(s.level)[i][j]) }
            Play.READ -> Hint.Answer(open, s.level.answer.answers.getValue(open))
            else -> Hint.Guess(open, Puzzle.predictions(s.level).getValue(open).first())
        }
    }

    private fun puzzleInsight(s: GameState): Insight? {
        val g = Graph(s.level.shape, s.level.given)
        return when (s.play) {
            Play.TRACE -> when {
                s.level.setting.times.isNotEmpty() -> null
                !s.countsNodes -> Insight.EulerEnds(Metrics.oddNodes(g).size)
                !Metrics.hasHamiltonCycle(g) -> Insight.NoHamiltonCycle
                else -> null
            }
            Play.ATTACK -> if (s.level.cutsEdges) null else Insight.TargetedAttack(
                (s.checks?.firstOrNull()?.reading as? com.dontpanicapps.mostlyconnected.engine.Reading.Count)?.value ?: return null,
                Puzzle.randomFailure(s.level.shape, s.level.given, s.marks.nodes.size),
            )
            Play.PREDICT -> s.marks.pairs.values.toSet().size.takeIf { it > 1 }?.let { Insight.ManyForecasts(it) }
            else -> null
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
