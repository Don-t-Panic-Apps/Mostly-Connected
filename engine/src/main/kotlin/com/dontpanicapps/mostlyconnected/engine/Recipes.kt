package com.dontpanicapps.mostlyconnected.engine

import com.dontpanicapps.mostlyconnected.engine.Scenarios.bestPicks
import com.dontpanicapps.mostlyconnected.engine.Scenarios.connected
import com.dontpanicapps.mostlyconnected.engine.Scenarios.luck
import com.dontpanicapps.mostlyconnected.engine.Scenarios.planted
import com.dontpanicapps.mostlyconnected.engine.Scenarios.randomArcs
import com.dontpanicapps.mostlyconnected.engine.Scenarios.shuffled
import com.dontpanicapps.mostlyconnected.engine.Scenarios.sparse
import kotlin.math.PI

/** Ricette per segni, nuclei, motivi, colori, flussi, viste locali, piattaforme, strati e complessi. */
internal object Recipes {
    private fun c(t: ConstraintType, a: Int = 0, b: Int = 0, v: Int = 0, p: Int = 0, q: Int = 1) = Constraint(t, a, b, v, p, q)

    // --- Segni ------------------------------------------------------------------------------

    /** Una divisione in due fazioni con i segni che ne seguono, su una rete con qualche triangolo. */
    private fun camps(n: Int, rng: Prng): Triple<Graph, List<Int>, Set<Edge>>? {
        val g = sparse(n, rng, n / 2 + 1)
        val side = List(n) { 1 + rng.int(2) }
        if (!connected(g) || g.edgeCount > n + 4 || Metrics.triangles(g) < 2 || side.count { it == 1 } !in 2..n - 2) return null
        return Triple(g, side, g.edges().filter { side[it.u - 1] != side[it.v - 1] }.toSet())
    }

    fun balance(id: String, n: Int, rng: Prng, form: Int): Level? {
        val (g, _, neg) = camps(n, rng) ?: return null
        val edges = g.edges()
        if (form == 0) {
            // Metà dei legami è già decisa: gli altri vanno di conseguenza.
            val fixed = shuffled(edges, rng).take(edges.size / 2)
            val open = neg.filter { it !in fixed }
            val shown = neg.filter { it in fixed }
            if (shown.size < 2 || open.size !in 2..4) return null
            return Level(
                id, g.shape, edges.size - fixed.size, listOf(c(ConstraintType.BALANCE), c(ConstraintType.NEGATIVES, v = neg.size)), emptyList(), Play.SELECT, edges, Marks(edges = open), cutsEdges = true,
                setting = Setting(signs = shown, fixed = fixed),
            )
        }
        val chosen = shuffled(edges, rng).take(2 + rng.int(3)).toSet()
        val tense = Signed.tense(g, chosen).size
        if (tense < 2 || chosen.all { e -> Signed.tense(g, setOf(e)).isEmpty() }) return null
        return Level(
            id, g.shape, chosen.size, listOf(c(ConstraintType.NEGATIVES, v = chosen.size), c(ConstraintType.TENSE_TRIANGLES, v = tense)), emptyList(), Play.SELECT, edges, Marks(edges = chosen.toList()), cutsEdges = true,
        )
    }

    fun factions(id: String, n: Int, rng: Prng, tense: Boolean): Level? {
        val (g, _, neg) = camps(n, rng) ?: return null
        val signs = if (tense) shuffled(g.edges(), rng).take(2).fold(neg) { s, e -> if (e in s) s - e else s + e } else neg
        val (bad, side) = Signed.best(n, g.edges(), signs)
        if (tense != (bad > 0) || side.count { it == 1 } !in 2..n - 2 || signs.size < 3) return null
        return Level(id, g.shape, 2, listOf(c(ConstraintType.FACTIONS, v = bad)), emptyList(), Play.COLOUR, g.edges(), Marks(colours = side), setting = Setting(groups = 2, signs = signs.sortedWith(compareBy({ it.u }, { it.v }))))
    }

