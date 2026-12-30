package com.dontpanicapps.mostlyconnected.engine

/**
 * Livelli con il grafo dato per gruppi, contagi, opinioni, reti nel tempo e ipergrafi. Ogni ricetta
 * cerca un grafo la cui soluzione non sia ovvia: le soglie vengono sempre dal risultato migliore possibile.
 */
object Scenarios {
    /** Le misure che hanno una ricetta. */
    val METRICS = listOf(
        Metric.STRONG_TIES, Metric.PARTITION, Metric.CONDUCTANCE, Metric.MODULARITY, Metric.GIRVAN_NEWMAN,
        Metric.SPREADING, Metric.IMMUNITY, Metric.THRESHOLD, Metric.BLOCKING, Metric.VOTER, Metric.MAJORITY, Metric.BOUNDED_CONFIDENCE,
        Metric.TIMED_PATH, Metric.BEST_TIMED, Metric.INFLUENCE, Metric.MATCHING, Metric.EVENTS, Metric.SMOOTHNESS,
        Metric.ADJACENCY, Metric.MATRIX_READING, Metric.BLOCK_FORM, Metric.WALKS, Metric.LAPLACIAN, Metric.SPECTRAL,
        Metric.K_CLIQUE, Metric.LABEL_PROPAGATION, Metric.PING_PONG, Metric.LOUVAIN, Metric.MUTUAL_INFORMATION, Metric.RECOVERY, Metric.REINFECTION,
        Metric.THRESHOLD_NODE, Metric.THRESHOLD_PARITY, Metric.THRESHOLD_TIME, Metric.BLOCKED, Metric.COORDINATION, Metric.SZNAJD, Metric.TEMPORAL_DEGREE,
        Metric.INCIDENCE, Metric.LINE_GRAPH,
        Metric.HYPEREDGE, Metric.HYPER_OVERLAP, Metric.CLIQUE_PROJECTION, Metric.HYPER_DISTANCE, Metric.SIMPLICIAL,
        Metric.BALANCE, Metric.FACTIONS, Metric.FRUSTRATION, Metric.K_CORE, Metric.OVERLOAD, Metric.FEED_FORWARD, Metric.FEEDBACK, Metric.COLOURING, Metric.PAIRING, Metric.FLOW, Metric.MIN_CUT,
        Metric.GREEDY, Metric.EGO, Metric.Q_VOTER, Metric.HERDING, Metric.FEED, Metric.COEVOLVING, Metric.MULTIPLEX, Metric.LAYER_PATH, Metric.MUTUAL, Metric.COMPLEX, Metric.FACES, Metric.HOLES,
    )

    private const val ATTEMPTS = 3000

    /** @param variant sceglie tra le forme di una ricetta; null per una a caso. */
    fun make(metric: Metric, seed: Int, tier: Int, metrics: Set<Metric> = Metric.entries.toSet(), variant: Int? = null): Level {
        val rng = Prng(seed)
        repeat(ATTEMPTS) { attempt ->
            // Dopo molti tentativi ci si accontenta di un livello più facile. Se con questa grandezza non si trova nulla, se ne prova una più piccola.
            val n = minOf(9, 6 + tier / 2) - attempt / 1000
            build(metric, "${metric.key}-$seed", maxOf(5, n), rng, if (attempt < ATTEMPTS / 2) tier else 0, metrics, variant)?.let { return it }
        }
        error("Nessun livello di $metric per il seme $seed")
    }

    private fun build(metric: Metric, id: String, n: Int, rng: Prng, tier: Int, known: Set<Metric>, variant: Int?): Level? = when (metric) {
        Metric.STRONG_TIES -> strongTies(id, minOf(n, 7), rng)
        Metric.PARTITION, Metric.CONDUCTANCE, Metric.MODULARITY -> division(metric, id, n, rng, if (tier < 2) 2 else 2 + rng.int(2))
        Metric.GIRVAN_NEWMAN -> cuts(id, n, rng, if (tier < 2) 2 else 2 + rng.int(2))
        Metric.SPREADING -> if (tier < 2) spreading(id, n + 1, rng, 1) else spreading(id, 10, rng, 2)
        Metric.IMMUNITY -> immunity(id, n + 1, rng, if (tier < 2) 1 else 2)
        Metric.THRESHOLD -> cascade(id, maxOf(8, n), rng, if (tier < 2) 2 else 2 + rng.int(2))
        Metric.BLOCKING -> resist(id, n, rng)
        Metric.VOTER -> voter(id, n, rng)
        Metric.MAJORITY -> majority(id, n, rng)
        Metric.BOUNDED_CONFIDENCE -> meeting(id, minOf(n, 6), rng, if (tier < 3) 3 else 4, variant ?: rng.int(2))
        Metric.TIMED_PATH -> timed(id, n, rng, null)
        Metric.BEST_TIMED -> timed(id, n, rng, listOf(ConstraintType.FOREMOST, ConstraintType.FASTEST, ConstraintType.FEWEST_STEPS)[variant ?: rng.int(3)])
        Metric.INFLUENCE -> if ((variant ?: rng.int(2)) == 0) influence(id, n, rng) else contacts(id, minOf(n, 6), rng, if (tier < 3) 2 else 3)
        Metric.MATCHING -> matching(id, n, rng, if (tier < 3) 2 else 3)
        Metric.EVENTS -> events(id, maxOf(8, n), rng, variant)
        Metric.SMOOTHNESS -> smoothness(id, n, rng)
        Metric.ADJACENCY -> adjacency(id, rng, tier, variant ?: rng.int(3))
        Metric.MATRIX_READING -> reading(id, rng, tier, variant ?: rng.int(2))
        Metric.BLOCK_FORM -> blocks(id, if (tier < 3) 6 else 7, rng)
        Metric.WALKS -> square(id, if (tier < 3) 4 else 5, rng)
        Metric.LAPLACIAN -> if ((variant ?: rng.int(2)) == 0) laplacian(id, if (tier < 3) 4 else 5, rng) else askLaplacian(id, minOf(n, 6), rng, zeros = false)
        Metric.SPECTRAL -> if ((variant ?: rng.int(2)) == 0) askLaplacian(id, minOf(n, 7), rng, zeros = true) else spectralCut(id, n, rng)
        Metric.K_CLIQUE -> kClique(id, maxOf(7, n), rng, if (tier < 4) 3 else 3 + rng.int(2))
        Metric.LABEL_PROPAGATION -> if ((variant ?: rng.int(2)) == 0) labels(id, n, rng, together = false) else labelOrder(id, n, rng)
        Metric.PING_PONG -> labels(id, minOf(n, 7), rng, together = true)
        Metric.LOUVAIN -> louvain(id, minOf(n, 7), rng)
        Metric.MUTUAL_INFORMATION -> mutual(id, rng)
        Metric.RECOVERY, Metric.REINFECTION -> infected(metric, id, n, rng, tier)
        Metric.THRESHOLD_NODE, Metric.THRESHOLD_PARITY, Metric.THRESHOLD_TIME, Metric.BLOCKED, Metric.COORDINATION ->
            varying(metric, id, maxOf(7, n), rng, if (tier < 2) 1 else 2, seeds = (variant ?: rng.int(2)) == 1)
        Metric.SZNAJD -> sznajd(id, maxOf(7, n), rng)
        Metric.TEMPORAL_DEGREE -> window(id, n, rng)
        Metric.INCIDENCE, Metric.LINE_GRAPH -> hyperMatrix(metric, id, rng, tier)
        Metric.BALANCE -> Recipes.balance(id, n, rng, variant ?: rng.int(2))
        Metric.FACTIONS -> Recipes.factions(id, n, rng, if (variant != null) variant == 1 else tier > 2 && rng.chance(0.5))
        Metric.FRUSTRATION -> Recipes.flips(id, n, rng, if (tier < 3) 1 else 2)
        Metric.K_CORE -> Recipes.core(id, maxOf(8, n), rng, if (tier < 3) 2 else 3)
        Metric.OVERLOAD -> Recipes.overload(id, maxOf(7, n), rng, variant ?: rng.int(3))
        Metric.FEED_FORWARD -> Recipes.find(id, n, rng, ConstraintType.FIND_FORWARD)
        Metric.FEEDBACK -> Recipes.find(id, n, rng, ConstraintType.FIND_BACK)
        Metric.COLOURING -> Recipes.colouring(id, n, rng, if (variant != null) variant + 2 else if (tier < 2) 2 + rng.int(2) else 3)
        Metric.PAIRING -> Recipes.pairing(id, maxOf(7, n), rng)
        Metric.FLOW -> Recipes.pipes(id, if (tier < 3) 6 else 7, rng, cut = false)
        Metric.MIN_CUT -> Recipes.pipes(id, if (tier < 3) 6 else 7, rng, cut = true)
        Metric.GREEDY -> Recipes.navigate(id, if (tier < 3) 10 else 12, rng, build = (variant ?: if (Metric.SMALL_WORLD in known) rng.int(2) else 0) == 1)
        Metric.EGO -> Recipes.ego(id, maxOf(7, n), rng)
        Metric.Q_VOTER -> Recipes.quorum(id, maxOf(7, n), rng, 2)
        Metric.HERDING -> Recipes.herd(id, if (tier < 3) 7 else 8, rng, seeds = (variant ?: rng.int(2)) == 1)
        Metric.FEED -> Recipes.feed(id, minOf(n, 6), rng)
        Metric.COEVOLVING -> Recipes.coevolve(id, minOf(n, 7), rng, if (variant != null) variant + 1 else 1 + rng.int(2))
        Metric.MULTIPLEX -> Recipes.multiplex(id, if (tier < 3) 5 else 6, rng)
        Metric.LAYER_PATH -> Recipes.layered(id, maxOf(7, n), rng, few = (variant ?: rng.int(2)) == 1)
        Metric.MUTUAL -> Recipes.mutual(id, maxOf(7, n), rng)
        Metric.COMPLEX, Metric.FACES, Metric.HOLES -> Recipes.complex(metric, id, minOf(n, 7), rng, tier, variant ?: if (tier < 2) 0 else rng.int(if (Metric.HOLES in known) 3 else 2))
        else -> hyper(metric, id, rng, tier, known)
    }

