package com.dontpanicapps.mostlyconnected.engine

import kotlin.math.abs

/** Valore attuale di un vincolo, in forma strutturata: la frase la compone l'interfaccia. */
sealed interface Reading {
    data class Count(val value: Int) : Reading
    data class Ratio(val p: Int, val q: Int) : Reading
    /** Valore decimale di una centralità; [best] è il massimo o minimo della componente. */
    data class Ranked(val value: Double, val best: Double) : Reading
    data class Decimal(val value: Double) : Reading
    data class YesNo(val holds: Boolean) : Reading
    /** Nodi non collegati, oppure eccentricità e diametro di un grafo non connesso. */
    data object Infinite : Reading
    /** Un massimo o minimo richiede una componente di almeno [Checker.MIN_COMPONENT] nodi. */
    data object ComponentTooSmall : Reading
    data object MissingEdge : Reading
    data object TooFewNeighbours : Reading
    /** Assortatività con tutti i gradi uguali, od omofilia con archi su un solo tipo. */
    data object Undefined : Reading
    /** La coppia è già collegata, quindi non c'è nulla da prevedere. */
    data object AlreadyLinked : Reading
    /** Coppia indicata dal giocatore, con il suo punteggio e il migliore. */
    data class Pair(val edge: Edge, val score: Ranked) : Reading
    data object Missing : Reading
    /** Quanti nodi o archi non rispettano la regola del vincolo. */
    data class Failing(val count: Int) : Reading
    /** Il primo taglio che non toccava l'arco più attraversato. */
    data class WrongCut(val index: Int) : Reading
}

/** Cosa mostrare sulla tavola per spiegare il valore di un vincolo. */
data class Evidence(
    val nodes: List<Int> = emptyList(),
    val edges: List<Edge> = emptyList(),
    val groups: List<List<Int>> = emptyList(),
    val nodeValues: Map<Int, Double> = emptyMap(),
    val edgeValues: Map<Edge, Double> = emptyMap(),
    val projected: List<Edge> = emptyList(),
    /** Per i cammini: a quale passo si attraversa ogni arco, partendo da 1. */
    val steps: Map<Edge, Int> = emptyMap(),
    /** Punteggi di coppie non collegate, per le previsioni. */
    val pairValues: Map<Edge, Double> = emptyMap(),
)

data class Check(val constraint: Constraint, val ok: Boolean, val reading: Reading)

/** Validazione: giudica i vincoli, mai la somiglianza con una soluzione nota. */
object Checker {
    const val EPS = 1e-9
    const val MIN_COMPONENT = 3

    fun isSolved(g: Graph, level: Level) =
        g.edgeCount <= level.maxEdges && level.constraints.all { isSatisfied(g, it) }

    fun checkAll(g: Graph, level: Level) = level.constraints.map { check(g, it) }

    fun check(g: Graph, c: Constraint) = Check(c, isSatisfied(g, c), reading(g, c))

    fun isSatisfied(g: Graph, c: Constraint) = violation(g, c) < EPS

    /** 0 se rispettato, altrimenti la distanza dal valore richiesto. Serve anche al risolutore. */
    fun violation(g: Graph, c: Constraint): Double {
        val x = value(g, c)
        return when (c.type) {
            ConstraintType.SEPARATED, ConstraintType.UNREACHABLE -> x
            ConstraintType.PATH, ConstraintType.IS_BRIDGE, ConstraintType.IS_ARTICULATION, ConstraintType.DIRECTED_PATH,
            ConstraintType.SAME_STRONG, ConstraintType.ACYCLIC, ConstraintType.IS_BIPARTITE, ConstraintType.HAS_CYCLE,
            ConstraintType.IS_TREE, ConstraintType.EULER_PATH, ConstraintType.EULER_CYCLE, ConstraintType.HAMILTON_PATH,
            ConstraintType.HAMILTON_CYCLE, ConstraintType.HOMOPHILIC, ConstraintType.HETEROPHILIC, ConstraintType.IS_LOCAL_BRIDGE -> 1 - x
            // Oltre lo zero in una direzione o nell'altra; -9 indica che non è definita.
            ConstraintType.ASSORTATIVE -> if (x > EPS) 0.0 else 0.5 - maxOf(x, -1.0) / 2
            ConstraintType.DISASSORTATIVE -> if (x < -EPS && x > -2) 0.0 else 0.5 + maxOf(x, 0.0) / 2
            ConstraintType.ROBUST -> maxOf(0.0, c.v - x)
            ConstraintType.AVERAGE_DEGREE, ConstraintType.DENSITY, ConstraintType.CLUSTERING, ConstraintType.RECIPROCITY, ConstraintType.SAME_TYPE, ConstraintType.OVERLAP,
            ConstraintType.TRANSITIVITY, ConstraintType.JACCARD -> abs(x - c.p.toDouble() / c.q)
            ConstraintType.CLOSENESS_ONE -> abs(x - 1)
            ConstraintType.EXPECTED_EDGES, ConstraintType.DEGREE_SHARE, ConstraintType.AVERAGE_DISTANCE, ConstraintType.ATTACHMENT, ConstraintType.KATZ -> abs(x - c.p.toDouble() / c.q)
            ConstraintType.AVERAGE_DISTANCE_MAX -> maxOf(0.0, x - c.p.toDouble() / c.q)
            ConstraintType.AVERAGE_CLUSTERING_MIN -> maxOf(0.0, c.p.toDouble() / c.q - x)
            ConstraintType.REWIRED_MAX -> maxOf(0.0, x - c.v)
            ConstraintType.FROM_MATRIX, ConstraintType.DEGREE_SEQUENCE -> x
            ConstraintType.BETWEENNESS_ZERO -> x
            else -> if (c.type.isRanking || c.type.isPairMax) x else abs(x - c.v)
        }
    }

