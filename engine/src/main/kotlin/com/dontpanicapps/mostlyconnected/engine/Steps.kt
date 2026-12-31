package com.dontpanicapps.mostlyconnected.engine

/** Algoritmi che si possono seguire passo passo. [metric] è la misura che bisogna conoscere. */
enum class Algorithm(val metric: Metric) {
    VISIT(Metric.SHORTEST_PATH), PEELING(Metric.K_CORE), COLOURS(Metric.COLOURING), RANK(Metric.PAGERANK), SPLITS(Metric.GIRVAN_NEWMAN), LABELS(Metric.LABEL_PROPAGATION);

    /** Parte da un nodo scelto dal giocatore. */
    val hasSource get() = this == VISIT
}

/** Cosa è successo in un passo. La frase la compone l'interfaccia, con [Step.a], [Step.b] e [Step.v]. */
enum class StepNote {
    VISIT_START, VISIT_NODE, VISIT_NOTHING, VISIT_END,
    PEEL_START, PEEL_NODE, PEEL_CORE, PEEL_END,
    COLOUR_START, COLOUR_NODE, COLOUR_END,
    RANK_START, RANK_ROUND, RANK_END,
    SPLIT_START, SPLIT_CUT, SPLIT_PARTS, SPLIT_END,
    LABEL_START, LABEL_CHANGE, LABEL_KEEP, LABEL_END,
}

/** Un fotogramma: la frase e ciò che si vede sulla rete. */
data class Step(
    val note: StepNote,
    val a: Int = 0,
    val b: Int = 0,
    val v: Int = 0,
    /** Il nodo su cui si lavora. */
    val active: Set<Int> = emptySet(),
    /** Nodi già sistemati, o in attesa del loro turno. */
    val reached: Set<Int> = emptySet(),
    val removed: Set<Int> = emptySet(),
    val lit: Set<Edge> = emptySet(),
    val cut: Set<Edge> = emptySet(),
    val values: Map<Int, Double> = emptyMap(),
    val traffic: Map<Edge, Double> = emptyMap(),
    val groups: List<Int> = emptyList(),
)

object Steps {
    const val ROUNDS = 20
    private const val SETTLED = 0.002

    fun of(algorithm: Algorithm, g: Graph, source: Int = 1): List<Step> = when (algorithm) {
        Algorithm.VISIT -> visit(g, source.coerceIn(1, g.n))
        Algorithm.PEELING -> peel(g)
        Algorithm.COLOURS -> colour(g)
        Algorithm.RANK -> rank(g)
        Algorithm.SPLITS -> split(g)
        Algorithm.LABELS -> label(g)
    }

    /** Visita in ampiezza: i nodi si servono nell'ordine in cui sono stati scoperti. */
    private fun visit(g: Graph, s: Int): List<Step> = buildList {
        val distance = linkedMapOf(s to 0)
        val tree = LinkedHashSet<Edge>()
        val queue = ArrayDeque(listOf(s))
        fun values() = distance.mapValues { it.value.toDouble() }
        add(Step(StepNote.VISIT_START, s, active = setOf(s), values = values()))
        while (queue.isNotEmpty()) {
            val i = queue.removeFirst()
            val fresh = g.adj[i].bits().filter { it !in distance }
            for (j in fresh) { distance[j] = distance.getValue(i) + 1; tree += g.shape.edge(i, j); queue += j }
            add(Step(if (fresh.isEmpty()) StepNote.VISIT_NOTHING else StepNote.VISIT_NODE, i, distance.getValue(i) + 1, fresh.size, setOf(i), queue.toSet(), lit = tree.toSet(), values = values()))
        }
        add(Step(StepNote.VISIT_END, s, v = g.n - distance.size, lit = tree.toSet(), values = values()))
    }

    /** Si toglie un nodo per volta tra quelli con meno di k vicini rimasti, il più piccolo per primo. */
    private fun peel(g: Graph): List<Step> = buildList {
        val gone = LinkedHashSet<Int>()
        val number = HashMap<Int, Double>()
        fun left() = (1..g.n).filter { it !in gone }
        fun degree(i: Int) = g.adj[i].bits().count { it !in gone }
        add(Step(StepNote.PEEL_START))
        var k = 1
        while (left().isNotEmpty()) {
            val weak = left().firstOrNull { degree(it) < k }
            if (weak != null) {
                val d = degree(weak)
                gone += weak
                number[weak] = k - 1.0
                add(Step(StepNote.PEEL_NODE, weak, d, k, setOf(weak), removed = gone.toSet(), values = number.toMap()))
            } else {
                add(Step(StepNote.PEEL_CORE, v = k, reached = left().toSet(), removed = gone.toSet(), values = number.toMap()))
                k++
            }
        }
        add(Step(StepNote.PEEL_END, v = number.values.maxOrNull()?.toInt() ?: 0, values = number.toMap()))
    }