    // --- Grafi di partenza ------------------------------------------------------------------

    internal fun <T> shuffled(l: List<T>, rng: Prng): List<T> {
        val x = l.toMutableList()
        for (i in x.indices.reversed()) { val j = rng.int(i + 1); val t = x[i]; x[i] = x[j]; x[j] = t }
        return x
    }

    /** Un albero casuale con qualche arco in più. */
    internal fun sparse(n: Int, rng: Prng, extra: Int, reach: Int = 3): Graph {
        val order = shuffled((1..n).toList(), rng)
        val g = Graph(Shape(n))
        // Ogni nodo si lega a uno degli ultimi entrati: la rete si allunga invece di diventare una stella.
        for (i in 1 until n) g.flip(g.shape.edge(order[i], order[maxOf(0, i - 1 - rng.int(reach))]))
        repeat(extra) { rng.pick(g.shape.allowedEdges).let { if (!g.has(it)) g.flip(it) } }
        return g
    }

    /** Gruppi fitti uniti da pochi archi, con la divisione di partenza. */
    internal fun planted(n: Int, k: Int, rng: Prng): Pair<Graph, List<Int>> {
        val order = shuffled((1..n).toList(), rng)
        val group = IntArray(n) { 0 }
        order.forEachIndexed { i, v -> group[v - 1] = if (i < 2 * k) i % k + 1 else 1 + rng.int(k) }
        val g = Graph(Shape(n))
        for (e in g.shape.allowedEdges) if (group[e.u - 1] == group[e.v - 1] && rng.chance(0.8)) g.flip(e)
        val across = g.shape.allowedEdges.filter { group[it.u - 1] != group[it.v - 1] }
        repeat(k + rng.int(2)) { rng.pick(across).let { if (!g.has(it)) g.flip(it) } }
        return g to group.toList()
    }

    internal fun connected(g: Graph) = Metrics.components(g).size == 1

    // --- Ricette ----------------------------------------------------------------------------

    private fun strongTies(id: String, n: Int, rng: Prng): Level? {
        val g = sparse(n, rng, 2 + rng.int(3))
        val edges = g.edges()
        if (edges.size !in 6..10 || !connected(g) || Metrics.triangles(g) == 0) return null
        var best = 0
        var found = emptyList<List<Edge>>()
        for (s in 0 until (1 shl edges.size)) {
            val k = s.countOneBits()
            if (k < best || k < 3) continue
            val strong = edges.filterIndexed { i, _ -> s hasBit i }
            if (Contagion.strongViolations(g, strong).isNotEmpty()) continue
            if (k > best) { best = k; found = emptyList() }
            found = found + listOf(strong)
        }
        if (best < 3 || found.size > 2) return null
        return Level(id, g.shape, edges.size, listOf(Constraint(ConstraintType.STRONG_CLOSURE, v = best)), emptyList(), Play.SELECT, edges, Marks(edges = found.first()), cutsEdges = true)
    }