    private fun num(i: Int) = if (i == INFINITE) Double.POSITIVE_INFINITY else i.toDouble()
    private fun num(b: Boolean) = if (b) 1.0 else 0.0

    /**
     * Valore grezzo del vincolo. Per massimi e minimi è lo scarto dal valore migliore; 1 se la
     * componente è troppo piccola, 2 se l'arco manca. Per "separati" e "non raggiungibile" è 1 se
     * b è raggiungibile da a.
     */
    fun value(g: Graph, c: Constraint): Double = when (c.type) {
        ConstraintType.EDGES -> num(g.edgeCount)
        ConstraintType.DEGREE, ConstraintType.OUT_DEGREE -> num(Metrics.degree(g, c.a))
        ConstraintType.AVERAGE_DEGREE -> 2.0 * g.edgeCount / g.n
        ConstraintType.DENSITY -> g.edgeCount.toDouble() / Metrics.possibleEdges(g)
        ConstraintType.COMPONENTS -> num(Metrics.components(g).size)
        ConstraintType.SEPARATED, ConstraintType.UNREACHABLE -> num(Metrics.reach(g, c.a) hasBit c.b)
        ConstraintType.SHORTEST_PATH, ConstraintType.DIRECTED_SHORTEST_PATH -> num(Metrics.distances(g, c.a)[c.b])
        ConstraintType.PATH, ConstraintType.DIRECTED_PATH -> num(Metrics.simplePath(g, c.a, c.b, c.v) != null)
        ConstraintType.SHORTEST_COUNT -> num(Metrics.shortestPathCount(g, c.a, c.b))
        ConstraintType.ECCENTRICITY -> num(Metrics.eccentricity(g, c.a))
        ConstraintType.DIAMETER -> num(Metrics.diameter(g))
        ConstraintType.TRIANGLES -> num(Metrics.triangles(g))
        ConstraintType.CLUSTERING -> Metrics.clustering(g, c.a)
        ConstraintType.IS_BRIDGE -> num(Metrics.isBridge(g, Edge(c.a, c.b)))
        ConstraintType.BRIDGES -> num(Metrics.bridges(g).size)
        ConstraintType.IS_ARTICULATION -> num(c.a in Metrics.articulationPoints(g))
        ConstraintType.ARTICULATIONS -> num(Metrics.articulationPoints(g).size)
        ConstraintType.CLOSENESS_ONE -> if (component(g, c).countOneBits() < MIN_COMPONENT) 0.0 else Metrics.closeness(g)[c.a]
        ConstraintType.BETWEENNESS_ZERO -> if (component(g, c).countOneBits() < MIN_COMPONENT) 1.0 else Metrics.betweenness(g)[c.a]
        ConstraintType.EDGE_BETWEENNESS_MAX, ConstraintType.EDGE_BETWEENNESS_MIN ->
            if (!g.has(c.a, c.b)) 2.0 else ranked(g, c)?.let { abs(it.best - it.value) } ?: 1.0
        ConstraintType.DEGREE_MAX, ConstraintType.DEGREE_MIN, ConstraintType.CLOSENESS_MAX, ConstraintType.CLOSENESS_MIN,
        ConstraintType.BETWEENNESS_MAX, ConstraintType.IN_DEGREE_MAX, ConstraintType.HARMONIC_MAX, ConstraintType.KATZ_MAX, ConstraintType.PAGERANK_MAX -> ranked(g, c)?.let { abs(it.best - it.value) } ?: 1.0
        ConstraintType.IN_DEGREE -> num(Metrics.degree(g.reversed(), c.a))
        ConstraintType.WEAK_COMPONENTS -> num(Metrics.components(g.undirected()).size)
        ConstraintType.STRONG_COMPONENTS -> num(Metrics.strongComponents(g).size)
        ConstraintType.SAME_STRONG -> num((Metrics.reach(g, c.a) hasBit c.b) && (Metrics.reach(g, c.b) hasBit c.a))
        ConstraintType.RECIPROCITY -> g.edgeCount.let { if (it == 0) 0.0 else Metrics.reciprocated(g).size.toDouble() / it }
        ConstraintType.ACYCLIC -> num(Metrics.isAcyclic(g))
        ConstraintType.IS_BIPARTITE -> num(Metrics.twoColouring(g) != null)
        ConstraintType.FOUR_CYCLES -> num(Metrics.fourCycles(g))
        ConstraintType.PROJECTED_EDGES -> num(Metrics.projectedEdges(g).size)
        ConstraintType.PROJECTED_DEGREE -> num(Metrics.projectedNeighbours(g, c.a).countOneBits())
        ConstraintType.HAS_CYCLE -> num(Metrics.cycleOf(g, c.v) != null)
        ConstraintType.IS_TREE -> num(Metrics.isTree(g))
        ConstraintType.LEAVES -> num(Metrics.leaves(g).size)
        ConstraintType.EULER_PATH -> num(Metrics.hasEulerPath(g))
        ConstraintType.EULER_CYCLE -> num(Metrics.hasEulerCycle(g))
        ConstraintType.HAMILTON_PATH -> num(Metrics.hasHamiltonPath(g))
        ConstraintType.HAMILTON_CYCLE -> num(Metrics.hasHamiltonCycle(g))
        ConstraintType.SAME_TYPE -> g.edgeCount.let { if (it == 0) 0.0 else Metrics.sameTypeEdges(g).size.toDouble() / it }
        ConstraintType.HOMOPHILIC -> num(Metrics.mixing(g).first > 0)
        ConstraintType.HETEROPHILIC -> num(Metrics.mixing(g).first < 0)
        ConstraintType.OVERLAP -> if (!g.has(c.a, c.b)) -1.0 else Metrics.overlap(g, c.a, c.b).let { (p, q) -> if (q == 0) 0.0 else p.toDouble() / q }
        ConstraintType.IS_LOCAL_BRIDGE -> num(Metrics.isLocalBridge(g, Edge(c.a, c.b)))
        ConstraintType.LOCAL_BRIDGES -> num(Metrics.localBridges(g).size)
        ConstraintType.TRANSITIVITY -> Metrics.openAndClosedTriples(g).let { if (it == 0) 0.0 else 3.0 * Metrics.triangles(g) / it }
        ConstraintType.ASSORTATIVE, ConstraintType.DISASSORTATIVE -> Metrics.assortativity(g) ?: -9.0
        ConstraintType.EDGE_CONNECTIVITY -> num(Metrics.edgeConnectivity(g))
        ConstraintType.NODE_CONNECTIVITY -> num(Metrics.nodeConnectivity(g))
        ConstraintType.GIANT_WITHOUT -> num(Metrics.giantWithout(g, c.a))
        ConstraintType.ROBUST -> num(Metrics.worstLoss(g))
        ConstraintType.EXPECTED_EDGES -> g.edgeCount.toDouble() / Metrics.possibleEdges(g)
        ConstraintType.DEGREE_SHARE -> (1..g.n).count { Metrics.degree(g, it) == c.v }.toDouble() / g.n
        ConstraintType.AVERAGE_DISTANCE, ConstraintType.AVERAGE_DISTANCE_MAX ->
            Metrics.totalDistance(g).let { if (it == INFINITE) Double.POSITIVE_INFINITY else it.toDouble() / Metrics.possibleEdges(g) }
        ConstraintType.AVERAGE_CLUSTERING_MIN -> (1..g.n).sumOf { Metrics.clustering(g, it) } / g.n
        ConstraintType.FROM_MATRIX -> num((Matrices.pack(g) xor c.v).countOneBits())
        ConstraintType.REWIRED_MAX -> num(Metrics.ring(g.n, c.b).count { !g.has(it) })
        ConstraintType.KATZ -> Metrics.katz(g)[c.a]
        ConstraintType.ATTACHMENT -> g.edgeCount.let { if (it == 0) 0.0 else Metrics.degree(g, c.a) / (2.0 * it) }
        ConstraintType.COMMON_NEIGHBOURS, ConstraintType.JACCARD, ConstraintType.PREFERENTIAL -> Metrics.score(g, c.type.score!!, c.a, c.b)
        ConstraintType.COMMON_MAX, ConstraintType.JACCARD_MAX, ConstraintType.PREFERENTIAL_MAX, ConstraintType.ADAMIC_MAX -> {
            // 2 se la coppia è già collegata, 1 in più se il suo punteggio è zero: sarebbe una previsione vuota.
            val own = Metrics.score(g, c.type.score!!, c.a, c.b)
            if (g.has(c.a, c.b)) 2.0 else Metrics.scores(g, c.type.score!!).values.max() - own + (if (own == 0.0) 1 else 0)
        }
        ConstraintType.SPAN -> if (!g.has(c.a, c.b)) -1.0 else num(Metrics.span(g, c.a, c.b))
        ConstraintType.CORE_SIZE -> num(Cores.core(g, c.p).size)
        ConstraintType.CORENESS -> num(Cores.numbers(g)[c.a])
        ConstraintType.DEGENERACY -> num(Cores.numbers(g).max())
        ConstraintType.MOTIF_CHAIN, ConstraintType.MOTIF_OUT, ConstraintType.MOTIF_IN, ConstraintType.FEED_FORWARD, ConstraintType.FEEDBACK -> num(Motifs.count(g, c.type))
        ConstraintType.CHROMATIC -> num(Matchings.chromatic(g))
        ConstraintType.PAIRING_SIZE -> num(Matchings.pairing(g).size)
        ConstraintType.DEGREE_SEQUENCE -> (1..g.n).sumOf { abs(Metrics.degree(g, it) - digit(c.v, it)) }.toDouble()
        ConstraintType.GREEDY_STEPS -> Local.greedy(g, c.a, c.b)?.let { it.size - 1.0 } ?: Double.POSITIVE_INFINITY
        ConstraintType.EGO_EDGES -> num(Local.egoEdges(g, c.a).size)
        ConstraintType.EGO_CIRCLES -> num(Local.circles(g, c.a).size)
        else -> error("${c.type} si valuta con Puzzle")
    }