    fun flips(id: String, n: Int, rng: Prng, most: Int): Level? {
        val (g, _, neg) = camps(n, rng) ?: return null
        val signs = shuffled(g.edges(), rng).take(most).fold(neg) { s, e -> if (e in s) s - e else s + e }
        val (bad, side) = Signed.best(n, g.edges(), signs)
        if (bad != most || signs.size < 3) return null
        return Level(id, g.shape, bad, listOf(c(ConstraintType.FLIPS, v = bad)), emptyList(), Play.SELECT, g.edges(), Marks(edges = Signed.misplaced(g.edges(), signs, side)), cutsEdges = true, setting = Setting(signs = signs.sortedWith(compareBy({ it.u }, { it.v }))))
    }

    // --- Nuclei e crolli --------------------------------------------------------------------

    fun core(id: String, n: Int, rng: Prng, k: Int): Level? {
        val g = sparse(n, rng, n / 2 + 1 + rng.int(2))
        val inside = Cores.core(g, k)
        // Guardare solo il grado deve trarre in inganno.
        if (!connected(g) || inside.size !in 3..n - 2 || (1..n).filter { Metrics.degree(g, it) >= k } == inside) return null
        return Level(id, g.shape, inside.size, listOf(c(ConstraintType.CORE_NODES, p = k)), emptyList(), Play.SELECT, g.edges(), Marks(nodes = inside))
    }

    fun overload(id: String, n: Int, rng: Prng, form: Int): Level? {
        val g = sparse(n, rng, 1 + rng.int(3))
        if (!connected(g)) return null
        // Il carico cresce con i legami; il limite è il carico più un margine uguale per tutti, come nel modello di Motter e Lai.
        val load = (1..n).map { 6 * Metrics.degree(g, it) }
        val (p, q) = rng.pick(listOf(1 to 3, 1 to 2, 2 to 3))
        val limit = load.map { it + it * p / q }
        val base = Level(id, g.shape, 1, listOf(c(ConstraintType.FALLEN)), emptyList(), Play.SELECT, g.edges(), setting = Setting(loads = load, limits = limit))
        val first = listOf(1 + rng.int(n))
        val with = base.copy(setting = base.setting.copy(sources = first))
        val down = Cores.fallen(with, first)
        val (at, x) = Cores.collapse(g, load, limit, first)
        // I carichi devono restare facili da scrivere: al più un decimale.
        if (x.any { kotlin.math.abs(it * 2 - StrictMath.rint(it * 2)) > Checker.EPS }) return null
        return when (form) {
            0 -> if (down.size !in 3..n - 1 || down.none { at[it] >= 2 }) null else with.copy(maxEdges = down.size - 1, answer = Marks(nodes = down - first.toSet()))
            1 -> {
                if (down.size < n / 2 + 1) return null
                val (best, picks) = bestPicks(n, 1, first) { Cores.fallen(with, first, it).size }
                if (best > down.size - 2 || picks.size > 2) null else with.copy(constraints = listOf(c(ConstraintType.FALL_MAX, v = best)), answer = Marks(nodes = picks.first()))
            }
            else -> {
                val (best, picks) = bestPicks(n, 1, emptyList()) { -Cores.fallen(base, it).size }
                val hub = (1..n).maxBy { load[it - 1] }
                if (-best < n - 2 || picks.size > 2 || listOf(hub) in picks) null else base.copy(constraints = listOf(c(ConstraintType.FALL_MIN, v = -best)), answer = Marks(nodes = picks.first()))
            }
        }
    }

    // --- Motivi -----------------------------------------------------------------------------

    fun find(id: String, n: Int, rng: Prng, type: ConstraintType): Level? {
        val g = randomArcs(n, rng, n + 2 + rng.int(3))
        val shape = if (type == ConstraintType.FIND_BACK) ConstraintType.FEEDBACK else ConstraintType.FEED_FORWARD
        val found = Motifs.all(g, shape)
        // L'altro motivo c'è, per confondere le idee.
        val other = Motifs.all(g, if (shape == ConstraintType.FEEDBACK) ConstraintType.FEED_FORWARD else ConstraintType.FEEDBACK)
        if (found.size != 1 || other.isEmpty() || !connected(g.undirected())) return null
        return Level(id, g.shape, 3, listOf(c(type)), emptyList(), Play.SELECT, g.edges(), Marks(nodes = found.first()))
    }

    // --- Colori, coppie, flussi -------------------------------------------------------------