    private fun division(metric: Metric, id: String, n: Int, rng: Prng, k: Int): Level? {
        val (g, _) = planted(n, k, rng)
        if (!connected(g)) return null
        val room = if (metric == Metric.MODULARITY) 3 else k
        fun score(c: List<Int>): Double {
            if (metric == Metric.MODULARITY) return Communities.modularity(g, c)
            val groups = Communities.groups(g, c)
            if (groups.size != k) return -9.0
            return if (metric == Metric.PARTITION) groups.minOf { Communities.density(it).let { r -> r.p.toDouble() / r.q } } else -groups.maxOf { Communities.conductance(it).let { r -> r.p.toDouble() / r.q } }
        }
        var best = -8.0
        var at = emptyList<List<Int>>()
        Communities.forEachDivision(n, room) { c ->
            val s = score(c)
            if (s > best + Checker.EPS) { best = s; at = listOf(c) } else if (s > best - Checker.EPS) at = at + listOf(c)
        }
        if (at.size > 2 || at.isEmpty()) return null
        val answer = at.first()
        val goal = when (metric) {
            Metric.MODULARITY -> (best * 100 + 1e-6).toInt().let { if (it < 15) return null else Constraint(ConstraintType.MODULARITY, p = it, q = 100) }
            Metric.PARTITION -> Communities.groups(g, answer).map(Communities::density).minBy { it.p.toDouble() / it.q }.let { if (it.p == 0) return null else Constraint(ConstraintType.GROUP_DENSITY, p = it.p, q = it.q) }
            else -> Communities.groups(g, answer).map(Communities::conductance).maxBy { it.p.toDouble() / it.q }.let { Constraint(ConstraintType.GROUP_CONDUCTANCE, p = it.p, q = it.q) }
        }
        val rules = if (metric == Metric.MODULARITY) listOf(goal) else listOf(Constraint(ConstraintType.GROUPS, v = k), goal)
        return Level(id, g.shape, room, rules, emptyList(), Play.COLOUR, g.edges(), Marks(colours = answer), setting = Setting(groups = room))
    }

    private fun cuts(id: String, n: Int, rng: Prng, parts: Int): Level? {
        val (g, _) = planted(n, parts, rng)
        if (!connected(g)) return null
        val now = Graph(g.shape, g.edges())
        val cuts = ArrayList<Edge>()
        while (Metrics.components(now).size < parts) {
            // Senza pari merito la sequenza è una sola.
            val e = Communities.busiest(now).singleOrNull() ?: return null
            cuts += e
            now.flip(e)
        }
        if (cuts.size !in 2..4) return null
        return Level(id, g.shape, cuts.size, listOf(Constraint(ConstraintType.GN_SPLIT, v = parts)), emptyList(), Play.ORDER, g.edges(), Marks(moves = cuts), cutsEdges = true)
    }

    /** Le scelte di [k] nodi che danno il risultato migliore, secondo [score]. */
    internal fun bestPicks(n: Int, k: Int, banned: List<Int>, score: (List<Int>) -> Int): Pair<Int, List<List<Int>>> {
        var best = Int.MAX_VALUE
        var at = emptyList<List<Int>>()
        Metrics.subsets(n, k) { s ->
            val picks = s.bits()
            if (picks.none { it in banned }) score(picks).let { if (it < best) { best = it; at = listOf(picks) } else if (it == best) at = at + listOf(picks) }
        }
        return best to at
    }

    private fun hubs(g: Graph, k: Int, banned: List<Int> = emptyList()) = (1..g.n).filter { it !in banned }.sortedByDescending { Metrics.degree(g, it) }.take(k)

    private fun spreading(id: String, n: Int, rng: Prng, k: Int): Level? {
        val g = sparse(n, rng, 1 + rng.int(2), reach = 2)
        fun time(from: List<Int>) = Contagion.simple(g, from).drop(1).max()
        val (best, at) = bestPicks(n, k, emptyList(), ::time)
        if (best !in 2..4 || at.size > 2 || time(hubs(g, k)) == best) return null
        return Level(id, g.shape, k, listOf(Constraint(ConstraintType.SPREAD_TIME, v = best)), emptyList(), Play.SELECT, g.edges(), Marks(nodes = at.first()))
    }

    private fun immunity(id: String, n: Int, rng: Prng, k: Int): Level? {
        val g = sparse(n, rng, 2 + rng.int(3))
        val from = listOf(1 + rng.int(n))
        fun hit(immune: List<Int>) = Contagion.simple(g, from, immune).drop(1).count { it != INFINITE }
        val (best, at) = bestPicks(n, k, from, ::hit)
        if (best < 2 || best > n / 2 + 1 || at.size > 2 || hit(hubs(g, k, from)) == best) return null
        return Level(id, g.shape, k, listOf(Constraint(ConstraintType.CONTAIN, v = best)), emptyList(), Play.SELECT, g.edges(), Marks(nodes = at.first()), setting = Setting(sources = from))
    }

    private val QUOTAS = listOf(1 to 3, 2 to 5, 1 to 2)

    private fun cascade(id: String, n: Int, rng: Prng, k: Int): Level? {
        val g = if (rng.chance(0.5)) planted(n, 2, rng).first else sparse(n, rng, n / 2 + 1)
        if (!connected(g)) return null
        val (p, q) = rng.pick(QUOTAS)
        fun left(from: List<Int>) = Contagion.threshold(g, from, p, q).drop(1).count { it == INFINITE }
        val (best, at) = bestPicks(n, k, emptyList(), ::left)
        if (best > 0 || at.size > n / 2 || left(hubs(g, k)) == 0 || bestPicks(n, k - 1, emptyList(), ::left).first == 0) return null
        return Level(id, g.shape, k, listOf(Constraint(ConstraintType.CASCADE, v = n, p = p, q = q)), emptyList(), Play.SELECT, g.edges(), Marks(nodes = at.first()))
    }

    private fun resist(id: String, n: Int, rng: Prng): Level? {
        val (g, _) = planted(n, 2, rng)
        if (!connected(g)) return null
        val (p, q) = rng.pick(QUOTAS)
        val from = shuffled((1..n).toList(), rng).take(2).sorted()
        val t = Contagion.threshold(g, from, p, q)
        // Chi non adotta mai forma proprio il gruppo più grande che resiste.
        val safe = (1..n).filter { t[it] == INFINITE }
        if (safe.size !in 3..n - 3) return null
        return Level(
            id, g.shape, safe.size, listOf(Constraint(ConstraintType.RESIST, v = safe.size, p = p, q = q)), emptyList(), Play.SELECT, g.edges(), Marks(nodes = safe), setting = Setting(sources = from),
        )
    }

    // --- Matrici ----------------------------------------------------------------------------

    internal fun randomArcs(n: Int, rng: Prng, arcs: Int): Graph = Graph(Shape(n, directed = true)).also { g -> while (g.edgeCount < arcs) rng.pick(g.shape.allowedEdges).let { if (!g.has(it)) g.flip(it) } }

    private fun adjacency(id: String, rng: Prng, tier: Int, form: Int): Level? {
        val n = if (tier < 2) 4 else 5
        val g = if (form == 0 || (form == 1 && tier < 3)) sparse(n, rng, 1 + rng.int(2)) else randomArcs(n, rng, n + rng.int(3))
        if ((1..n).map { Metrics.degree(g, it) }.distinct().size < 2) return null
        if (form == 1) return Level(id, g.shape, g.shape.allowedEdges.size, listOf(Constraint(ConstraintType.FROM_MATRIX, v = Matrices.pack(g))), g.edges())
        val cells = Matrices.adjacency(g).flatten()
        return Level(id, g.shape, cells.sum(), listOf(Constraint(ConstraintType.WRITE_ADJACENCY)), emptyList(), Play.MATRIX, g.edges(), Marks(cells = cells))
    }

