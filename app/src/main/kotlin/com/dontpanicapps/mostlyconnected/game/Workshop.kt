package com.dontpanicapps.mostlyconnected.game

import com.dontpanicapps.mostlyconnected.engine.Algorithm
import com.dontpanicapps.mostlyconnected.engine.Communities
import com.dontpanicapps.mostlyconnected.engine.Contagion
import com.dontpanicapps.mostlyconnected.engine.Cores
import com.dontpanicapps.mostlyconnected.engine.Edge
import com.dontpanicapps.mostlyconnected.engine.Graph
import com.dontpanicapps.mostlyconnected.engine.INFINITE
import com.dontpanicapps.mostlyconnected.engine.Matrices
import com.dontpanicapps.mostlyconnected.engine.Metric
import com.dontpanicapps.mostlyconnected.engine.Metrics
import com.dontpanicapps.mostlyconnected.engine.Opinions
import com.dontpanicapps.mostlyconnected.engine.Temporal

/** Le modalità del laboratorio. Ognuna si apre quando si conoscono tutti i suoi concetti chiave. */
enum class LabTool(val needs: Set<Metric>) {
    MEASURES(emptySet()),
    ALGORITHMS(setOf(Metric.SHORTEST_PATH)),
    MATRICES(setOf(Metric.ADJACENCY, Metric.WALKS, Metric.LAPLACIAN)),
    COMMUNITIES(setOf(Metric.PARTITION, Metric.CONDUCTANCE, Metric.MODULARITY)),
    CONTAGION(setOf(Metric.SPREADING, Metric.THRESHOLD, Metric.RECOVERY, Metric.REINFECTION)),
    OPINIONS(setOf(Metric.VOTER, Metric.MAJORITY)),
    TIME(setOf(Metric.TIMED_PATH, Metric.INFLUENCE)),
    SIGNS(setOf(Metric.BALANCE, Metric.FACTIONS, Metric.FRUSTRATION)),
    COLLAPSE(setOf(Metric.OVERLOAD)),
    LAYERS(setOf(Metric.MULTIPLEX, Metric.MUTUAL)),
    HYPERGRAPHS(setOf(Metric.HYPEREDGE, Metric.INCIDENCE, Metric.CLIQUE_PROJECTION));

    fun isOpen(p: Progress) = p.pool.containsAll(needs)
    /** Qui il tocco cambia gli archi, non i nodi. */
    val onEdges get() = this == SIGNS || this == LAYERS
}

enum class MatrixView { ADJACENCY, SQUARE, LAPLACIAN }
enum class Spread { SIMPLE, THIRD, HALF, SIR, SIS }
/** Algoritmi che dividono la rete da soli. Compaiono quando sono stati incontrati. */
enum class Splitter(val metric: Metric) { BEST(Metric.MODULARITY), LABELS(Metric.LABEL_PROPAGATION), SPECTRAL(Metric.SPECTRAL) }

/** Lo stato di tutte le modalità: passando da una all'altra non si perde nulla. */
data class Bench(
    val tool: LabTool = LabTool.MEASURES,
    /** Si disegnano archi, oppure si agisce sui nodi. */
    val drawing: Boolean = false,
    val matrix: MatrixView = MatrixView.ADJACENCY,
    val groups: List<Int> = emptyList(),
    val seeds: Set<Int> = setOf(1),
    val spread: Spread = Spread.SIMPLE,
    val step: Int = 0,
    val opinions: List<Int> = emptyList(),
    val times: Map<Edge, Int> = emptyMap(),
    val source: Int = 1,
    val sets: List<List<Int>> = List(SETS) { emptyList() },
    val active: Int = 1,
    /** Gli archi ostili, e quelli dello strato B. */
    val hostile: Set<Edge> = emptySet(),
    val second: Set<Edge> = emptySet(),
    /** Gli archi che stanno in entrambi gli strati. */
    val both: Set<Edge> = emptySet(),
    /** Chi si guasta per primo, e di quanto il limite supera il carico: in sesti. */
    val broken: Int = 1,
    val margin: Int = 3,
    /** L'algoritmo seguito passo passo; [source] e [step] valgono anche qui. */
    val algorithm: Algorithm = Algorithm.VISIT,
) {
    companion object {
        const val GROUPS = 4
        const val SETS = 4
        const val STEPS = 12
    }
}

/** Le regole delle modalità, senza Android. */
object Workshop {
    fun groups(n: Int, b: Bench) = List(n) { b.groups.getOrElse(it) { 1 } }
    fun opinions(n: Int, b: Bench) = List(n) { b.opinions.getOrElse(it) { if (it < n / 2) 1 else 2 } }

    /** Il tocco su un nodo, secondo la modalità. */
    fun touch(n: Int, b: Bench, node: Int): Bench = when (b.tool) {
        LabTool.MEASURES, LabTool.MATRICES -> b
        LabTool.COMMUNITIES -> b.copy(groups = groups(n, b).mapIndexed { i, k -> if (i == node - 1) k % Bench.GROUPS + 1 else k })
        LabTool.CONTAGION -> b.copy(seeds = if (node in b.seeds) b.seeds - node else b.seeds + node, step = 0)
        LabTool.OPINIONS -> b.copy(opinions = opinions(n, b).mapIndexed { i, x -> if (i == node - 1) 3 - x else x })
        LabTool.TIME -> b.copy(source = node)
        LabTool.ALGORITHMS -> if (b.algorithm.hasSource) b.copy(source = node, step = 0) else b
        LabTool.COLLAPSE -> b.copy(broken = node, step = 0)
        LabTool.SIGNS, LabTool.LAYERS -> b
        LabTool.HYPERGRAPHS -> b.copy(sets = b.sets.mapIndexed { i, s -> if (i != b.active - 1) s else if (node in s) s - node else (s + node).sorted() })
    }