    fun colouring(id: String, n: Int, rng: Prng, k: Int): Level? {
        val g = sparse(n, rng, if (k == 2) 2 else n / 2 + 2 + rng.int(3))
        if (!connected(g) || Matchings.chromatic(g) != k || g.edgeCount < n) return null
        return Level(id, g.shape, k + 1, listOf(c(ConstraintType.PROPER), c(ConstraintType.COLOURS_MAX, v = k)), emptyList(), Play.COLOUR, g.edges(), Marks(colours = Matchings.colouring(g, k)!!), setting = Setting(groups = k + 1))
    }

    fun pairing(id: String, n: Int, rng: Prng): Level? {
        val g = sparse(n, rng, 2 + rng.int(3))
        val best = Matchings.pairing(g)
        if (!connected(g) || best.size < 3) return null
        // Prendendo gli archi uno dopo l'altro senza pensarci, di solito si resta sotto.
        val lucky = (1..40).count {
            val used = mutableListOf<Edge>()
            for (e in shuffled(g.edges(), rng)) if (used.none { u -> u.touches(e.u) || u.touches(e.v) }) used += e
            used.size == best.size
        }
        if (lucky > 16) return null
        return Level(id, g.shape, best.size, listOf(c(ConstraintType.PAIRING, v = best.size)), emptyList(), Play.SELECT, g.edges(), Marks(edges = best), cutsEdges = true)
    }

    /** Una rete di tubi da sinistra a destra: sorgente 1, destinazione n. */
    fun pipes(id: String, n: Int, rng: Prng, cut: Boolean): Level? {
        val mid = (2 until n).toList()
        val half = mid.take(mid.size / 2)
        val far = mid.drop(mid.size / 2)
        val arcs = (half.map { Edge(1, it) } + far.map { Edge(it, n) } + half.flatMap { a -> far.filter { rng.chance(0.55) }.map { Edge(a, it) } } + half.zipWithNext().filter { rng.chance(0.4) }.map { (a, b) -> Edge(a, b) } + far.zipWithNext().filter { rng.chance(0.3) }.map { (a, b) -> Edge(a, b) })
            .sortedWith(compareBy({ it.u }, { it.v }))
        if (mid.any { i -> arcs.none { it.u == i } || arcs.none { it.v == i } } || arcs.size !in n..n + 4) return null
        val cap = arcs.associateWith { 1 + rng.int(4) }
        val best = Matchings.maxFlow(n, cap, 1, n)
        // Il collo di bottiglia non deve essere all'inizio né alla fine.
        if (best !in 3..6 || best == cap.filterKeys { it.u == 1 }.values.sum() || best == cap.filterKeys { it.v == n }.values.sum()) return null
        val layout = (1..n).map { i -> when (i) { 1 -> 0f to 0.5f; n -> 1f to 0.5f; in half -> 0.33f to (half.indexOf(i) + 0.5f) / half.size; else -> 0.68f to (far.indexOf(i) + 0.5f) / far.size } }
        val base = Level(id, Shape(n, directed = true), cap.values.sum(), listOf(c(ConstraintType.FLOW, 1, n, best)), emptyList(), Play.ORDER, arcs, layout = layout, setting = Setting(weights = cap))
        if (!cut) return base.copy(answer = Marks(moves = Matchings.flow(n, cap, 1, n, best)!!.flatMap { (e, x) -> List(x) { e } }))
        val cuts = (1 until (1 shl arcs.size)).filter { it.countOneBits() <= 4 }.map { s -> arcs.filterIndexed { i, _ -> s hasBit i } }
            .filter { x -> x.sumOf { cap.getValue(it) } == best && !(Metrics.reach(Graph(base.shape, arcs - x.toSet()), 1) hasBit n) }
        if (cuts.isEmpty() || cuts.size > 2) return null
        return base.copy(maxEdges = cuts.first().size + 1, constraints = listOf(c(ConstraintType.MIN_CUT, 1, n, best)), play = Play.SELECT, answer = Marks(edges = cuts.first()), cutsEdges = true)
    }

    // --- Viste locali -----------------------------------------------------------------------

    private fun circle(n: Int) = (0 until n).map { i -> (-PI / 2 + i * 2 * PI / n).let { (0.5 + 0.5 * StrictMath.cos(it)).toFloat() to (0.5 + 0.5 * StrictMath.sin(it)).toFloat() } }

