package com.dontpanicapps.mostlyconnected.engine

/**
 * Livelli generati: grafo nascosto, proprietà, vincoli non ridondanti. A parità di seme, [VERSION],
 * difficoltà e metriche il risultato è identico su ogni dispositivo.
 */
object Generator {
    /** Da aumentare a ogni modifica che cambi i livelli prodotti. */
    const val VERSION = 7

    private const val ATTEMPTS = 14
    private const val CANDIDATES = 3
    private const val REDUNDANCY_ITERATIONS = 350

    private val UNDIRECTED = listOf(
        ConstraintType.EDGES, ConstraintType.DEGREE, ConstraintType.AVERAGE_DEGREE, ConstraintType.DENSITY, ConstraintType.COMPONENTS, ConstraintType.SEPARATED,
        ConstraintType.SHORTEST_PATH, ConstraintType.PATH, ConstraintType.SHORTEST_COUNT, ConstraintType.ECCENTRICITY,
        ConstraintType.DIAMETER, ConstraintType.TRIANGLES, ConstraintType.CLUSTERING, ConstraintType.IS_BRIDGE,
        ConstraintType.BRIDGES, ConstraintType.IS_ARTICULATION, ConstraintType.ARTICULATIONS, ConstraintType.DEGREE_MAX,
        ConstraintType.DEGREE_MIN, ConstraintType.CLOSENESS_MAX, ConstraintType.CLOSENESS_MIN, ConstraintType.CLOSENESS_ONE,
        ConstraintType.BETWEENNESS_MAX, ConstraintType.BETWEENNESS_ZERO, ConstraintType.EDGE_BETWEENNESS_MAX,
        ConstraintType.EDGE_BETWEENNESS_MIN,
        ConstraintType.HAS_CYCLE, ConstraintType.LEAVES, ConstraintType.IS_TREE, ConstraintType.EULER_PATH, ConstraintType.EULER_CYCLE,
        ConstraintType.HAMILTON_PATH, ConstraintType.HAMILTON_CYCLE, ConstraintType.SAME_TYPE, ConstraintType.HOMOPHILIC,
        ConstraintType.HETEROPHILIC, ConstraintType.OVERLAP, ConstraintType.IS_LOCAL_BRIDGE, ConstraintType.LOCAL_BRIDGES,
        ConstraintType.TRANSITIVITY, ConstraintType.ASSORTATIVE, ConstraintType.DISASSORTATIVE, ConstraintType.EDGE_CONNECTIVITY,
        ConstraintType.NODE_CONNECTIVITY, ConstraintType.GIANT_WITHOUT, ConstraintType.ROBUST, ConstraintType.COMMON_NEIGHBOURS,
        ConstraintType.COMMON_MAX, ConstraintType.JACCARD, ConstraintType.JACCARD_MAX, ConstraintType.PREFERENTIAL,
        ConstraintType.PREFERENTIAL_MAX, ConstraintType.ADAMIC_MAX, ConstraintType.HARMONIC_MAX, ConstraintType.KATZ, ConstraintType.KATZ_MAX,
        ConstraintType.EXPECTED_EDGES, ConstraintType.DEGREE_SHARE, ConstraintType.AVERAGE_DISTANCE, ConstraintType.ATTACHMENT,
        ConstraintType.SPAN, ConstraintType.CORE_SIZE, ConstraintType.CORENESS, ConstraintType.DEGENERACY, ConstraintType.CHROMATIC, ConstraintType.PAIRING_SIZE,
        ConstraintType.DEGREE_SEQUENCE, ConstraintType.EGO_EDGES, ConstraintType.EGO_CIRCLES,
    )
    private val DIRECTED = listOf(
        ConstraintType.IN_DEGREE, ConstraintType.OUT_DEGREE, ConstraintType.IN_DEGREE_MAX, ConstraintType.DENSITY,
        ConstraintType.DIRECTED_SHORTEST_PATH, ConstraintType.DIRECTED_PATH, ConstraintType.UNREACHABLE,
        ConstraintType.WEAK_COMPONENTS, ConstraintType.STRONG_COMPONENTS, ConstraintType.SAME_STRONG,
        ConstraintType.RECIPROCITY, ConstraintType.ACYCLIC, ConstraintType.PAGERANK_MAX,
        ConstraintType.MOTIF_CHAIN, ConstraintType.MOTIF_OUT, ConstraintType.MOTIF_IN, ConstraintType.FEED_FORWARD, ConstraintType.FEEDBACK,
    )
    private val BIPARTITE = listOf(
        ConstraintType.DEGREE, ConstraintType.DENSITY, ConstraintType.COMPONENTS, ConstraintType.SHORTEST_PATH,
        ConstraintType.PATH, ConstraintType.SHORTEST_COUNT, ConstraintType.DIAMETER, ConstraintType.FOUR_CYCLES,
        ConstraintType.PROJECTED_EDGES, ConstraintType.PROJECTED_DEGREE, ConstraintType.DEGREE_MAX, ConstraintType.BETWEENNESS_MAX,
    )