    private fun quiz(id: String, m: List<List<Int>>, asks: List<Constraint>): Level =
        Level(id, Shape(m.size), asks.size, asks, emptyList(), Play.READ, answer = Marks(answers = asks.indices.associateWith { Matrices.answers(m, asks[it]).min() }), setting = Setting(matrix = m))

    private fun reading(id: String, rng: Prng, tier: Int, form: Int): Level? {
        val n = if (tier < 2) 5 else 6
        val directed = form == 1 || rng.chance(0.5)
        val g = if (directed) randomArcs(n, rng, n + 1 + rng.int(4)) else sparse(n, rng, 2 + rng.int(2))
        // A volte un nodo resta solo.
        val alone = if (form == 0 && rng.chance(0.5)) 1 + rng.int(n) else 0
        val loops = if (form == 0 && rng.chance(0.5)) listOf(1 + rng.int(n)).filter { it != alone } else emptyList()
        val m = Matrices.adjacency(g).mapIndexed { i, r -> r.mapIndexed { j, x -> if (i + 1 == alone || j + 1 == alone) 0 else if (i == j && i + 1 in loops) 1 else x } }
        if (m.sumOf { it.sum() } < 5) return null
        fun ask(t: ConstraintType) = Constraint(t)
        val asks = if (form == 0) listOfNotNull(ask(ConstraintType.ASK_DIRECTED), ask(ConstraintType.ASK_LOOPS), ask(ConstraintType.ASK_ISOLATED), if (loops.isEmpty()) ask(ConstraintType.ASK_EDGES) else null)
        else shuffled(
            listOf(ConstraintType.ASK_OUT_MAX, ConstraintType.ASK_OUT_MIN, ConstraintType.ASK_IN_MAX, ConstraintType.ASK_IN_MIN, ConstraintType.ASK_TOTAL_MAX, ConstraintType.ASK_TOTAL_MIN), rng,
        ).map(::ask).filter { Matrices.answers(m, it).size <= 2 }.take(4).sortedBy { it.type.ordinal }
        if (asks.size < 3 || asks.map { Matrices.answers(m, it) }.distinct().size < 2) return null
        return quiz(id, m, asks)
    }

    private fun blocks(id: String, n: Int, rng: Prng): Level? {
        val k = 2 + rng.int(2)
        val group = shuffled(List(n) { it % k }, rng)
        val g = Graph(Shape(n))
        for (e in g.shape.allowedEdges) if (group[e.u - 1] == group[e.v - 1] && rng.chance(0.85)) g.flip(e)
        val parts = Metrics.components(g)
        if (parts.size != k || Matrices.broken(g, (1..n).toList()) < 2) return null
        return Level(id, g.shape, n, listOf(Constraint(ConstraintType.WRITE_BLOCKS)), emptyList(), Play.MATRIX, g.edges(), Marks(order = parts.flatMap { it.bits() }))
    }

    private fun square(id: String, n: Int, rng: Prng): Level? {
        val g = sparse(n, rng, 1 + rng.int(2))
        val cells = Matrices.square(Matrices.adjacency(g)).flatten()
        if (cells.max() > 3 || (1..n).map { Metrics.degree(g, it) }.distinct().size < 2) return null
        return Level(id, g.shape, cells.count { it != 0 }, listOf(Constraint(ConstraintType.WRITE_SQUARE)), emptyList(), Play.MATRIX, g.edges(), Marks(cells = cells))
    }

    private fun laplacian(id: String, n: Int, rng: Prng): Level? {
        val g = sparse(n, rng, 1 + rng.int(2))
        val cells = Matrices.laplacian(g).flatten()
        if ((1..n).map { Metrics.degree(g, it) }.distinct().size < 2) return null
        return Level(id, g.shape, cells.count { it != 0 }, listOf(Constraint(ConstraintType.WRITE_LAPLACIAN)), emptyList(), Play.MATRIX, g.edges(), Marks(cells = cells))
    }

    private fun askLaplacian(id: String, n: Int, rng: Prng, zeros: Boolean): Level? {
        val g = Graph(Shape(n))
        repeat(n - 1 + rng.int(2)) { rng.pick(g.shape.allowedEdges).let { if (!g.has(it)) g.flip(it) } }
        val parts = Metrics.components(g).size
        if (zeros && parts !in 2..3 || !zeros && parts > 1 || g.edgeCount < 4) return null
        val a = 1 + rng.int(n)
        val asks = listOfNotNull(Constraint(ConstraintType.ASK_LAPLACIAN_DEGREE, a), Constraint(ConstraintType.ASK_LAPLACIAN_EDGES), if (zeros) Constraint(ConstraintType.ASK_ZERO_EIGENVALUES) else null)
        return quiz(id, Matrices.laplacian(g), asks)
    }

    private fun spectralCut(id: String, n: Int, rng: Prng): Level? {
        val (g, _) = planted(n, 2, rng)
        if (!connected(g)) return null
        val s = Matrices.spectrum(g)
        // Il taglio deve essere unico: secondo autovalore semplice e nessun nodo in bilico.
        if (s[2].first - s[1].first < 0.05 || s[1].second.any { kotlin.math.abs(it) < 0.06 }) return null
        return Level(
            id, g.shape, 2, listOf(Constraint(ConstraintType.SPECTRAL_CUT)), emptyList(), Play.COLOUR, g.edges(), Marks(colours = Matrices.fiedler(g).map { if (it > 0) 1 else 2 }), setting = Setting(groups = 2),
        )
    }

    // --- Algoritmi di comunità ----------------------------------------------------------------

    private fun kClique(id: String, n: Int, rng: Prng, k: Int): Level? {
        val (g, _) = planted(n, 2 + rng.int(2), rng)
        val found = Communities.kCliques(g, k)
        val covered = found.flatten()
        // Almeno una particolarità: un nodo in due comunità, o uno in nessuna.
        if (found.size !in 2..3 || (covered.size == covered.distinct().size && covered.distinct().size == n) || found.all { it.size == k } && k == 3 && n > 8) return null
        return Level(
            id, g.shape, found.sumOf { it.size } + 2, listOf(Constraint(ConstraintType.CLIQUE_COMMUNITIES, v = k)), emptyList(), Play.HYPER, g.edges(), Marks(sets = found), setting = Setting(groups = found.size),
        )
    }

    private fun labels(id: String, n: Int, rng: Prng, together: Boolean): Level? {
        val g = if (together) sparse(n, rng, 1 + rng.int(2)) else planted(n, 2, rng).first
        if (!connected(g)) return null
        val k = 3
        val start = List(n) { 1 + rng.int(k) }
        if (start.distinct().size < k) return null
        if (!together) {
            val end = Communities.propagate(g, start)
            if (end.distinct().size < 2 || start.indices.count { start[it] != end[it] } < 3) return null
            return Level(id, g.shape, k, listOf(Constraint(ConstraintType.LABELS_FINAL)), emptyList(), Play.COLOUR, g.edges(), Marks(colours = end), setting = Setting(before = start, groups = k))
        }
        val all = (0..12).map { Communities.together(g, start, it) }
        // Deve rimbalzare davvero: da un certo passo si alternano due stati diversi.
        if (all[12] != all[10] || all[12] == all[11]) return null
        val steps = 2 + rng.int(2)
        if (all[steps] == start || all[steps] == all[steps - 1]) return null
        return Level(id, g.shape, k, listOf(Constraint(ConstraintType.LABELS_TOGETHER, v = steps)), emptyList(), Play.COLOUR, g.edges(), Marks(colours = all[steps]), setting = Setting(before = start, groups = k))
    }