    fun navigate(id: String, n: Int, rng: Prng, build: Boolean): Level? {
        val ring = Metrics.ring(n, 2)
        val a = 1 + rng.int(n)
        val b = 1 + rng.int(n)
        if (Local.ring(n, a, b) < n / 2 - 1) return null
        val g = Graph(Shape(n), ring)
        repeat(if (build) 1 + rng.int(2) else 3 + rng.int(2)) { rng.pick(g.shape.allowedEdges).let { if (!g.has(it)) g.flip(it) } }
        val way = Local.greedy(g, a, b) ?: return null
        val steps = way.size - 1
        val short = Metrics.distances(g, a)[b]
        if (steps < 3 || way.zipWithNext().count { (x, y) -> Local.ring(n, x, y) > 1 } == 0) return null
        if (!build) {
            // La strada golosa deve essere diversa da quella più corta.
            if (steps == short) return null
            return Level(id, g.shape, steps, listOf(c(ConstraintType.GREEDY_ROUTE, a, b)), emptyList(), Play.TRACE, g.edges(), Marks(trail = way), layout = circle(n))
        }
        if (steps > Local.ring(n, a, b) - 2) return null
        return Level(id, g.shape, g.edgeCount, listOf(c(ConstraintType.REWIRED_MAX, b = 2), c(ConstraintType.GREEDY_STEPS, a, b, steps)), g.edges(), given = ring)
    }

    fun ego(id: String, n: Int, rng: Prng): Level? {
        val g = sparse(n, rng, n / 2 + 1)
        val a = 1 + rng.int(n)
        val net = Local.egoEdges(g, a)
        val d = Metrics.degree(g, a)
        if (!connected(g) || d !in 3..n - 3 || net.size - d < 1 || net.size > g.edgeCount - 2) return null
        return Level(id, g.shape, net.size, listOf(c(ConstraintType.EGO_NET, a)), emptyList(), Play.SELECT, g.edges(), Marks(edges = net), cutsEdges = true)
    }

    // --- Opinioni e piattaforme ---------------------------------------------------------------

    fun quorum(id: String, n: Int, rng: Prng, q: Int): Level? {
        val g = sparse(n, rng, n / 2 + rng.int(2))
        val win = 1 + rng.int(2)
        val start = (1..n).map { if (rng.chance(0.5)) win else 3 - win }
        if (start.count { it != win } < 3 || g.adj.drop(1).any { it.countOneBits() < q }) return null
        val base = Level(id, g.shape, 6, listOf(c(ConstraintType.CONSENSUS_Q, v = win, p = q)), emptyList(), Play.ORDER, g.edges(), setting = Setting(opinions = start))
        val moves = (3..6).firstNotNullOfOrNull { k -> Arena.finish(base.copy(maxEdges = k), emptyList(), 4000) } ?: return null
        return base.copy(maxEdges = moves.size, answer = Marks(moves = moves)).takeIf { luck(it, rng) in 0..30 }
    }

    fun herd(id: String, n: Int, rng: Prng, seeds: Boolean): Level? {
        // Più persone si vedono, più facilmente parte il gregge.
        val g = Graph(Shape(n))
        for (e in g.shape.allowedEdges) if (rng.chance(0.6)) g.flip(e)
        if (!connected(g)) return null
        val own = List(n) { 1 + rng.int(2) }
        val x = Herd.choices(g, own)
        val layout = circle(n)
        val base = Level(id, g.shape, 1, listOf(c(ConstraintType.HERD)), emptyList(), Play.SELECT, g.edges(), layout = layout, setting = Setting(opinions = own))
        if (!seeds) {
            val two = (1..n).filter { x[it - 1] == 2 }
            if (two.size !in 2..n - 2 || own.indices.count { own[it] != x[it] } < 2) return null
            return base.copy(maxEdges = two.size, answer = Marks(nodes = two))
        }
        fun left(picks: List<Int>) = Herd.choices(g, own.mapIndexed { i, k -> if (i + 1 in picks) 1 else k }).count { it == 2 }
        val k = 1 + rng.int(2)
        val (best, picks) = bestPicks(n, k, (1..n).filter { own[it - 1] == 1 }, ::left)
        if (picks.isEmpty() || left(emptyList()) - best < k + 2 || picks.size > 2) return null
        return base.copy(maxEdges = k, constraints = listOf(c(ConstraintType.HERD_SEEDS, v = n - best)), answer = Marks(nodes = picks.first()))
    }