    fun typesFor(kind: GraphKind) = when (kind) {
        GraphKind.UNDIRECTED -> UNDIRECTED
        GraphKind.DIRECTED -> DIRECTED
        GraphKind.BIPARTITE -> BIPARTITE
    }

    /** Il tipo di grafo adatto a ripassare una metrica. */
    fun kindFor(metric: Metric) = when (metric.world) {
        Metric.DIRECTED.world, Metric.TRIAD.world -> GraphKind.DIRECTED
        Metric.BIPARTITE.world -> GraphKind.BIPARTITE
        else -> GraphKind.UNDIRECTED
    }

    fun nodesFor(tier: Int) = minOf(9, 5 + (tier + 1) / 2)
    fun constraintsFor(tier: Int) = minOf(6, 3 + tier / 2)
    fun targetDifficulty(tier: Int) = minOf(9.5, 5.0 + 0.5 * tier)

    /**
     * @param tier difficoltà da 0 in su
     * @param metrics metriche che il giocatore ha già incontrato
     * @param focus se indicata, almeno un vincolo riguarda questa metrica
     */
    fun generate(seed: Int, tier: Int, metrics: Set<Metric>, kind: GraphKind = GraphKind.UNDIRECTED, focus: Metric? = null): Level {
        val rng = Prng(seed)
        val types = typesFor(kind).filter { it.metric in metrics }
        val families = types.map { it.metric }.distinct()
        require(families.isNotEmpty()) { "Nessuna metrica disponibile per $kind" }
        val wanted = constraintsFor(tier)
        val target = targetDifficulty(tier)

        var best: Level? = null
        var bestScore = Double.MAX_VALUE
        var good = 0
        // Alcune metriche richiedono una struttura rara: con un focus si cerca più a lungo.
        for (attempt in 0 until if (focus == null) ATTEMPTS else 4 * ATTEMPTS) {
            val hidden = hiddenGraph(nodesFor(tier), kind, rng, typed = Metric.HOMOPHILY in metrics && (focus == Metric.HOMOPHILY || rng.chance(0.3)))
            val slack = rng.int(if (tier < 6) 3 else 2)
            val maxEdges = minOf(Metrics.possibleEdges(hidden), hidden.edgeCount + slack)
            val constraints = extract(hidden, types, families, wanted, focus, rng)
            if (focus != null && constraints.none { it.metric == focus }) continue
            var level = Level("gen-$seed", hidden.shape, maxEdges, constraints, hidden.edges())
            level = dropRedundant(level, rng, focus)
            val valid = !isTrivial(level) && level.constraints.size >= minOf(2, wanted) &&
                (focus == null || level.constraints.any { it.metric == focus })
            val missing = wanted - level.constraints.size
            val score = (if (valid) 0.0 else 1000.0) + 2.0 * missing +
                (if (valid) StrictMath.abs(Solver.difficulty(level, 3) - target) else 0.0)
            if (score < bestScore) {
                best = level
                bestScore = score
            }
            if (valid && missing <= 1 && ++good >= CANDIDATES) break
        }
        val level = checkNotNull(best) { "Nessun livello per $focus con questa difficoltà" }
        return level.copy(constraints = level.constraints.sortedBy { it.type.ordinal })
    }