    private fun labelOrder(id: String, n: Int, rng: Prng): Level? {
        val g = sparse(n, rng, 2 + rng.int(3))
        val start = List(n) { 1 + rng.int(3) }
        if (start.distinct().size < 3) return null
        val base = Level(id, g.shape, 7, listOf(Constraint(ConstraintType.LABELS_LEFT, v = 1)), emptyList(), Play.ORDER, g.edges(), setting = Setting(opinions = start))
        val moves = (3..7).firstNotNullOfOrNull { k -> Arena.finish(base.copy(maxEdges = k), emptyList(), 3000) } ?: return null
        return base.copy(maxEdges = moves.size, answer = Marks(moves = moves)).takeIf { luck(it, rng) in 0..30 }
    }

    private fun louvain(id: String, n: Int, rng: Prng): Level? {
        val (g, _) = planted(n, 2, rng)
        if (!connected(g)) return null
        val (best, at) = Communities.best(g, 3)
        val moves = n - at.distinct().size
        val base = Level(
            id, g.shape, moves, listOf(Constraint(ConstraintType.LOUVAIN, p = (best * 100 + 1e-6).toInt(), q = 100)), emptyList(), Play.ORDER, g.edges(), setting = Setting(opinions = (1..n).toList()),
        )
        if (base.constraints[0].p < 12) return null
        val answer = Arena.finish(base, emptyList(), 6000) ?: return null
        return base.copy(answer = Marks(moves = answer)).takeIf { luck(it, rng) <= 30 }
    }

    private fun mutual(id: String, rng: Prng): Level? {
        val n = 8
        val (g, now) = planted(n, 2, rng)
        if (!connected(g) || now.count { it == 1 } != 4) return null
        // Due gruppi da quattro che non dicono nulla di quelli di partenza, scelti in modo che la rete ne preferisca pochi.
        var best = -1.0
        var at = emptyList<List<Int>>()
        for (s in 0 until (1 shl n)) if (s.countOneBits() == 4) {
            val c = List(n) { if (s hasBit it) 1 else 2 }
            if (Communities.nmi(now, c) > Checker.EPS) continue
            val q = Communities.modularity(g, c)
            if (q > best + Checker.EPS) { best = q; at = listOf(c) } else if (q > best - Checker.EPS) at = at + listOf(c)
        }
        if (at.isEmpty() || at.size > 4) return null
        val hundredth = StrictMath.floor(best * 100 + 1e-6).toInt()
        val rules = listOf(Constraint(ConstraintType.GROUPS, v = 2), Constraint(ConstraintType.MUTUAL_INFORMATION, p = 0, q = 1)) + if (hundredth > 0) listOf(Constraint(ConstraintType.MODULARITY, p = hundredth, q = 100)) else emptyList()
        return Level(id, g.shape, 2, rules.sortedBy { it.type.ordinal }, emptyList(), Play.COLOUR, g.edges(), Marks(colours = at.first()), setting = Setting(before = now, groups = 2))
    }

    // --- Contagi e soglie ----------------------------------------------------------------------

    private fun infected(metric: Metric, id: String, n: Int, rng: Prng, tier: Int): Level? {
        val g = sparse(n, rng, 2 + rng.int(2))
        val again = metric == Metric.REINFECTION
        val from = listOf(1 + rng.int(n))
        val length = if (again) 1 else 1 + rng.int(2)
        val steps = 2 + rng.int(if (tier < 3) 2 else 3)
        val sick = Contagion.infectedAt(g, from, steps, length, again)
        if (sick.size !in 2..n - 2) return null
        // Nel SIS deve contare la reinfezione, altrimenti sarebbe come il SIR.
        if (again && sick == Contagion.infectedAt(g, from, steps, 1, again = false)) return null
        val rule = if (again) Constraint(ConstraintType.INFECTED_SIS, v = steps) else Constraint(ConstraintType.INFECTED_SIR, v = steps, p = length)
        return Level(id, g.shape, sick.size, listOf(rule), emptyList(), Play.SELECT, g.edges(), Marks(nodes = sick), setting = Setting(sources = from))
    }

    private fun varying(metric: Metric, id: String, n: Int, rng: Prng, k: Int, seeds: Boolean): Level? {
        val g = sparse(n, rng, n / 2 + rng.int(2))
        val steps = if (seeds) 4 else 3 + rng.int(2)
        val (p, q) = rng.pick(QUOTAS)
        val (a, b) = rng.pick(QUOTAS)
        val blocked = if (metric == Metric.BLOCKED) listOf(1 + rng.int(n)) else emptyList()
        val need = if (metric == Metric.THRESHOLD_NODE) (1..n).map { 1 + rng.int(minOf(3, Metrics.degree(g, it))) } else emptyList()
        val rule = when (metric) {
            Metric.THRESHOLD_NODE -> Constraint(if (seeds) ConstraintType.NODE_SEEDS else ConstraintType.NODE_PREDICT, v = steps)
            Metric.THRESHOLD_PARITY -> Constraint(if (seeds) ConstraintType.PARITY_SEEDS else ConstraintType.PARITY_PREDICT, a, b, steps, p, q)
            // La novità diventa più facile da accettare col passare del tempo.
            Metric.THRESHOLD_TIME -> Constraint(if (seeds) ConstraintType.TIME_SEEDS else ConstraintType.TIME_PREDICT, 1, 3, steps, 1, 2)
            Metric.BLOCKED -> Constraint(if (seeds) ConstraintType.BLOCKED_SEEDS else ConstraintType.BLOCKED_PREDICT, v = steps, p = p, q = q)
            else -> Constraint(if (seeds) ConstraintType.PAYOFF_SEEDS else ConstraintType.PAYOFF_PREDICT, v = steps, p = 2 + rng.int(3), q = 1 + rng.int(3))
        }
        if (metric == Metric.THRESHOLD_PARITY && p * b == a * q) return null
        if (metric == Metric.COORDINATION && Checker.gcd(rule.p, rule.q) > 1) return null
        val base = Level(id, g.shape, k, listOf(rule), emptyList(), Play.SELECT, g.edges(), setting = Setting(thresholds = need, blocked = blocked))
        fun left(from: List<Int>) = Contagion.varying(base, from, rule).drop(1).count { it == INFINITE } - blocked.size
        if (seeds) {
            val picks = (1..3).firstNotNullOfOrNull { x -> bestPicks(n, x, blocked, ::left).takeIf { it.first == 0 } } ?: return null
            val size = picks.second.first().size
            if (size == 1 && k > 1 && metric != Metric.THRESHOLD_TIME || picks.second.size > n / 2 || left(hubs(g, size, blocked)) == 0) return null
            return base.copy(maxEdges = size, answer = Marks(nodes = picks.second.first()))
        }
        val from = shuffled((1..n).filter { it !in blocked }, rng).take(k).sorted()
        val with = base.copy(setting = base.setting.copy(sources = from))
        val won = Arena.predicted(with, rule).sorted()
        val at = Contagion.varying(base, from, rule)
        // Serve una cascata vera, di almeno due ondate, e qualcuno che resista.
        if (won.size !in 2..n - k - blocked.size - 1 || won.none { at[it] >= 2 }) return null
        return with.copy(maxEdges = won.size, answer = Marks(nodes = won))
    }

