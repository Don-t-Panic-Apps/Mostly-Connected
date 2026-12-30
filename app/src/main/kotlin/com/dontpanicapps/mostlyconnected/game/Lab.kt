package com.dontpanicapps.mostlyconnected.game

import com.dontpanicapps.mostlyconnected.engine.Checker
import com.dontpanicapps.mostlyconnected.engine.Communities
import com.dontpanicapps.mostlyconnected.engine.Contagion
import com.dontpanicapps.mostlyconnected.engine.Evidence
import com.dontpanicapps.mostlyconnected.engine.INFINITE
import com.dontpanicapps.mostlyconnected.engine.Constraint
import com.dontpanicapps.mostlyconnected.engine.ConstraintType
import com.dontpanicapps.mostlyconnected.engine.Graph
import com.dontpanicapps.mostlyconnected.engine.GraphKind
import com.dontpanicapps.mostlyconnected.engine.Metric
import com.dontpanicapps.mostlyconnected.engine.Metrics
import com.dontpanicapps.mostlyconnected.engine.Reading

/** Una riga del laboratorio: il vincolo dice cosa evidenziare, [reading] è nullo se non c'è nulla da mostrare. */
data class LabItem(val constraint: Constraint, val reading: Reading?) {
    val metric: Metric get() = constraint.metric
}

/** Le misure del laboratorio. Quelle non ancora incontrate vengono tolte da chi le mostra. */
object Lab {
    private val Global = mapOf(
        GraphKind.UNDIRECTED to listOf(
            ConstraintType.EDGES, ConstraintType.AVERAGE_DEGREE, ConstraintType.DENSITY, ConstraintType.COMPONENTS, ConstraintType.DIAMETER,
            ConstraintType.HAS_CYCLE, ConstraintType.IS_TREE, ConstraintType.EULER_PATH, ConstraintType.HAMILTON_PATH,
            ConstraintType.TRIANGLES, ConstraintType.BRIDGES, ConstraintType.ARTICULATIONS,
            ConstraintType.HOMOPHILIC, ConstraintType.LOCAL_BRIDGES, ConstraintType.TRANSITIVITY, ConstraintType.ASSORTATIVE,
            ConstraintType.EDGE_CONNECTIVITY, ConstraintType.NODE_CONNECTIVITY, ConstraintType.ROBUST,
            ConstraintType.COMMON_MAX, ConstraintType.JACCARD_MAX, ConstraintType.PREFERENTIAL_MAX, ConstraintType.ADAMIC_MAX,
            ConstraintType.IS_BIPARTITE,
            ConstraintType.MODULARITY, ConstraintType.DEGREE_SHARE, ConstraintType.AVERAGE_DISTANCE, ConstraintType.AVERAGE_CLUSTERING_MIN,
            ConstraintType.DEGENERACY, ConstraintType.CHROMATIC, ConstraintType.PAIRING_SIZE,
        ),
        GraphKind.DIRECTED to listOf(
            ConstraintType.EDGES, ConstraintType.DENSITY, ConstraintType.STRONG_COMPONENTS, ConstraintType.WEAK_COMPONENTS,
            ConstraintType.RECIPROCITY, ConstraintType.ACYCLIC,
            ConstraintType.MOTIF_CHAIN, ConstraintType.MOTIF_OUT, ConstraintType.MOTIF_IN, ConstraintType.FEED_FORWARD, ConstraintType.FEEDBACK,
        ),
        GraphKind.BIPARTITE to listOf(
            ConstraintType.EDGES, ConstraintType.DENSITY, ConstraintType.COMPONENTS, ConstraintType.DIAMETER, ConstraintType.FOUR_CYCLES,
            ConstraintType.PROJECTED_EDGES,
        ),
    )
    private val Local = mapOf(
        GraphKind.UNDIRECTED to listOf(
            ConstraintType.DEGREE, ConstraintType.ECCENTRICITY, ConstraintType.CLUSTERING, ConstraintType.DEGREE_MAX,
            ConstraintType.CLOSENESS_MAX, ConstraintType.BETWEENNESS_MAX, ConstraintType.HARMONIC_MAX, ConstraintType.KATZ_MAX, ConstraintType.GIANT_WITHOUT,
            ConstraintType.ATTACHMENT, ConstraintType.SPREAD_TIME, ConstraintType.CORENESS, ConstraintType.EGO_EDGES, ConstraintType.EGO_CIRCLES,
        ),
        GraphKind.DIRECTED to listOf(ConstraintType.IN_DEGREE, ConstraintType.OUT_DEGREE, ConstraintType.PAGERANK_MAX),
        GraphKind.BIPARTITE to listOf(
            ConstraintType.DEGREE, ConstraintType.ECCENTRICITY, ConstraintType.DEGREE_MAX, ConstraintType.BETWEENNESS_MAX, ConstraintType.PROJECTED_DEGREE,
        ),
    )

    fun items(g: Graph, node: Int): List<LabItem> {
        val kind = g.shape.kind
        val local = if (node == 0) emptyList() else Local.getValue(kind).map { plain(g, Constraint(it, a = node)) }
        // L'omofilia ha senso solo se i nodi sono di due tipi.
        return local + Global.getValue(kind).filter { it != ConstraintType.HOMOPHILIC || g.shape.typeB.isNotEmpty() }.map { global(g, it) }
    }

    private fun plain(g: Graph, c: Constraint) = when (c.type) {
        // Quanti passi impiega un contagio che parte dal nodo scelto.
        ConstraintType.SPREAD_TIME -> LabItem(c, Contagion.simple(g, listOf(c.a)).drop(1).max().let { if (it == INFINITE) Reading.Infinite else Reading.Count(it) })
        // La divisione migliore in al più tre gruppi.
        ConstraintType.MODULARITY -> LabItem(c, if (g.edgeCount == 0) null else Reading.Decimal(Communities.best(g, 3).first))
        else -> LabItem(c, Checker.reading(g, c))
    }

    fun evidence(g: Graph, c: Constraint): Evidence = when (c.type) {
        ConstraintType.SPREAD_TIME -> Contagion.simple(g, listOf(c.a)).let { t -> Evidence(c.nodes, nodeValues = (1..g.n).filter { t[it] != INFINITE }.associateWith { t[it].toDouble() }) }
        ConstraintType.MODULARITY -> Communities.best(g, 3).second.let { k -> Evidence(groups = k.distinct().map { x -> (1..g.n).filter { k[it - 1] == x } }) }
        else -> Checker.evidence(g, c)
    }

    private fun global(g: Graph, t: ConstraintType): LabItem = when {
        // Il ciclo più corto.
        t == ConstraintType.HAS_CYCLE -> (3..g.n).firstOrNull { Metrics.cycleOf(g, it) != null }
            .let { LabItem(Constraint(t, v = it ?: 3), it?.let(Reading::Count)) }
        // La coppia che ogni misura considera più probabile.
        t.isPairMax -> {
            val scores = Metrics.scores(g, checkNotNull(t.score))
            val best = scores.maxByOrNull { it.value }?.takeIf { it.value > 0 }
            LabItem(Constraint(t, a = best?.key?.u ?: 0, b = best?.key?.v ?: 0), best?.let { Reading.Pair(it.key, Reading.Ranked(it.value, it.value)) })
        }
        else -> plain(g, Constraint(t, v = 1))
    }
}