    /** Alberi casuali in uno o due gruppi, più archi extra. Garantisce che una soluzione esista. */
    private fun hiddenGraph(n: Int, kind: GraphKind, rng: Prng, typed: Boolean): Graph {
        val order = (1..n).toMutableList()
        for (i in n - 1 downTo 1) {
            val j = rng.int(i + 1)
            val x = order[i]; order[i] = order[j]; order[j] = x
        }
        val shape = when (kind) {
            GraphKind.UNDIRECTED -> if (typed) Shape(n, typeB = (n / 2 + 1..n).toSet()) else Shape(n)
            GraphKind.DIRECTED -> Shape(n, directed = true)
            GraphKind.BIPARTITE -> Shape(n, sideA = (1..(n + rng.int(2)) / 2).toSet())
        }
        val split = if (kind != GraphKind.DIRECTED && rng.chance(0.3)) 2 + rng.int(n - 3) else 0
        val group = IntArray(n + 1)
        val rank = IntArray(n + 1)
        order.forEachIndexed { i, v -> group[v] = if (i < split) 1 else 0; rank[v] = i }
        val g = Graph(shape)
        val allowed = shape.allowedEdges
        for (i in 1 until n) {
            val v = order[i]
            val options = allowed.filter { e ->
                e.touches(v) && group[e.u] == group[e.v] && rank[if (e.u == v) e.v else e.u] < i
            }
            if (options.isNotEmpty()) g.flip(rng.pick(options))
        }
        repeat(1 + (rng.next() * n * (if (kind == GraphKind.DIRECTED) 1.0 else 0.7)).toInt()) {
            val e = rng.pick(allowed)
            if (!g.has(e) && group[e.u] == group[e.v]) g.flip(e)
        }
        return g
    }

    private fun extract(g: Graph, types: List<ConstraintType>, families: List<Metric>, wanted: Int, focus: Metric?, rng: Prng): List<Constraint> {
        val out = ArrayList<Constraint>()
        var tries = 0
        while (tries++ < 150 && out.size < wanted) {
            // Prima la metrica, poi il tipo: le metriche con molte varianti non devono dominare.
            val metric = if (focus != null && out.none { it.metric == focus } && tries < 60) focus else rng.pick(families)
            val options = types.filter { it.metric == metric }
            if (options.isEmpty()) continue
            val type = rng.pick(options)
            if (metric == Metric.HOMOPHILY && g.shape.typeB.isEmpty()) continue
            val limit = if (type in REPEATABLE) 2 else 1
            if (out.count { it.type == type } >= limit || out.count { it.metric == metric } >= 2) continue
            // Archi, densità e grado medio dicono la stessa cosa: uno solo per livello.
            if (type in SIZES && out.any { it.type in SIZES }) continue
            if (type == ConstraintType.AVERAGE_DEGREE && focus != Metric.AVERAGE_DEGREE && rng.chance(0.6)) continue
            if (type == ConstraintType.EDGES && (out.any { it.type == ConstraintType.DENSITY } || (focus != Metric.EDGES && rng.chance(0.6)))) continue
            if (type == ConstraintType.DENSITY && (out.any { it.type == ConstraintType.EDGES } || (focus != Metric.DENSITY && rng.chance(0.6)))) continue
            // La sequenza dei gradi dice già quanti archi ci sono e il grado di ognuno.
            if (type in FROM_DEGREES && out.any { it.type == ConstraintType.DEGREE_SEQUENCE } || type == ConstraintType.DEGREE_SEQUENCE && out.any { it.type in FROM_DEGREES }) continue
            val c = candidate(type, g, rng) ?: continue
            if (out.any { it.type == c.type && it.a == c.a && it.b == c.b }) continue
            out.add(c)
        }
        return out
    }

    /** Regole vere per la rete disegnata dal giocatore, tra le misure [metrics]: al più una per tipo, in ordine di percorso. */
    fun proposals(g: Graph, metrics: Set<Metric>, seed: Int): List<Constraint> {
        if (g.edgeCount == 0) return emptyList()
        val rng = Prng(seed)
        return typesFor(g.shape.kind).filter { it.metric in metrics && (it.metric != Metric.HOMOPHILY || g.shape.typeB.isNotEmpty()) }
            .mapNotNull { t -> (1..12).firstNotNullOfOrNull { candidate(t, g, rng) } }
            .filter { Checker.isSatisfied(g, it) }.sortedBy { it.type.ordinal }
    }