    private fun sznajd(id: String, n: Int, rng: Prng): Level? {
        val g = sparse(n, rng, 2 + rng.int(2))
        val win = 1 + rng.int(2)
        val start = (1..n).map { if (rng.chance(0.45)) win else 3 - win }
        if (start.count { it != win } < 3) return null
        val base = Level(id, g.shape, 5, listOf(Constraint(ConstraintType.CONSENSUS_SZNAJD, v = win)), emptyList(), Play.ORDER, g.edges(), setting = Setting(opinions = start))
        val moves = (2..5).firstNotNullOfOrNull { k -> Arena.finish(base.copy(maxEdges = k), emptyList(), 4000) } ?: return null
        return base.copy(maxEdges = moves.size, answer = Marks(moves = moves)).takeIf { luck(it, rng) in 0..25 }
    }

    private fun window(id: String, n: Int, rng: Prng): Level? {
        val g = sparse(n, rng, n / 2 + 1)
        val times = clocked(g, rng)
        val from = 1 + rng.int(5)
        val to = from + 2 + rng.int(3)
        if (to > 9) return null
        val top = Temporal.busiest(n, times, from, to)
        val always = Temporal.busiest(n, times, 1, 9)
        if (top.size > 2 || top.any { it in always } || times.values.count { it in from..to } < 4) return null
        return Level(id, g.shape, top.size, listOf(Constraint(ConstraintType.WINDOW_DEGREE, from, to, top.size)), emptyList(), Play.SELECT, g.edges(), Marks(nodes = top), setting = Setting(times = times))
    }

    private fun hyperMatrix(metric: Metric, id: String, rng: Prng, tier: Int): Level? {
        val line = metric == Metric.LINE_GRAPH
        val n = if (tier < 3) 5 else 6
        val k = (if (line) 4 else 3) + if (tier < 3) 0 else 1
        val sets = List(k) { shuffled((1..n).toList(), rng).take(2 + rng.int(2)).sorted() }
        if (sets.distinct().size < k || sets.flatten().distinct().size < n) return null
        val m = if (line) Matrices.line(sets) else Matrices.incidence(n, sets)
        // Un line graph completo, o vuoto, non insegna nulla.
        if (line && m.sumOf { it.sum() } !in 4..k * (k - 1) - 2) return null
        val cells = m.flatten()
        return Level(
            id, Shape(n), cells.sum(), listOf(Constraint(if (line) ConstraintType.WRITE_LINE else ConstraintType.WRITE_INCIDENCE)), emptyList(), Play.MATRIX, answer = Marks(cells = cells), setting = Setting(sets = sets),
        )
    }

    /** Quante partite giocate a caso, su cento, arrivano in fondo. */
    internal fun luck(level: Level, rng: Prng): Int {
        val all = if (level.rule?.single == true) (1..level.shape.n).map { Edge(it, it) } else level.given.flatMap { listOf(it, Edge(it.v, it.u)) }
        return (1..100).count {
            var moves = emptyList<Edge>()
            while (moves.size < level.maxEdges) moves = moves + (shuffled(all, rng).firstOrNull { Arena.refuseMove(level, moves, it) == null } ?: break)
            Puzzle.isSolved(level, Marks(moves = moves))
        }
    }

    private fun voter(id: String, n: Int, rng: Prng): Level? {
        val g = sparse(n, rng, 2)
        val win = 1 + rng.int(2)
        val fans = shuffled((1..n).toList(), rng).take(2 + rng.int(2))
        val level = Level(
            id, g.shape, n - fans.size, listOf(Constraint(ConstraintType.CONSENSUS_VOTER, v = win)), emptyList(), Play.ORDER, g.edges(),
            setting = Setting(opinions = (1..n).map { if (it in fans) win else 3 - win }),
        )
        val answer = Arena.finish(level, emptyList(), 4000) ?: return null
        return level.copy(answer = Marks(moves = answer)).takeIf { luck(it, rng) in 0..15 }
    }

    private fun majority(id: String, n: Int, rng: Prng): Level? {
        val g = sparse(n, rng, 2 + rng.int(3))
        val win = 1 + rng.int(2)
        val start = (1..n).map { if (rng.chance(0.5)) win else 3 - win }
        if (start.count { it != win } < 3) return null
        val base = Level(id, g.shape, 6, listOf(Constraint(ConstraintType.CONSENSUS_MAJORITY, v = win)), emptyList(), Play.ORDER, g.edges(), setting = Setting(opinions = start))
        val moves = (3..6).firstNotNullOfOrNull { k -> Arena.finish(base.copy(maxEdges = k), emptyList(), 4000) } ?: return null
        return base.copy(maxEdges = moves.size, answer = Marks(moves = moves)).takeIf { luck(it, rng) in 0..30 }
    }

    private fun meeting(id: String, n: Int, rng: Prng, steps: Int, form: Int): Level? {
        val g = sparse(n, rng, 1 + rng.int(2))
        val start = (1..n).map { 8 * (1 + rng.int(11)) }
        val eps = 8 * (3 + rng.int(3))
        val edges = g.edges()
        if (start.distinct().size < n - 1) return null
        val base = Level(id, g.shape, steps, emptyList(), emptyList(), Play.ORDER, edges, setting = Setting(opinions = start, confidence = eps))
        val rule = Constraint(if (form == 0) ConstraintType.OPINION_SPREAD else ConstraintType.OPINION_OF, a = if (form == 0) 0 else 1 + rng.int(n))
        val level = base.copy(constraints = listOf(rule))
        // Tutti gli esiti possibili, fino al numero di mosse concesso.
        val ends = ArrayList<Pair<Double, List<Edge>>>()
        fun go(moves: List<Edge>) {
            val x = Opinions.after(level, moves)
            ends += (if (form == 0) Opinions.spread(x) else x[rule.a]) to moves
            if (moves.size < steps) for (e in edges) if (Arena.refuseMove(level, moves, e) == null) go(moves + e)
        }
        go(emptyList())
        val before = Opinions.spread(Opinions.after(level, emptyList()))
        val end = if (form == 0) ends.minBy { it.first } else ends.filter { it.first == it.first.toInt().toDouble() && it.second.size == steps }.ifEmpty { return null }.let { rng.pick(it) }
        val v = if (form == 0) StrictMath.ceil(end.first).toInt() else end.first.toInt()
        val ways = ends.filter { if (form == 0) it.first <= v else it.first == v.toDouble() }
        if (end.second.size < steps || ways.size > maxOf(2, ends.size / 25) || ways.any { it.second.size < steps } || (form == 0 && v > before * 0.7)) return null
        return level.copy(constraints = listOf(rule.copy(v = v)), answer = Marks(moves = end.second))
    }