    /** Il tocco su un arco che c'è già: cambia segno o strato. Null se la modalità non ne fa nulla. */
    fun touchEdge(b: Bench, e: Edge): Bench? = when (b.tool) {
        LabTool.SIGNS -> b.copy(hostile = if (e in b.hostile) b.hostile - e else b.hostile + e)
        LabTool.LAYERS -> when (e) { in b.both -> b.copy(both = b.both - e); in b.second -> b.copy(second = b.second - e, both = b.both + e); else -> b.copy(second = b.second + e) }
        else -> null
    }

    fun loads(g: Graph) = (1..g.n).map { 6 * Metrics.degree(g, it) }
    fun limits(g: Graph, b: Bench) = loads(g).map { it + it * b.margin / 6 }
    /** A quale passo cade ogni nodo. */
    fun falls(g: Graph, b: Bench): Map<Int, Int> = Cores.collapse(g, loads(g), limits(g, b), listOf(b.broken)).first.let { t -> (1..g.n).filter { t[it] != INFINITE }.associateWith { t[it] } }
    fun layers(edges: List<Edge>, b: Bench): Map<Edge, Int> = edges.associateWith { if (it in b.both) 3 else if (it in b.second) 2 else 1 }

    /** Dopo un cambio della rete: via ciò che riguarda nodi o archi che non ci sono più, un tempo a ogni arco nuovo. */
    fun fit(n: Int, edges: List<Edge>, b: Bench): Bench {
        var next = b.times.filterKeys { it in edges }
        for (e in edges) if (e !in next) next = next + (e to 1 + (next.size * 4 + e.u + 2 * e.v) % 9)
        return b.copy(
            groups = b.groups.take(n), opinions = b.opinions.take(n), seeds = b.seeds.filter { it <= n }.toSet(), source = b.source.coerceAtMost(n),
            sets = b.sets.map { s -> s.filter { it <= n } }, times = next, hostile = b.hostile.filter { it in edges }.toSet(), second = b.second.filter { it in edges }.toSet(), both = b.both.filter { it in edges }.toSet(), broken = b.broken.coerceAtMost(n),
        )
    }

    fun split(g: Graph, how: Splitter): List<Int> = when (how) {
        Splitter.BEST -> Communities.best(g, 3).second
        // Etichette tutte diverse all'inizio, rinominate alla fine: il disegno ha posto per poche lettere.
        Splitter.LABELS -> Communities.propagate(g, (1..g.n).toList()).let { l -> l.distinct().let { names -> l.map { names.indexOf(it) % Bench.GROUPS + 1 } } }
        Splitter.SPECTRAL -> Matrices.fiedler(g).map { if (it >= 0) 1 else 2 }
    }

    /** Chi è infetto e chi è immune al passo scelto. */
    fun infected(g: Graph, b: Bench): Pair<Set<Int>, Set<Int>> {
        val from = b.seeds.toList()
        fun until(t: IntArray) = (1..g.n).filter { t[it] <= b.step }.toSet()
        return when (b.spread) {
            Spread.SIMPLE -> until(Contagion.simple(g, from)) to emptySet()
            Spread.THIRD -> until(Contagion.threshold(g, from, 1, 3)) to emptySet()
            Spread.HALF -> until(Contagion.threshold(g, from, 1, 2)) to emptySet()
            Spread.SIR -> {
                val sick = Contagion.infectedAt(g, from, b.step, SIR_LENGTH, again = false).toSet()
                sick to (0 until b.step).flatMap { Contagion.infectedAt(g, from, it, SIR_LENGTH, again = false) }.toSet() - sick
            }
            Spread.SIS -> Contagion.infectedAt(g, from, b.step, 1, again = true).toSet() to emptySet()
        }
    }

    const val SIR_LENGTH = 2

    /** Un giro: ogni nodo, in ordine di numero, segue la maggioranza dei vicini. */
    fun follow(g: Graph, start: List<Int>): List<Int> {
        val x = DoubleArray(g.n + 1) { if (it == 0) 0.0 else start[it - 1].toDouble() }
        for (i in 1..g.n) if (Opinions.outvoted(g, x, i)) x[i] = 3 - x[i]
        return x.drop(1).map { it.toInt() }
    }

    /** A caso, ma ogni istante da 1 a 9. */
    fun shuffle(edges: List<Edge>, random: () -> Int): Map<Edge, Int> = edges.associateWith { 1 + random().mod(9) }

    fun arrivals(n: Int, b: Bench): Map<Int, Int> = Temporal.arrivals(n, b.times, b.source).let { t -> (1..n).filter { it != b.source && t[it] != INFINITE }.associateWith { t[it] } }

    fun matrix(g: Graph, view: MatrixView): List<List<Int>> = when (view) {
        MatrixView.ADJACENCY -> Matrices.adjacency(g)
        MatrixView.SQUARE -> Matrices.square(Matrices.adjacency(g))
        MatrixView.LAPLACIAN -> Matrices.laplacian(g)
    }

    /** Gli autovalori nulli: tanti quante le componenti. */
    fun pieces(g: Graph) = Metrics.components(g).size
}