    private val SIZES = setOf(ConstraintType.EDGES, ConstraintType.DENSITY, ConstraintType.AVERAGE_DEGREE, ConstraintType.EXPECTED_EDGES)
    private val FROM_DEGREES = SIZES + setOf(ConstraintType.DEGREE, ConstraintType.DEGREE_SHARE, ConstraintType.ATTACHMENT, ConstraintType.PREFERENTIAL, ConstraintType.PREFERENTIAL_MAX, ConstraintType.DEGREE_MAX, ConstraintType.DEGREE_MIN, ConstraintType.EULER_PATH, ConstraintType.EULER_CYCLE, ConstraintType.ASSORTATIVE, ConstraintType.DISASSORTATIVE)
    private val REPEATABLE = setOf(
        ConstraintType.DEGREE, ConstraintType.SHORTEST_PATH, ConstraintType.IN_DEGREE, ConstraintType.OUT_DEGREE,
    )

    /** Un vincolo vero per [g] del tipo richiesto, oppure null se con questi nodi sarebbe falso o poco interessante. */
    private fun candidate(type: ConstraintType, g: Graph, rng: Prng): Constraint? {
        val n = g.n
        var a = 1 + rng.int(n)
        var b = 1 + rng.int(n - 1)
        if (b >= a) b++
        if (type.metric == Metric.EDGE_BETWEENNESS || type == ConstraintType.IS_BRIDGE || type == ConstraintType.OVERLAP || type == ConstraintType.IS_LOCAL_BRIDGE || type == ConstraintType.SPAN) {
            val e = rng.pick(g.edges().ifEmpty { return null })
            a = e.u; b = e.v
        }
        if (type == ConstraintType.PROJECTED_DEGREE) a = rng.pick(g.shape.sideA.sorted())
        val probe = Constraint(type, a, b)
        fun whole() = Checker.value(g, probe).let { if (it.isInfinite()) INFINITE else it.toInt() }
        fun pair() = if (g.directed) Constraint(type, a, b) else Constraint(type, minOf(a, b), maxOf(a, b))
        return when (type) {
            ConstraintType.DENSITY -> Checker.ratio(g.edgeCount, Metrics.possibleEdges(g)).let { Constraint(type, p = it.p, q = it.q) }
            ConstraintType.AVERAGE_DEGREE -> Checker.ratio(2 * g.edgeCount, n).let { Constraint(type, p = it.p, q = it.q) }
            ConstraintType.EXPECTED_EDGES -> Checker.ratio(g.edgeCount, Metrics.possibleEdges(g)).takeIf { it.q <= 7 }?.let { Constraint(type, p = it.p, q = it.q) }
            ConstraintType.DEGREE_SHARE -> {
                val k = Metrics.degree(g, a)
                Checker.ratio((1..n).count { Metrics.degree(g, it) == k }, n).takeIf { it.q > 1 && k > 0 }?.let { Constraint(type, v = k, p = it.p, q = it.q) }
            }
            ConstraintType.AVERAGE_DISTANCE -> Metrics.totalDistance(g).takeIf { it != INFINITE }?.let { Checker.ratio(it, Metrics.possibleEdges(g)) }?.let { Constraint(type, p = it.p, q = it.q) }
            ConstraintType.ATTACHMENT -> Checker.ratio(Metrics.degree(g, a), 2 * g.edgeCount).takeIf { it.p > 0 && it.q <= 12 }?.let { Constraint(type, a, p = it.p, q = it.q) }
            ConstraintType.KATZ -> Checker.ratio(Metrics.katzQuarters(g, a), 4).takeIf { it.p > 0 }?.let { Constraint(type, a, p = it.p, q = it.q) }
            ConstraintType.CLUSTERING -> {
                val d = Metrics.degree(g, a)
                if (d < 3) null
                else Checker.ratio(Metrics.neighbourLinks(g, a), d * (d - 1) / 2).let { Constraint(type, a, p = it.p, q = it.q) }
            }
            ConstraintType.RECIPROCITY -> Checker.ratio(Metrics.reciprocated(g).size, g.edgeCount)
                .takeIf { it.p > 0 }?.let { Constraint(type, p = it.p, q = it.q) }
            ConstraintType.SEPARATED, ConstraintType.UNREACHABLE, ConstraintType.IS_BRIDGE, ConstraintType.SAME_STRONG ->
                (if (type == ConstraintType.UNREACHABLE) probe else pair()).takeIf { Checker.isSatisfied(g, it) }
            ConstraintType.SHORTEST_PATH, ConstraintType.DIRECTED_SHORTEST_PATH ->
                whole().takeIf { it in 2 until INFINITE }?.let { pair().copy(v = it) }
            ConstraintType.PATH, ConstraintType.DIRECTED_PATH -> {
                val lengths = (3..5).filter { it < n && Metrics.simplePath(g, a, b, it) != null }
                if (lengths.isEmpty()) null else pair().copy(v = rng.pick(lengths))
            }
            // Un ponte locale vero, che ha un'altra strada ma lunga.
            ConstraintType.SPAN -> whole().takeIf { it in 3 until INFINITE }?.let { pair().copy(v = it) }
            ConstraintType.CORE_SIZE -> (if (rng.chance(0.6)) 2 else 3).let { k -> Cores.core(g, k).size.takeIf { it > 0 }?.let { Constraint(type, v = it, p = k) } }
            ConstraintType.CORENESS -> whole().takeIf { it > 1 && Metrics.degree(g, a) > it }?.let { Constraint(type, a, v = it) }
            ConstraintType.DEGENERACY -> whole().takeIf { it > 1 }?.let { Constraint(type, v = it) }
            ConstraintType.CHROMATIC -> whole().takeIf { it > 2 }?.let { Constraint(type, v = it) }
            ConstraintType.PAIRING_SIZE -> whole().takeIf { it > 1 }?.let { Constraint(type, v = it) }
            ConstraintType.DEGREE_SEQUENCE -> (1..n).map { Metrics.degree(g, it) }.takeIf { it.max() < 8 && it.distinct().size > 2 }?.let { Constraint(type, v = Checker.sequence(it)) }
            ConstraintType.EGO_EDGES -> whole().takeIf { it > Metrics.degree(g, a) }?.let { Constraint(type, a, v = it) }
            ConstraintType.EGO_CIRCLES -> whole().takeIf { it > 1 && Local.egoEdges(g, a).size > Metrics.degree(g, a) }?.let { Constraint(type, a, v = it) }
            ConstraintType.MOTIF_CHAIN, ConstraintType.MOTIF_OUT, ConstraintType.MOTIF_IN, ConstraintType.FEED_FORWARD, ConstraintType.FEEDBACK -> whole().takeIf { it > 0 }?.let { Constraint(type, v = it) }
            ConstraintType.SHORTEST_COUNT -> whole().takeIf { it >= 2 }?.let { pair().copy(v = it) }
            ConstraintType.IS_ARTICULATION, ConstraintType.CLOSENESS_ONE ->
                Constraint(type, a).takeIf { Checker.isSatisfied(g, it) }
            ConstraintType.BETWEENNESS_ZERO ->
                Constraint(type, a).takeIf { Metrics.degree(g, a) > 1 && Checker.isSatisfied(g, it) }
            ConstraintType.ACYCLIC, ConstraintType.IS_BIPARTITE -> Constraint(type).takeIf { Checker.isSatisfied(g, it) }
            ConstraintType.DEGREE, ConstraintType.PROJECTED_DEGREE -> whole().takeIf { it > 0 }?.let { Constraint(type, a, v = it) }
            ConstraintType.IN_DEGREE, ConstraintType.OUT_DEGREE -> Constraint(type, a, v = whole())
            ConstraintType.ECCENTRICITY -> whole().takeIf { it in 2 until INFINITE }?.let { Constraint(type, a, v = it) }
            ConstraintType.DIAMETER -> whole().takeIf { it in 2 until INFINITE }?.let { Constraint(type, v = it) }
            ConstraintType.FOUR_CYCLES, ConstraintType.PROJECTED_EDGES -> whole().takeIf { it > 0 }?.let { Constraint(type, v = it) }
            ConstraintType.HAS_CYCLE -> (3..n).filter { Metrics.cycleOf(g, it) != null }.let { if (it.isEmpty()) null else Constraint(type, v = rng.pick(it)) }
            ConstraintType.IS_TREE, ConstraintType.EULER_PATH, ConstraintType.EULER_CYCLE, ConstraintType.HAMILTON_PATH, ConstraintType.HAMILTON_CYCLE,
            ConstraintType.HOMOPHILIC, ConstraintType.HETEROPHILIC, ConstraintType.ASSORTATIVE, ConstraintType.DISASSORTATIVE ->
                Constraint(type).takeIf { Checker.isSatisfied(g, it) }
            ConstraintType.SAME_TYPE -> Checker.ratio(Metrics.sameTypeEdges(g).size, g.edgeCount).let { Constraint(type, p = it.p, q = it.q) }
            ConstraintType.TRANSITIVITY -> Checker.ratio(3 * Metrics.triangles(g), Metrics.openAndClosedTriples(g)).takeIf { it.p > 0 && it.q <= 12 }?.let { Constraint(type, p = it.p, q = it.q) }
            ConstraintType.OVERLAP -> Metrics.overlap(g, a, b).let { (x, y) -> Checker.ratio(x, y) }.takeIf { it.p > 0 }?.let { Constraint(type, a, b, p = it.p, q = it.q) }
            ConstraintType.IS_LOCAL_BRIDGE -> pair().takeIf { Checker.isSatisfied(g, it) && !Metrics.isBridge(g, Edge(it.a, it.b)) }
            ConstraintType.EDGE_CONNECTIVITY, ConstraintType.NODE_CONNECTIVITY -> whole().takeIf { it > 1 }?.let { Constraint(type, v = it) }
            ConstraintType.GIANT_WITHOUT -> whole().takeIf { it < n - 1 }?.let { Constraint(type, a, v = it) }
            ConstraintType.ROBUST -> whole().takeIf { it > n / 2 }?.let { Constraint(type, v = it) }
            ConstraintType.COMMON_NEIGHBOURS -> whole().takeIf { it > 0 }?.let { pair().copy(v = it) }
            ConstraintType.PREFERENTIAL -> whole().takeIf { it > 1 }?.let { pair().copy(v = it) }
            ConstraintType.JACCARD -> Checker.ratio(Metrics.common(g, a, b).countOneBits(), (g.adj[a] or g.adj[b]).countOneBits())
                .takeIf { it.p > 0 && it.q > 1 }?.let { pair().copy(p = it.p, q = it.q) }
            ConstraintType.COMMON_MAX, ConstraintType.JACCARD_MAX, ConstraintType.PREFERENTIAL_MAX, ConstraintType.ADAMIC_MAX -> {
                val all = Metrics.scores(g, checkNotNull(type.score))
                val best = all.values.maxOrNull() ?: return null
                val top = all.filterValues { best - it < Checker.EPS }.keys.toList()
                if (best <= 0 || top.size > 2) null else rng.pick(top).let { Constraint(type, it.u, it.v) }
            }
            else -> if (type.isRanking) {
                // Con troppi pari merito il vincolo sarebbe vero quasi gratis.
                val c = if (type.metric == Metric.EDGE_BETWEENNESS) probe else Constraint(type, a)
                c.takeIf { Checker.isSatisfied(g, it) && Checker.tiesAtBest(g, it) <= 2 }
            } else Constraint(type, v = whole())
        }
    }