    private fun clocked(g: Graph, rng: Prng): Map<Edge, Int> = g.edges().associateWith { 1 + rng.int(9) }

    private fun timed(id: String, n: Int, rng: Prng, goal: ConstraintType?): Level? {
        val g = sparse(n, rng, n / 2 + 1)
        val times = clocked(g, rng)
        val a = 1 + rng.int(n)
        val b = 1 + rng.int(n)
        if (a == b || g.has(a, b)) return null
        val paths = Temporal.paths(times, a, b)
        val ends = listOf(Constraint(ConstraintType.TRACE_FROM, a), Constraint(ConstraintType.TRACE_TO, b))
        fun cost(t: ConstraintType, p: List<Int>) = Temporal.cost(times, p.zipWithNext { x, y -> g.shape.edge(x, y) }, t)
        val answer: List<Int>
        val rule: Constraint
        if (goal == null) {
            // Le strade più corte sulla mappa non rispettano il tempo.
            if (paths.isEmpty() || paths.size > 2 || paths.minOf { it.size - 1 } <= Metrics.distances(g, a)[b]) return null
            answer = paths.first()
            rule = Constraint(ConstraintType.TIMED)
        } else {
            if (paths.size < 3) return null
            val best = paths.minOf { cost(goal, it) }
            val winners = paths.filter { cost(goal, it) == best }
            // Chi vince qui deve perdere almeno in un altro senso di "migliore".
            val others = listOf(ConstraintType.FOREMOST, ConstraintType.FASTEST, ConstraintType.FEWEST_STEPS) - goal
            if (winners.size > 1 || others.all { o -> cost(o, winners.first()) == paths.minOf { cost(o, it) } }) return null
            answer = winners.first()
            rule = Constraint(goal, v = best)
        }
        return Level(id, g.shape, n - 1, ends + rule, emptyList(), Play.TRACE, g.edges(), Marks(trail = answer), setting = Setting(times = times))
    }

    private fun influence(id: String, n: Int, rng: Prng): Level? {
        val g = sparse(n, rng, 2)
        val times = clocked(g, rng)
        val a = 1 + rng.int(n)
        val real = Temporal.reached(n, times, a)
        if (real.size !in 3..n - 3 || real.all { g.has(a, it) }) return null
        return Level(
            id, g.shape, real.size, listOf(Constraint(ConstraintType.INFLUENCE_SET, a, v = real.size)), emptyList(), Play.SELECT, g.edges(), Marks(nodes = real), setting = Setting(times = times),
        )
    }

    private fun contacts(id: String, n: Int, rng: Prng, rules: Int): Level? {
        val g = sparse(n, rng, rng.int(2))
        val order = shuffled(g.edges(), rng)
        if (order.size > 7) return null
        val clock = order.withIndex().associate { (i, e) -> e to i + 1 }
        val reach = (1..n).associateWith { Temporal.reached(n, clock, it) }
        val yes = (1..n).flatMap { a -> reach.getValue(a).filter { !g.has(a, it) }.map { Constraint(ConstraintType.INFORMS, a, it) } }
        val no = (1..n).flatMap { a -> (1..n).filter { it != a && it !in reach.getValue(a) }.map { Constraint(ConstraintType.KEEPS_FROM, a, it) } }
        if (yes.isEmpty() || no.isEmpty()) return null
        val picks = (listOf(rng.pick(yes), rng.pick(no)) + shuffled(yes + no, rng).take(rules - 2)).distinct().sortedBy { it.type.ordinal }
        if (picks.size < rules) return null
        val level = Level(id, g.shape, order.size, picks, emptyList(), Play.ORDER, g.edges(), Marks(moves = order), cutsEdges = true)
        // Non deve bastare un ordine qualunque.
        val lucky = (1..60).count { Puzzle.isSolved(level, Marks(moves = shuffled(order, rng))) }
        return level.takeIf { lucky <= 12 }
    }

    private fun matching(id: String, n: Int, rng: Prng, k: Int): Level? {
        val before = List(n) { it % k + 1 }.let { shuffled(it, rng) }
        val moved = shuffled((0 until n).toList(), rng).take(2 + rng.int(2))
        val after = before.mapIndexed { i, x -> if (i in moved) (x + rng.int(k - 1)) % k + 1 else x }
        if (after.distinct().size < k || Communities.changed(before, after).size < 2) return null
        val g = graphFor(after, rng) ?: return null
        val overlaps = (1..k).map { a -> Communities.jaccard(before, a, after, a).let { Constraint(ConstraintType.MATCH, a, a, p = it.p, q = it.q) } }
        val quality = (Communities.modularity(g, after) * 100 + 1e-6).toInt()
        if (quality < 10 || overlaps.any { it.p == 0 }) return null
        val level = Level(
            id, g.shape, k, overlaps + Constraint(ConstraintType.MODULARITY, p = quality, q = 100), emptyList(), Play.COLOUR, g.edges(), Marks(colours = after), setting = Setting(before = before, groups = k),
        )
        return level.takeIf { solutions(it, 3) in 1..3 }
    }

    /** Un grafo connesso i cui gruppi sono quelli indicati. */
    private fun graphFor(colours: List<Int>, rng: Prng): Graph? {
        val n = colours.size
        val g = Graph(Shape(n))
        for (e in g.shape.allowedEdges) if (colours[e.u - 1] == colours[e.v - 1] && rng.chance(0.85)) g.flip(e)
        val across = g.shape.allowedEdges.filter { colours[it.u - 1] != colours[it.v - 1] }
        repeat(colours.distinct().size + rng.int(2)) { rng.pick(across).let { if (!g.has(it)) g.flip(it) } }
        return g.takeIf { connected(it) }
    }

    /** Quante divisioni risolvono il livello, contando fino a [limit] + 1. Qui i nomi dei gruppi contano. */
    private fun solutions(level: Level, limit: Int): Int {
        val n = level.shape.n
        val k = level.setting.groups
        val c = IntArray(n) { 1 }
        var found = 0
        while (found <= limit) {
            if (Puzzle.isSolved(level, Marks(colours = c.toList()))) found++
            var i = 0
            while (i < n && c[i] == k) c[i++] = 1
            if (i == n) break
            c[i]++
        }
        return found
    }