    /** Il grado chiesto al nodo [i] da una sequenza scritta in base otto. */
    fun digit(sequence: Int, i: Int) = sequence ushr 3 * (i - 1) and 7
    fun sequence(degrees: List<Int>) = degrees.foldIndexed(0) { i, x, k -> x or (k shl 3 * i) }

    /** I nodi con cui si confronta: la componente, oppure tutta la rete per le centralità definite anche se non è connessa. */
    private fun component(g: Graph, c: Constraint) = when (c.type) {
        ConstraintType.HARMONIC_MAX, ConstraintType.KATZ_MAX, ConstraintType.PAGERANK_MAX -> (1 shl g.n + 1) - 2
        ConstraintType.IN_DEGREE_MAX -> Metrics.reach(g.undirected(), c.a)
        else -> Metrics.reach(g, c.a)
    }

    /** Valori della centralità a cui si riferisce il vincolo, oppure null se non è una centralità di nodo. */
    private fun nodeCentrality(g: Graph, t: ConstraintType): DoubleArray? = when (t) {
        ConstraintType.DEGREE_MAX, ConstraintType.DEGREE_MIN -> Metrics.degreeCentrality(g)
        ConstraintType.CLOSENESS_MAX, ConstraintType.CLOSENESS_MIN, ConstraintType.CLOSENESS_ONE -> Metrics.closeness(g)
        ConstraintType.BETWEENNESS_MAX, ConstraintType.BETWEENNESS_ZERO -> Metrics.betweenness(g)
        ConstraintType.IN_DEGREE_MAX -> Metrics.inDegreeCentrality(g)
        ConstraintType.HARMONIC_MAX -> Metrics.harmonic(g)
        ConstraintType.KATZ_MAX -> Metrics.katz(g)
        ConstraintType.PAGERANK_MAX -> Metrics.pageRank(g)
        else -> null
    }