    // --- Giochi con il grafo dato -----------------------------------------------------------

    /** Giochi disponibili con le misure note. */
    fun playsFor(metrics: Set<Metric>): List<Play> = buildList {
        if (Metric.EULER in metrics || Metric.HAMILTON in metrics) add(Play.TRACE)
        if (Metric.ATTACK in metrics) add(Play.ATTACK)
        if (Metric.COMMON_NEIGHBOURS in metrics && Metric.JACCARD in metrics) add(Play.PREDICT)
    }

    /** Un livello di percorso, attacco o previsione. Il grafo è scelto perché la risposta non sia ovvia. */
    fun special(play: Play, seed: Int, tier: Int, metrics: Set<Metric>): Level {
        val rng = Prng(seed)
        val n = minOf(10, 6 + tier / 2)
        repeat(400) {
            val g = hiddenGraph(n, GraphKind.UNDIRECTED, rng, typed = false)
            if (Metrics.components(g).size > 1) return@repeat
            repeat(rng.int(n / 2 + 1)) { val e = rng.pick(g.shape.allowedEdges); if (!g.has(e)) g.flip(e) }
            val level = when (play) {
                Play.TRACE -> trace(g, seed, rng, metrics)
                Play.ATTACK -> attack(g, seed, rng, tier)
                Play.PREDICT -> predict(g, seed, metrics)
                else -> error("$play non si genera qui: vedi generate e Scenarios")
            }
            if (level != null) return level
        }
        error("Nessun livello di tipo $play per il seme $seed")
    }