    private fun events(id: String, n: Int, rng: Prng, variant: Int?): Level? {
        val k = 4
        val pick = variant ?: rng.int(4)
        val before: List<Int>
        val after: List<Int>
        when (pick) {
            // Due gruppi si uniscono, un terzo resta.
            0 -> { before = shuffled(List(n) { it % 3 + 1 }, rng); after = before.map { if (it == 2) 1 else it } }
            // Un gruppo si divide.
            1 -> {
                before = shuffled(List(n) { if (it < 3) 2 else 1 }, rng)
                var i = 0
                after = before.map { if (it == 1 && i++ % 2 == 0) 3 else it }
            }
            // Ne nasce uno nuovo, con un nodo da ognuno degli altri.
            2 -> {
                before = shuffled(List(n) { it % 2 + 1 }, rng)
                val from = (1..2).map { g -> before.indexOf(g) }
                after = before.mapIndexed { i, x -> if (i in from) 3 else x }
            }
            // Uno sparisce, e i suoi nodi si disperdono.
            else -> {
                before = shuffled(List(n) { if (it < 2) 3 else it % 2 + 1 }, rng)
                var i = 0
                after = before.map { if (it == 3) 1 + i++ % 2 else it }
            }
        }
        val g = graphFor(after, rng) ?: return null
        val quality = (Communities.modularity(g, after) * 100 + 1e-6).toInt()
        if (quality < 10) return null
        fun count(t: ConstraintType, x: Int) = Constraint(t, v = x)
        val counts = listOf(
            count(ConstraintType.MERGES, Communities.merges(before, after).size), count(ConstraintType.SPLITS, Communities.splits(before, after).size),
            count(ConstraintType.BIRTHS, Communities.births(before, after).size), count(ConstraintType.DEATHS, Communities.deaths(before, after).size),
        )
        val main = counts[pick]
        if (main.v == 0) return null
        // Un secondo evento che invece non deve accadere rende più stretta la scelta.
        val quiet = counts.filter { it.v == 0 }.ifEmpty { return null }.let { rng.pick(it) }
        val level = Level(
            id, g.shape, k, listOf(main, quiet).sortedBy { it.type.ordinal } + Constraint(ConstraintType.MODULARITY, p = quality, q = 100), emptyList(), Play.COLOUR, g.edges(), Marks(colours = after),
            setting = Setting(before = before, groups = k),
        )
        return level.takeIf { !Puzzle.isSolved(it, Marks(colours = before)) }
    }

    private fun smoothness(id: String, n: Int, rng: Prng): Level? {
        val k = 2 + rng.int(2)
        val (g, now) = planted(n, k, rng)
        if (!connected(g)) return null
        val before = now.mapIndexed { _, x -> if (rng.chance(0.35)) 1 + rng.int(k) else x }
        if (before.distinct().size < k) return null
        val allowed = 1 + rng.int(2)
        var best = -1.0
        var at = emptyList<List<Int>>()
        for (picks in changes(before, k, allowed)) {
            val q = Communities.modularity(g, picks)
            if (q > best + Checker.EPS) { best = q; at = listOf(picks) } else if (q > best - Checker.EPS) at = at + listOf(picks)
        }
        // La divisione migliore in assoluto costerebbe troppi spostamenti: bisogna scegliere.
        if (at.size > 2 || best < 0.12 || Communities.best(g, k).first <= best + 0.01 || Communities.changed(before, at.first()).size < allowed) return null
        if ((Communities.modularity(g, before) * 100).toInt() >= (best * 100 + 1e-6).toInt()) return null
        return Level(
            id, g.shape, k, listOf(Constraint(ConstraintType.MODULARITY, p = (best * 100 + 1e-6).toInt(), q = 100), Constraint(ConstraintType.CHANGES_MAX, v = allowed)), emptyList(), Play.COLOUR, g.edges(),
            Marks(colours = at.first()), setting = Setting(before = before, groups = k),
        )
    }

    private fun changes(from: List<Int>, k: Int, max: Int): List<List<Int>> {
        var all = setOf(from)
        repeat(max) { all = all + all.flatMap { c -> c.indices.flatMap { i -> (1..k).map { x -> c.mapIndexed { j, y -> if (j == i) x else y } } } } }
        return all.toList()
    }

    private fun hyper(metric: Metric, id: String, rng: Prng, tier: Int, known: Set<Metric>): Level? {
        val n = minOf(7, 5 + tier / 2)
        val k = if (tier < 2) 2 + rng.int(2) else 3 + rng.int(2)
        val sets = List(k) { shuffled((1..n).toList(), rng).take(2 + rng.int(3)).sorted() }
        if (sets.distinct().size < k || sets.flatten().distinct().size < n - 1) return null
        fun letters(t: ConstraintType) = (1..k).flatMap { a -> (a + 1..k).map { b -> Constraint(t, a, b) } }
        fun own(m: Metric): List<Constraint> = when (m) {
            Metric.HYPEREDGE -> (1..k).map { Constraint(ConstraintType.HYPER_SIZE, it) } + (1..n).map { Constraint(ConstraintType.HYPER_DEGREE, it) }
            Metric.HYPER_OVERLAP -> letters(ConstraintType.HYPER_SHARED)
            Metric.CLIQUE_PROJECTION -> listOf(Constraint(ConstraintType.HYPER_PROJECTED))
            Metric.HYPER_DISTANCE -> letters(ConstraintType.HYPER_DISTANCE).flatMap { c -> (1..2).map { c.copy(p = it) } }
            else -> listOf(Constraint(ConstraintType.HYPER_OPEN), Constraint(ConstraintType.HYPER_CLOSED))
        }
        val blank = Level(id, Shape(n), sets.sumOf { it.size }, emptyList(), emptyList(), Play.HYPER, setting = Setting(groups = k))
        fun true_(c: Constraint): Constraint? {
            val r = Arena.check(blank, Marks(sets = sets), c).reading
            return (r as? Reading.Count)?.value?.let { c.copy(v = it) }
        }
        val main = shuffled(own(metric), rng).mapNotNull(::true_).filter { c ->
            when (c.type) {
                ConstraintType.HYPER_DISTANCE -> c.v >= 2
                ConstraintType.HYPER_SHARED, ConstraintType.HYPER_OPEN, ConstraintType.HYPER_CLOSED -> c.v > 0
                ConstraintType.HYPER_DEGREE -> c.v != 1
                else -> true
            }
        }.take(if (metric == Metric.HYPEREDGE) 3 else 1 + rng.int(2))
        if (main.isEmpty()) return null
        val rest = shuffled(listOf(Metric.HYPEREDGE, Metric.HYPER_OVERLAP, Metric.CLIQUE_PROJECTION).filter { it in known && it.ordinal <= metric.ordinal && it != metric }, rng)
            .flatMap { m -> shuffled(own(m), rng).mapNotNull(::true_).filter { it.v > 0 }.take(2) }.take(2 + minOf(2, tier / 2))
        val rules = (main + rest).distinctBy { listOf(it.type, it.a, it.b) }.sortedWith(compareBy({ it.type.ordinal }, { it.a }, { it.b }))
        if (rules.size < 3) return null
        return blank.copy(constraints = rules, answer = Marks(sets = sets))
    }
}
