package com.dontpanicapps.graphsudoku.engine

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
        Metric.HYPEREDGE, Metric.HYPER_OVERLAP, Metric.CLIQUE_PROJECTION, Metric.HYPER_DISTANCE, Metric.SIMPLICIAL,
    )

    private const val ATTEMPTS = 3000

    /** @param variant sceglie tra le forme di una ricetta; null per una a caso. */
    fun make(metric: Metric, seed: Int, tier: Int, metrics: Set<Metric> = Metric.entries.toSet(), variant: Int? = null): Level {
        val rng = Prng(seed)
        repeat(ATTEMPTS) { attempt ->
            // Se con questa grandezza non si trova nulla, se ne prova una più piccola.
            val n = minOf(9, 6 + tier / 2) - attempt / 1000
            build(metric, "${metric.key}-$seed", maxOf(5, n), rng, tier, metrics, variant)?.let { return it }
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
        else -> hyper(metric, id, rng, tier, known)
    }

    // --- Grafi di partenza ------------------------------------------------------------------

    private fun <T> shuffled(l: List<T>, rng: Prng): List<T> {
        val x = l.toMutableList()
        for (i in x.indices.reversed()) { val j = rng.int(i + 1); val t = x[i]; x[i] = x[j]; x[j] = t }
        return x
    }

    /** Un albero casuale con qualche arco in più. */
    private fun sparse(n: Int, rng: Prng, extra: Int, reach: Int = 3): Graph {
        val order = shuffled((1..n).toList(), rng)
        val g = Graph(Shape(n))
        // Ogni nodo si lega a uno degli ultimi entrati: la rete si allunga invece di diventare una stella.
        for (i in 1 until n) g.flip(g.shape.edge(order[i], order[maxOf(0, i - 1 - rng.int(reach))]))
        repeat(extra) { rng.pick(g.shape.allowedEdges).let { if (!g.has(it)) g.flip(it) } }
        return g
    }

    /** Gruppi fitti uniti da pochi archi, con la divisione di partenza. */
    private fun planted(n: Int, k: Int, rng: Prng): Pair<Graph, List<Int>> {
        val order = shuffled((1..n).toList(), rng)
        val group = IntArray(n) { 0 }
        order.forEachIndexed { i, v -> group[v - 1] = if (i < 2 * k) i % k + 1 else 1 + rng.int(k) }
        val g = Graph(Shape(n))
        for (e in g.shape.allowedEdges) if (group[e.u - 1] == group[e.v - 1] && rng.chance(0.8)) g.flip(e)
        val across = g.shape.allowedEdges.filter { group[it.u - 1] != group[it.v - 1] }
        repeat(k + rng.int(2)) { rng.pick(across).let { if (!g.has(it)) g.flip(it) } }
        return g to group.toList()
    }

    private fun connected(g: Graph) = Metrics.components(g).size == 1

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
    private fun bestPicks(n: Int, k: Int, banned: List<Int>, score: (List<Int>) -> Int): Pair<Int, List<List<Int>>> {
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

    /** Quante partite giocate a caso, su cento, arrivano in fondo. */
    private fun luck(level: Level, rng: Prng): Int {
        val all = if (level.rule == Rule.FOLLOW) (1..level.shape.n).map { Edge(it, it) } else level.given.flatMap { listOf(it, Edge(it.v, it.u)) }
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