    private fun trace(g: Graph, seed: Int, rng: Prng, metrics: Set<Metric>): Level? {
        val euler = Metric.EULER in metrics && (Metric.HAMILTON !in metrics || rng.chance(0.5))
        val cycle = rng.chance(0.4)
        val answer: List<Int>
        val constraints: List<Constraint>
        if (euler) {
            if (g.edgeCount < g.n || (if (cycle) !Metrics.hasEulerCycle(g) else Metrics.oddNodes(g).size != 2)) return null
            answer = Metrics.eulerPath(g) ?: return null
            constraints = listOfNotNull(Constraint(ConstraintType.TRACE_EVERY_EDGE), if (cycle) Constraint(ConstraintType.TRACE_CLOSED) else null)
        } else {
            // Troppi archi rendono facile trovare un percorso.
            if (g.edgeCount > g.n + 4 || g.edgeCount <= g.n) return null
            answer = (if (cycle) Metrics.hamiltonCycle(g) else Metrics.hamiltonPath(g)) ?: return null
            constraints = listOfNotNull(
                Constraint(ConstraintType.TRACE_EVERY_NODE), if (cycle) Constraint(ConstraintType.TRACE_CLOSED) else Constraint(ConstraintType.TRACE_FROM, answer.first()),
            )
        }
        return Level("trace-$seed", g.shape, g.edgeCount, constraints, emptyList(), Play.TRACE, g.edges(), Marks(trail = answer))
    }