    private fun wantsMax(t: ConstraintType) =
        t != ConstraintType.DEGREE_MIN && t != ConstraintType.CLOSENESS_MIN && t != ConstraintType.EDGE_BETWEENNESS_MIN

    private fun ranked(g: Graph, c: Constraint): Reading.Ranked? {
        val comp = component(g, c)
        if (comp.countOneBits() < MIN_COMPONENT) return null
        val centrality = nodeCentrality(g, c.type)
        val own: Double
        val all: List<Double>
        if (centrality != null) {
            own = centrality[c.a]
            all = comp.bits().map { centrality[it] }
        } else {
            val e = Metrics.edgeBetweenness(g)
            own = e[Edge(c.a, c.b)] ?: return null
            all = e.filterKeys { comp hasBit it.u }.values.toList()
        }
        return Reading.Ranked(own, if (wantsMax(c.type)) all.max() else all.min())
    }

    /** Quanti nodi (o archi) della componente condividono il valore migliore: serve a scartare vincoli vuoti. */
    internal fun tiesAtBest(g: Graph, c: Constraint): Int {
        val r = ranked(g, c) ?: return Int.MAX_VALUE
        val comp = component(g, c)
        val values = nodeCentrality(g, c.type)?.let { x -> comp.bits().map { x[it] } }
            ?: Metrics.edgeBetweenness(g).filterKeys { comp hasBit it.u }.values.toList()
        return values.count { abs(it - r.best) < EPS }
    }