    fun feed(id: String, n: Int, rng: Prng): Level? {
        val g = sparse(n, rng, 2 + rng.int(2))
        val x = List(n) { 10 * rng.int(11) }
        val limit = 30 + 10 * rng.int(3)
        if (x.distinct().size < n - 1) return null
        val base = Level(id, g.shape, 4, listOf(c(ConstraintType.FEED_SPREAD)), emptyList(), Play.ORDER, g.edges(), setting = Setting(opinions = x, confidence = limit))
        // La distanza più piccola che si raggiunge in quattro incontri, provandoli tutti.
        var best = 101.0
        var at = emptyList<Edge>()
        var count = 0
        fun go(m: List<Edge>) {
            Opinions.spread(Opinions.after(base, m)).let { if (it < best - Checker.EPS) { best = it; at = m; count = 1 } else if (it < best + Checker.EPS) count++ }
            if (m.size < 4) for (i in 1..n) Edge(i, i).let { if (Arena.refuseMove(base, m, it) == null) go(m + it) }
        }
        go(emptyList())
        val start = (x.max() - x.min()).toDouble()
        if (at.size < 3 || best > start - 20 || best < 5) return null
        val goal = StrictMath.ceil(best).toInt()
        return base.copy(maxEdges = at.size, constraints = listOf(c(ConstraintType.FEED_SPREAD, v = goal)), answer = Marks(moves = at)).takeIf { luck(it, rng) <= 25 }
    }

    fun coevolve(id: String, n: Int, rng: Prng, parts: Int): Level? {
        val g = sparse(n, rng, 1 + rng.int(2))
        val start = (1..n).map { 1 + rng.int(2) }
        if (start.count { it == 1 } !in 2..n - 2) return null
        val base = Level(id, g.shape, 5, listOf(c(ConstraintType.SETTLED), c(ConstraintType.SETTLED_PARTS, v = parts)), emptyList(), Play.ORDER, g.edges(), setting = Setting(opinions = start))
        if (Opinions.discordant(base, emptyList()).size < 3) return null
        val moves = (2..4).firstNotNullOfOrNull { k -> Arena.finish(base.copy(maxEdges = k), emptyList(), 3000) } ?: return null
        if (moves.size < 2) return null
        return base.copy(maxEdges = moves.size, answer = Marks(moves = moves))
    }

    // --- Strati -----------------------------------------------------------------------------

    fun multiplex(id: String, n: Int, rng: Prng): Level? {
        fun tree() = sparse(n, rng, 0, reach = 2).edges()
        val a = tree()
        val b = tree()
        if (a.any { it in b }) return null
        val given = (a + b).sortedWith(compareBy({ it.u }, { it.v }))
        val x = 1 + rng.int(n)
        val k = b.count { it.touches(x) }
        if (given.count { it.touches(x) } < 3 || k !in 1..2) return null
        return Level(id, Shape(n), given.size, listOf(c(ConstraintType.LAYERS_CONNECTED), c(ConstraintType.LAYER_DEGREE, x, 2, k)), emptyList(), Play.SELECT, given, Marks(edges = b), cutsEdges = true)
    }

    fun layered(id: String, n: Int, rng: Prng, few: Boolean): Level? {
        val g = sparse(n, rng, 3 + rng.int(2))
        val k = g.edges().associateWith { 1 + rng.int(2) }
        val a = 1 + rng.int(n)
        val b = 1 + rng.int(n)
        if (a == b) return null
        val ways = mutableListOf<List<Int>>()
        fun go(t: List<Int>) { if (t.last() == b) ways += t else for (j in g.adj[t.last()].bits()) if (j !in t) go(t + j) }
        go(listOf(a))
        fun edges(t: List<Int>) = t.zipWithNext { u, v -> g.shape.edge(u, v) }
        val cost = ways.associateWith { Layers.cost(k, edges(it))!! }
        val short = ways.minOf { it.size }
        val best = cost.values.minOf { it.first }
        val top = cost.filterValues { it.first == best }
        val changes = cost.values.minOf { it.second }
        if (ways.size < 3 || best < 4) return null
        if (few) {
            // Meno cambi possibili, anche se la strada è più lunga.
            val calm = cost.filterValues { it.second == changes }
            if (top.values.any { it.second == changes } || calm.size > 2) return null
            return calm.entries.minBy { it.value.first }.let { (t, x) -> Level(id, g.shape, g.edgeCount, listOf(c(ConstraintType.LAYER_ROUTE, a, b, x.first), c(ConstraintType.LAYER_CHANGES, v = changes)), emptyList(), Play.TRACE, g.edges(), Marks(trail = t), setting = Setting(layers = k)) }
        }
        // Chi conta solo gli archi sbaglia strada.
        if (top.size > 2 || top.keys.any { it.size == short }) return null
        return Level(id, g.shape, g.edgeCount, listOf(c(ConstraintType.LAYER_ROUTE, a, b, best)), emptyList(), Play.TRACE, g.edges(), Marks(trail = top.keys.first()), setting = Setting(layers = k))
    }