    private fun attack(g: Graph, seed: Int, rng: Prng, tier: Int): Level? {
        val budget = if (tier < 3) 1 + rng.int(2) else 2 + rng.int(2)
        val (best, nodes) = Puzzle.bestAttack(g.shape, g.edges(), budget)
        val hubs = (1..g.n).sortedByDescending { Metrics.degree(g, it) }.take(budget)
        val obvious = Metrics.giant(g, hubs.fold(0) { x, i -> x or (1 shl i) })
        // Interessante se togliere i nodi con più archi non basta, o se il caso farebbe molto peggio.
        if (best > (g.n - budget) / 2 + 1 || best < 1 || (obvious == best && !rng.chance(0.3))) return null
        return Level(
            "attack-$seed", g.shape, budget, listOf(Constraint(ConstraintType.ATTACK_GIANT, v = best)), emptyList(), Play.ATTACK, g.edges(), Marks(nodes = nodes),
        )
    }

    private fun predict(g: Graph, seed: Int, metrics: Set<Metric>): Level? {
        val asked = listOf(ConstraintType.PREDICT_COMMON, ConstraintType.PREDICT_JACCARD, ConstraintType.PREDICT_PREFERENTIAL, ConstraintType.PREDICT_ADAMIC).filter { it.metric in metrics }
        val level = Level("predict-$seed", g.shape, asked.size, asked.map { Constraint(it) }, emptyList(), Play.PREDICT, g.edges())
        val answers = Puzzle.predictions(level)
        if (answers.values.any { it.isEmpty() || it.size > 2 } || answers.values.map { it.toSet() }.distinct().size < 2) return null
        return level.copy(answer = Marks(pairs = answers.mapValues { it.value.first() }))
    }

    private fun dropRedundant(level: Level, rng: Prng, focus: Metric?): Level {
        val kept = level.constraints.toMutableList()
        for (i in kept.indices.reversed()) {
            if (focus != null && kept[i].metric == focus && kept.count { it.metric == focus } == 1) continue
            if (Solver.solve(level.copy(constraints = kept), rng, REDUNDANCY_ITERATIONS, violate = i) == null) kept.removeAt(i)
        }
        return level.copy(constraints = kept)
    }

    /** Vero se il livello si risolve con uno schema banale: vuoto, completo, catena, anello o stella. */
    fun isTrivial(level: Level): Boolean {
        val s = level.shape
        fun graph(pairs: List<Pair<Int, Int>>) = Graph(s, pairs.mapNotNull { (a, b) ->
            when {
                s.allows(a, b) -> s.edge(a, b)
                else -> null
            }
        })
        val chain = (1 until s.n).map { it to it + 1 }
        val stars = (1..s.n).flatMap { h ->
            val leaves = (1..s.n).filter { it != h }
            listOfNotNull(leaves.map { h to it }, if (s.directed) leaves.map { it to h } else null)
        }
        return (listOf(emptyList(), chain, chain + (s.n to 1)) + stars).any { Checker.isSolved(graph(it), level) } ||
            Checker.isSolved(Graph(s, s.allowedEdges), level)
    }
}