    /** Ogni nodo, in ordine di numero, prende il primo colore che nessun vicino ha già. */
    private fun colour(g: Graph): List<Step> = buildList {
        val c = MutableList(g.n) { 0 }
        add(Step(StepNote.COLOUR_START, groups = c.toList()))
        for (i in 1..g.n) {
            val near = g.adj[i].bits().map { c[it - 1] }.toSet()
            c[i - 1] = generateSequence(1) { it + 1 }.first { it !in near }
            add(Step(StepNote.COLOUR_NODE, i, c[i - 1], near.count { it > 0 }, setOf(i), groups = c.toList()))
        }
        add(Step(StepNote.COLOUR_END, b = Matchings.chromatic(g), v = c.max(), groups = c.toList()))
    }

    private fun rank(g: Graph): List<Step> = buildList {
        val n = g.n
        var x = DoubleArray(n + 1) { if (it == 0) 0.0 else 1.0 / n }
        fun values() = (1..n).associateWith { x[it] }
        add(Step(StepNote.RANK_START, values = values()))
        for (round in 1..ROUNDS) {
            val idle = (1..n).filter { g.adj[it] == 0 }.sumOf { x[it] }
            val y = DoubleArray(n + 1) { if (it == 0) 0.0 else (1 - Metrics.DAMPING) / n + Metrics.DAMPING * idle / n }
            for (j in 1..n) g.adj[j].bits().let { out -> for (i in out) y[i] += Metrics.DAMPING * x[j] / out.size }
            val moved = (1..n).maxOf { StrictMath.abs(x[it] - y[it]) }
            x = y
            add(Step(StepNote.RANK_ROUND, v = round, values = values()))
            if (moved < SETTLED) break
        }
        // Chi vince si legge sul valore esatto: i giri potrebbero non bastare a separare due nodi vicini.
        val top = Metrics.pageRank(g).let { exact -> (1..n).filter { i -> exact.drop(1).max() - exact[i] < Checker.EPS } }
        add(Step(StepNote.RANK_END, a = top.first(), v = top.size, active = top.toSet(), values = values()))
    }

    /** Girvan e Newman: via l'arco con più traffico, poi si ricalcola tutto. In parità il primo. */
    private fun split(g: Graph): List<Step> = buildList {
        val now = Graph(g.shape, g.edges())
        val cut = LinkedHashSet<Edge>()
        fun groups() = Metrics.components(now).let { all -> (1..g.n).map { i -> 1 + all.indexOfFirst { it hasBit i } } }
        val first = groups()
        var best = Communities.modularity(g, first) to first
        add(Step(StepNote.SPLIT_START, v = first.max(), traffic = Metrics.edgeTraffic(now), groups = first))
        while (now.edgeCount > 0) {
            val e = Communities.busiest(now).first()
            val before = groups().max()
            add(Step(StepNote.SPLIT_CUT, e.u, e.v, traffic = Metrics.edgeTraffic(now), cut = cut.toSet(), lit = setOf(e), groups = groups()))
            now.flip(e)
            cut += e
            val after = groups()
            if (after.max() > before) {
                add(Step(StepNote.SPLIT_PARTS, v = after.max(), traffic = Metrics.edgeTraffic(now), cut = cut.toSet(), groups = after))
                Communities.modularity(g, after).let { if (it > best.first + Checker.EPS) best = it to after }
            }
        }
        // I tagli da ricordare sono quelli tra gruppi diversi.
        add(Step(StepNote.SPLIT_END, v = best.second.distinct().size, cut = g.edges().filter { best.second[it.u - 1] != best.second[it.v - 1] }.toSet(), groups = best.second))
    }

    private fun label(g: Graph): List<Step> = buildList {
        val now = (1..g.n).toMutableList()
        add(Step(StepNote.LABEL_START, groups = now.toList()))
        do {
            var moved = false
            for (i in 1..g.n) {
                val next = Communities.relabel(g, now, i)
                val same = next == now[i - 1]
                now[i - 1] = next
                moved = moved || !same
                add(Step(if (same) StepNote.LABEL_KEEP else StepNote.LABEL_CHANGE, i, next, active = setOf(i), groups = now.toList()))
            }
        } while (moved)
        add(Step(StepNote.LABEL_END, v = now.distinct().size, groups = now.toList()))
    }
}