    fun reading(g: Graph, c: Constraint): Reading {
        fun count(d: Double) = if (d.isInfinite()) Reading.Infinite else Reading.Count(d.toInt())
        return when (c.type) {
            ConstraintType.AVERAGE_DEGREE -> ratio(2 * g.edgeCount, g.n)
            ConstraintType.DENSITY, ConstraintType.EXPECTED_EDGES -> ratio(g.edgeCount, Metrics.possibleEdges(g))
            ConstraintType.FROM_MATRIX -> Reading.Failing(value(g, c).toInt())
            ConstraintType.DEGREE_SEQUENCE -> Reading.Failing((1..g.n).count { Metrics.degree(g, it) != digit(c.v, it) })
            ConstraintType.SPAN -> if (!g.has(c.a, c.b)) Reading.MissingEdge else count(value(g, c))
            ConstraintType.DEGREE_SHARE -> ratio((1..g.n).count { Metrics.degree(g, it) == c.v }, g.n)
            ConstraintType.AVERAGE_DISTANCE ->
                Metrics.totalDistance(g).let { if (it == INFINITE) Reading.Infinite else ratio(it, Metrics.possibleEdges(g)) }
            ConstraintType.AVERAGE_DISTANCE_MAX -> value(g, c).let { if (it.isInfinite()) Reading.Infinite else Reading.Decimal(it) }
            ConstraintType.AVERAGE_CLUSTERING_MIN -> Reading.Decimal(value(g, c))
            ConstraintType.KATZ -> ratio(Metrics.katzQuarters(g, c.a), 4)
            ConstraintType.ATTACHMENT -> ratio(Metrics.degree(g, c.a), 2 * g.edgeCount)
            ConstraintType.CLUSTERING -> Metrics.degree(g, c.a).let { d ->
                if (d < 2) Reading.TooFewNeighbours else ratio(Metrics.neighbourLinks(g, c.a), d * (d - 1) / 2)
            }
            ConstraintType.RECIPROCITY -> ratio(Metrics.reciprocated(g).size, g.edgeCount)
            ConstraintType.IS_BRIDGE -> if (!g.has(c.a, c.b)) Reading.MissingEdge else Reading.YesNo(value(g, c) == 1.0)
            ConstraintType.SEPARATED, ConstraintType.UNREACHABLE -> Reading.YesNo(value(g, c) == 0.0)
            ConstraintType.PATH, ConstraintType.IS_ARTICULATION, ConstraintType.DIRECTED_PATH, ConstraintType.SAME_STRONG,
            ConstraintType.ACYCLIC, ConstraintType.IS_BIPARTITE, ConstraintType.HAS_CYCLE, ConstraintType.IS_TREE, ConstraintType.EULER_PATH,
            ConstraintType.EULER_CYCLE, ConstraintType.HAMILTON_PATH, ConstraintType.HAMILTON_CYCLE -> Reading.YesNo(value(g, c) == 1.0)
            ConstraintType.SAME_TYPE -> ratio(Metrics.sameTypeEdges(g).size, g.edgeCount)
            ConstraintType.HOMOPHILIC, ConstraintType.HETEROPHILIC ->
                Metrics.mixing(g).let { (p, q) -> if (q == 0) Reading.Undefined else Reading.Decimal(p.toDouble() / q) }
            ConstraintType.OVERLAP -> if (!g.has(c.a, c.b)) Reading.MissingEdge else Metrics.overlap(g, c.a, c.b).let { ratio(it.first, it.second) }
            ConstraintType.IS_LOCAL_BRIDGE -> if (!g.has(c.a, c.b)) Reading.MissingEdge else Reading.YesNo(value(g, c) == 1.0)
            ConstraintType.TRANSITIVITY -> ratio(3 * Metrics.triangles(g), Metrics.openAndClosedTriples(g))
            ConstraintType.ASSORTATIVE, ConstraintType.DISASSORTATIVE -> Metrics.assortativity(g)?.let { Reading.Decimal(it) } ?: Reading.Undefined
            ConstraintType.JACCARD -> ratio(Metrics.common(g, c.a, c.b).countOneBits(), (g.adj[c.a] or g.adj[c.b]).countOneBits())
            ConstraintType.COMMON_MAX, ConstraintType.JACCARD_MAX, ConstraintType.PREFERENTIAL_MAX, ConstraintType.ADAMIC_MAX ->
                if (g.has(c.a, c.b)) Reading.AlreadyLinked
                else Reading.Ranked(Metrics.score(g, c.type.score!!, c.a, c.b), Metrics.scores(g, c.type.score!!).values.max())
            ConstraintType.CLOSENESS_ONE, ConstraintType.BETWEENNESS_ZERO ->
                if (component(g, c).countOneBits() < MIN_COMPONENT) Reading.ComponentTooSmall else Reading.Decimal(value(g, c))
            else -> when {
                !c.type.isRanking -> count(value(g, c))
                c.type.metric == Metric.EDGE_BETWEENNESS && !g.has(c.a, c.b) -> Reading.MissingEdge
                else -> ranked(g, c) ?: Reading.ComponentTooSmall
            }
        }
    }