    fun mutual(id: String, n: Int, rng: Prng): Level? {
        val a = sparse(n, rng, rng.int(2)).edges()
        val b = sparse(n, rng, rng.int(2)).edges().filter { rng.chance(0.85) }
        val k = (a + b).distinct().sortedWith(compareBy({ it.u }, { it.v })).associateWith { (if (it in a) 1 else 0) + (if (it in b) 2 else 0) }
        val parts = Layers.mutual(n, k)
        if (parts[0].size !in 3..n - 2 || parts[1].size == parts[0].size || k.size > n + 5) return null
        return Level(id, Shape(n), parts[0].size, listOf(c(ConstraintType.MUTUAL_PART)), emptyList(), Play.SELECT, k.keys.toList(), Marks(nodes = parts[0]), setting = Setting(layers = k))
    }

    // --- Complessi --------------------------------------------------------------------------

    private fun both(form: Int, tier: Int) = form == 2 && tier > 4

    /** [form]: 0 solo triangoli, 1 una faccia da quattro nodi con tutti i suoi triangoli, 2 facce e buchi insieme. */
    fun complex(metric: Metric, id: String, n: Int, rng: Prng, tier: Int, form: Int): Level? {
        val solid = form == 1 && metric != Metric.HOLES
        val g = sparse(n, rng, n / 2 + 2 + rng.int(2))
        val t = Cores.triangles(g)
        val four = t.flatMap { x -> (1..n).filter { it > x.last() && x.all { i -> g.has(i, it) } }.map { x + it } }
        if (!connected(g) || t.size !in (if (solid || both(form, tier)) 4..7 else 2..5) || solid && four.size != 1) return null
        val fill = if (solid) four.first().let { s -> listOf(s) + s.map { s - it } } else shuffled(t, rng).take(if (metric == Metric.HOLES) 1 + rng.int(minOf(3, t.size)) else if (both(form, tier)) 4 else 2 + rng.int(2))
        val sets = fill + if (solid) (t - fill.toSet()).take(rng.int(2)) else emptyList()
        if (sets.size > 6) return null
        val three = Complexes.faces(sets, 3)
        val holes = Complexes.holes(g, sets)
        val free = Complexes.holes(g, emptyList())
        val both = form == 2 && metric != Metric.COMPLEX
        // Facce sovrapposte: riempirne una in più non sempre chiude un buco in più.
        if (both && free - holes == three && tier > 4) return null
        val rules = if (both) listOf(c(ConstraintType.COMPLEX), c(ConstraintType.FACE_COUNT, p = 3, v = three), c(ConstraintType.HOLES, v = holes)) else when (metric) {
            Metric.COMPLEX -> listOfNotNull(c(ConstraintType.COMPLEX), if (solid) c(ConstraintType.FACE_COUNT, p = 4, v = 1) else c(ConstraintType.FACE_COUNT, p = 3, v = three))
            Metric.FACES -> listOfNotNull(c(ConstraintType.COMPLEX), c(ConstraintType.FACE_COUNT, p = 3, v = three), if (solid) c(ConstraintType.FACE_COUNT, p = 4, v = 1) else null)
            else -> listOf(c(ConstraintType.COMPLEX), c(ConstraintType.HOLES, v = holes))
        }
        if (metric == Metric.HOLES && (holes == free || free < 2) || metric != Metric.HOLES && !solid && three == t.size && tier > 1) return null
        return Level(id, g.shape, sets.sumOf { it.size }, rules, emptyList(), Play.HYPER, g.edges(), Marks(sets = sets), setting = Setting(groups = sets.size))
    }
}