    internal fun ratio(p: Int, q: Int): Reading.Ratio {
        if (p == 0 || q == 0) return Reading.Ratio(0, 1)
        val d = gcd(p, q)
        return Reading.Ratio(p / d, q / d)
    }

    internal fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)

    // --- Evidenze ---------------------------------------------------------------------------

    private fun walk(shape: Shape, nodes: List<Int>, path: List<Int>?): Evidence {
        val edges = edgesOf(shape, path)
        return Evidence(nodes, edges, steps = edges.withIndex().associate { (i, e) -> e to i + 1 })
    }

    private fun edgesOf(shape: Shape, path: List<Int>?) = path.orEmpty().zipWithNext { x, y -> shape.edge(x, y) }

    fun evidence(g: Graph, c: Constraint): Evidence {
        val ab = c.nodes
        fun groups(masks: List<Int>) = Evidence(groups = masks.map { it.bits() })
        return when (c.type) {
            ConstraintType.EDGES, ConstraintType.DENSITY, ConstraintType.AVERAGE_DEGREE -> Evidence(edges = g.edges())
            ConstraintType.FROM_MATRIX -> Matrices.unpack(g.shape, c.v).let { goal -> Evidence(edges = g.edges().filter { !goal.has(it) }) }
            ConstraintType.EXPECTED_EDGES -> Evidence(edges = g.edges())
            ConstraintType.DEGREE_SHARE -> Evidence((1..g.n).filter { Metrics.degree(g, it) == c.v }, nodeValues = (1..g.n).associateWith { Metrics.degree(g, it).toDouble() })
            ConstraintType.AVERAGE_DISTANCE, ConstraintType.AVERAGE_DISTANCE_MAX -> farthest(g, (1..g.n).toList()) ?: groups(Metrics.components(g))
            ConstraintType.AVERAGE_CLUSTERING_MIN -> Evidence(nodeValues = (1..g.n).associateWith { Metrics.clustering(g, it) })
            ConstraintType.REWIRED_MAX -> Metrics.ring(g.n, c.b).toSet().let { ring -> Evidence(edges = g.edges().filter { it !in ring }) }
            ConstraintType.ATTACHMENT -> Evidence(ab, g.edges().filter { it.touches(c.a) }, nodeValues = (1..g.n).associateWith { Metrics.degree(g, it).toDouble() })
            // I gradi dei vicini sono gli addendi del conto.
            ConstraintType.KATZ -> Evidence(ab, g.edges().filter { it.touches(c.a) }, nodeValues = (g.adj[c.a].bits() + c.a).associateWith { Metrics.degree(g, it).toDouble() })
            ConstraintType.DEGREE -> Evidence(ab, g.edges().filter { it.touches(c.a) })
            ConstraintType.OUT_DEGREE -> Evidence(ab, g.edges().filter { it.u == c.a })
            ConstraintType.IN_DEGREE -> Evidence(ab, g.edges().filter { it.v == c.a })
            ConstraintType.COMPONENTS, ConstraintType.SEPARATED -> groups(Metrics.components(g)).copy(nodes = ab)
            ConstraintType.WEAK_COMPONENTS -> groups(Metrics.components(g.undirected()))
            ConstraintType.STRONG_COMPONENTS, ConstraintType.SAME_STRONG -> groups(Metrics.strongComponents(g)).copy(nodes = ab)
            ConstraintType.SHORTEST_PATH, ConstraintType.DIRECTED_SHORTEST_PATH, ConstraintType.UNREACHABLE ->
                walk(g.shape, ab, Metrics.shortestPath(g, c.a, c.b))
            ConstraintType.PATH, ConstraintType.DIRECTED_PATH ->
                walk(g.shape, ab, Metrics.simplePath(g, c.a, c.b, c.v))
            ConstraintType.SHORTEST_COUNT -> {
                // Più cammini insieme: il passo di un arco è la distanza da cui parte, più uno.
                val d = Metrics.distances(g, c.a)
                val edges = Metrics.shortestPathEdges(g, c.a, c.b)
                Evidence(ab, edges, steps = edges.associateWith { minOf(d[it.u], d[it.v]) + 1 })
            }
            ConstraintType.ECCENTRICITY -> farthest(g, listOf(c.a)) ?: Evidence(ab)
            ConstraintType.DIAMETER -> farthest(g, (1..g.n).toList()) ?: groups(Metrics.components(g))
            ConstraintType.TRIANGLES -> Evidence(edges = g.edges().filter { g.adj[it.u] and g.adj[it.v] != 0 })
            ConstraintType.CLUSTERING -> Evidence(ab, g.edges().filter { g.has(c.a, it.u) && g.has(c.a, it.v) })
            ConstraintType.IS_BRIDGE -> Evidence(ab, g.edges().filter { it.u == c.a && it.v == c.b })
            ConstraintType.BRIDGES -> Evidence(edges = Metrics.bridges(g))
            ConstraintType.IS_ARTICULATION -> Evidence(ab, groups = Metrics.components(g, c.a).map { it.bits() })
            ConstraintType.ARTICULATIONS -> Evidence(Metrics.articulationPoints(g))
            ConstraintType.EDGE_BETWEENNESS_MAX, ConstraintType.EDGE_BETWEENNESS_MIN -> {
                val comp = Metrics.reach(g, c.a)
                Evidence(
                    ab, g.edges().filter { it.u == c.a && it.v == c.b },
                    edgeValues = Metrics.edgeBetweenness(g).filterKeys { comp hasBit it.u },
                )
            }
            ConstraintType.RECIPROCITY -> Evidence(edges = Metrics.reciprocated(g))
            ConstraintType.ACYCLIC -> Metrics.strongComponents(g).let { s ->
                Evidence(edges = g.edges().filter { e -> s.any { (it hasBit e.u) && (it hasBit e.v) } })
            }
            ConstraintType.IS_BIPARTITE -> Metrics.twoColouring(g)?.let { col ->
                Evidence(groups = listOf(0, 1).map { k -> (1..g.n).filter { col[it] == k } }.filter { it.isNotEmpty() })
            } ?: Evidence(edges = oddCycle(g))
            ConstraintType.FOUR_CYCLES -> Evidence(edges = g.edges().filter { Metrics.inFourCycle(g, it) })
            ConstraintType.PROJECTED_EDGES -> Evidence(projected = Metrics.projectedEdges(g))
            ConstraintType.PROJECTED_DEGREE -> Evidence(ab, projected = Metrics.projectedNeighbours(g, c.a).bits().map { Edge(c.a, it) })
            ConstraintType.HAS_CYCLE -> walk(g.shape, emptyList(), Metrics.cycleOf(g, c.v))
            ConstraintType.IS_TREE -> Metrics.anyCycle(g)?.let { walk(g.shape, emptyList(), it).copy(steps = emptyMap()) } ?: groups(Metrics.components(g))
            ConstraintType.LEAVES -> Evidence(Metrics.leaves(g))
            // Senza percorso si mostrano i nodi di grado dispari, che sono il motivo.
            ConstraintType.EULER_PATH, ConstraintType.EULER_CYCLE ->
                if (isSatisfied(g, c)) walk(g.shape, Metrics.oddNodes(g), Metrics.eulerPath(g)) else Evidence(Metrics.oddNodes(g))
            ConstraintType.HAMILTON_PATH -> walk(g.shape, emptyList(), Metrics.hamiltonPath(g))
            ConstraintType.HAMILTON_CYCLE -> walk(g.shape, emptyList(), Metrics.hamiltonCycle(g))
            ConstraintType.SAME_TYPE, ConstraintType.HOMOPHILIC, ConstraintType.HETEROPHILIC -> Evidence(edges = Metrics.sameTypeEdges(g))
            ConstraintType.OVERLAP, ConstraintType.COMMON_NEIGHBOURS, ConstraintType.JACCARD -> {
                val shared = Metrics.common(g, c.a, c.b)
                Evidence(ab, g.edges().filter { e -> (e.touches(c.a) || e.touches(c.b)) && ((shared hasBit e.u) || (shared hasBit e.v)) })
            }
            ConstraintType.PREFERENTIAL -> Evidence(ab, g.edges().filter { it.touches(c.a) || it.touches(c.b) })
            ConstraintType.IS_LOCAL_BRIDGE -> Evidence(ab, g.edges().filter { it.u == c.a && it.v == c.b })
            ConstraintType.LOCAL_BRIDGES -> Evidence(edges = Metrics.localBridges(g))
            ConstraintType.TRANSITIVITY -> Evidence(edges = g.edges().filter { Metrics.common(g, it.u, it.v) != 0 })
            ConstraintType.ASSORTATIVE, ConstraintType.DISASSORTATIVE ->
                Evidence(nodeValues = (1..g.n).filter { g.adj[it] != 0 }.associateWith { Metrics.degree(g, it).toDouble() })
            ConstraintType.EDGE_CONNECTIVITY -> if (Metrics.components(g).size > 1) groups(Metrics.components(g)) else Evidence(edges = Metrics.edgeCut(g))
            ConstraintType.NODE_CONNECTIVITY -> if (Metrics.components(g).size > 1) groups(Metrics.components(g)) else Evidence(Metrics.nodeCut(g).orEmpty())
            ConstraintType.GIANT_WITHOUT -> Evidence(ab, groups = Metrics.components(g, c.a).map { it.bits() })
            ConstraintType.ROBUST -> (1..g.n).minBy { Metrics.giantWithout(g, it) }.let { w -> Evidence(listOf(w), groups = Metrics.components(g, w).map { it.bits() }) }
            ConstraintType.COMMON_MAX, ConstraintType.JACCARD_MAX, ConstraintType.PREFERENTIAL_MAX, ConstraintType.ADAMIC_MAX ->
                Evidence(ab, pairValues = topPairs(g, c.type.score!!, Edge(minOf(c.a, c.b), maxOf(c.a, c.b))))
            ConstraintType.SPAN -> if (!g.has(c.a, c.b)) Evidence(ab) else walk(g.shape, ab, Metrics.shortestPath(Graph(g.shape, g.edges() - g.shape.edge(c.a, c.b)), c.a, c.b))
            ConstraintType.CORE_SIZE -> Evidence(Cores.core(g, c.p), nodeValues = Cores.numbers(g).let { x -> (1..g.n).associateWith { x[it].toDouble() } })
            ConstraintType.CORENESS, ConstraintType.DEGENERACY -> Cores.numbers(g).let { x -> Evidence(if (c.a > 0) ab else (1..g.n).filter { x[it] == x.max() }, nodeValues = (1..g.n).associateWith { x[it].toDouble() }) }
            ConstraintType.MOTIF_CHAIN, ConstraintType.MOTIF_OUT, ConstraintType.MOTIF_IN, ConstraintType.FEED_FORWARD, ConstraintType.FEEDBACK ->
                Motifs.all(g, c.type).flatten().toSet().let { t -> Evidence(t.sorted(), Motifs.all(g, c.type).flatMap { m -> g.edges().filter { it.u in m && it.v in m } }.distinct()) }
            ConstraintType.CHROMATIC -> Matchings.colouring(g, Matchings.chromatic(g))!!.let { k -> Evidence(groups = k.distinct().map { x -> (1..g.n).filter { k[it - 1] == x } }) }
            ConstraintType.PAIRING_SIZE -> Evidence(edges = Matchings.pairing(g))
            ConstraintType.DEGREE_SEQUENCE -> Evidence((1..g.n).filter { Metrics.degree(g, it) != digit(c.v, it) })
            ConstraintType.GREEDY_STEPS -> walk(g.shape, ab, Local.greedy(g, c.a, c.b))
            ConstraintType.EGO_EDGES -> Evidence(ab, Local.egoEdges(g, c.a))
            ConstraintType.EGO_CIRCLES -> Evidence(ab, groups = Local.circles(g, c.a))
            else -> {
                val x = nodeCentrality(g, c.type) ?: return Evidence(ab)
                Evidence(ab, nodeValues = component(g, c).bits().associateWith { x[it] })
            }
        }
    }

    /** Le coppie con il punteggio migliore, più quella richiesta: poche, per non coprire la tavola. */
    internal fun topPairs(g: Graph, s: Metrics.Score, asked: Edge?): Map<Edge, Double> {
        val all = Metrics.scores(g, s)
        val best = all.values.maxOrNull() ?: return emptyMap()
        return all.filterValues { best - it < EPS && best > 0 }.entries.take(4).associate { it.toPair() } + all.filterKeys { it == asked }
    }

    private fun farthest(g: Graph, from: List<Int>): Evidence? {
        val a = from.maxBy { Metrics.eccentricity(g, it) }
        val d = Metrics.distances(g, a)
        val b = (1..g.n).maxBy { d[it] }
        if (d[b] == INFINITE) return null
        return walk(g.shape, listOf(a, b).distinct(), Metrics.shortestPath(g, a, b))
    }

    /** Il ciclo dispari più corto: dal livello BFS di un arco che unisce nodi alla stessa distanza. */
    private fun oddCycle(g: Graph): List<Edge> {
        var best: List<Edge>? = null
        for (s in 1..g.n) {
            val d = Metrics.distances(g, s)
            for (e in g.edges()) if (d[e.u] != INFINITE && d[e.u] == d[e.v]) {
                val c = edgesOf(g.shape, Metrics.shortestPath(g, s, e.u)) + e + edgesOf(g.shape, Metrics.shortestPath(g, s, e.v))
                if (c.distinct().size == c.size && (best == null || c.size < best.size)) best = c
            }
        }
        return best.orEmpty()
    }
}
