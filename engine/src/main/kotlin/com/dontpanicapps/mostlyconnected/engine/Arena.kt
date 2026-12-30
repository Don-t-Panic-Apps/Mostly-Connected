package com.dontpanicapps.mostlyconnected.engine

import kotlin.math.abs

/** Regole di gruppi, scelte, sequenze, ipergrafi e matrici. */
object Arena {
    val PLAYS = setOf(Play.COLOUR, Play.SELECT, Play.ORDER, Play.HYPER, Play.MATRIX, Play.READ)

    fun graph(level: Level) = Graph(level.shape, level.given)

    /** I gruppi attuali: all'inizio quelli di prima, se ci sono, altrimenti tutti insieme. */
    fun colours(level: Level, m: Marks): List<Int> = m.colours.ifEmpty { level.setting.before.ifEmpty { List(level.shape.n) { 1 } } }
    fun sets(level: Level, m: Marks): List<List<Int>> = m.sets.ifEmpty { List(level.setting.groups) { emptyList() } }
    fun order(level: Level, m: Marks): List<Int> = m.order.ifEmpty { (1..level.shape.n).toList() }
    fun reorders(level: Level) = level.constraints.any { it.type == ConstraintType.WRITE_BLOCKS }
    fun cells(level: Level, m: Marks): List<List<Int>> = Matrices.target(level).let { t -> if (m.cells.isEmpty()) t.map { r -> r.map { 0 } } else m.cells.chunked(t[0].size) }
    /** Le caselle ancora sbagliate, come riga e colonna da zero. */
    fun wrongCells(level: Level, m: Marks): List<Pair<Int, Int>> = cells(level, m).let { now -> Matrices.target(level).flatMapIndexed { i, r -> r.indices.filter { r[it] != now[i][it] }.map { i to it } } }

    /** Mosse fatte, rispetto a quelle concesse da [Level.maxEdges]. */
    fun used(level: Level, m: Marks) = when (level.play) {
        Play.COLOUR -> colours(level, m).distinct().size
        Play.HYPER -> m.sets.sumOf { it.size }
        Play.ORDER -> m.moves.size
        Play.READ -> m.answers.size
        Play.MATRIX -> m.cells.count { it != 0 }
        else -> m.nodes.size + m.edges.size
    }

    internal fun withinLimits(level: Level, m: Marks) = when {
        level.play !in PLAYS || level.play == Play.COLOUR || level.play == Play.MATRIX || level.play == Play.READ -> true
        level.usesAll -> used(level, m) == level.maxEdges
        else -> used(level, m) <= level.maxEdges
    }

    fun refusePick(level: Level, m: Marks, node: Int): Puzzle.Refusal? = when {
        node in m.nodes -> null
        (node in level.setting.sources && level.constraints.none { it.type == ConstraintType.INFECTED_SIR || it.type == ConstraintType.INFECTED_SIS }) || node in level.setting.blocked || level.constraints.any { it.type == ConstraintType.INFLUENCE_SET && it.a == node } -> Puzzle.Refusal.PROTECTED
        m.nodes.size >= level.maxEdges -> Puzzle.Refusal.NO_MOVES_LEFT
        else -> null
    }

    /** Prossima mossa di una sequenza. Null se è ammessa. */
    fun refuseMove(level: Level, moves: List<Edge>, m: Edge): Puzzle.Refusal? = when {
        moves.size >= level.maxEdges -> Puzzle.Refusal.NO_MOVES_LEFT
        level.rule == Rule.CUT || level.rule == Rule.CONTACT -> when (m) {
            !in level.given -> Puzzle.Refusal.NO_EDGE
            in moves -> Puzzle.Refusal.EDGE_USED
            else -> null
        }
        else -> Opinions.refuse(level, graph(level), moves, m)
    }

    /** L'ordine dei contatti come tempi: il primo avviene all'istante 1. */
    private fun clock(moves: List<Edge>) = moves.withIndex().associate { (i, e) -> e to i + 1 }

    fun afterCuts(level: Level, moves: List<Edge>) = Graph(level.shape, level.given - moves.toSet())

    fun check(level: Level, m: Marks, c: Constraint): Check {
        val g = graph(level)
        val target = c.p.toDouble() / c.q
        fun exact(x: Int) = Check(c, x == c.v, if (x == INFINITE) Reading.Infinite else Reading.Count(x))
        fun most(x: Int) = Check(c, x <= c.v, if (x == INFINITE) Reading.Infinite else Reading.Count(x))
        fun yes(ok: Boolean) = Check(c, ok, Reading.YesNo(ok))
        fun value(r: Reading.Ratio) = r.p.toDouble() / r.q
        return when (level.play) {
            Play.COLOUR -> {
                val now = colours(level, m)
                val was = level.setting.before
                when (c.type) {
                    ConstraintType.GROUPS -> exact(now.distinct().size)
                    ConstraintType.GROUP_DENSITY -> Communities.groups(g, now).map(Communities::density).minBy(::value).let { Check(c, value(it) >= target - Checker.EPS, it) }
                    ConstraintType.GROUP_CONDUCTANCE -> Communities.groups(g, now).map(Communities::conductance).maxBy(::value).let { Check(c, value(it) <= target + Checker.EPS, it) }
                    ConstraintType.MODULARITY -> Communities.modularity(g, now).let { Check(c, it >= target - Checker.EPS, Reading.Decimal(it)) }
                    ConstraintType.MATCH -> Communities.jaccard(was, c.a, now, c.b).let { Check(c, abs(value(it) - target) < Checker.EPS, it) }
                    ConstraintType.MERGES -> exact(Communities.merges(was, now).size)
                    ConstraintType.SPLITS -> exact(Communities.splits(was, now).size)
                    ConstraintType.BIRTHS -> exact(Communities.births(was, now).size)
                    ConstraintType.DEATHS -> exact(Communities.deaths(was, now).size)
                    ConstraintType.SPECTRAL_CUT -> Matrices.fiedler(g).let { x ->
                        val side = x.map { if (it > 0) 1 else 2 }
                        val bad = now.indices.count { now[it] != side[it] }
                        minOf(bad, g.n - bad).let { Check(c, it == 0, if (it == 0) Reading.YesNo(true) else Reading.Failing(it)) }
                    }
                    ConstraintType.LABELS_FINAL, ConstraintType.LABELS_TOGETHER -> {
                        val goal = if (c.type == ConstraintType.LABELS_FINAL) Communities.propagate(g, was) else Communities.together(g, was, c.v)
                        now.indices.count { now[it] != goal[it] }.let { Check(c, it == 0, if (it == 0) Reading.YesNo(true) else Reading.Failing(it)) }
                    }
                    ConstraintType.MUTUAL_INFORMATION -> Communities.nmi(was, now).let { Check(c, abs(it - target) < Checker.EPS, Reading.Decimal(it)) }
                    else -> most(Communities.changed(was, now).size)
                }
            }
            Play.SELECT -> when (c.type) {
                ConstraintType.SPREAD_TIME -> if (m.nodes.isEmpty()) Check(c, false, Reading.Missing) else most(Contagion.simple(g, m.nodes).drop(1).max())
                ConstraintType.CONTAIN -> most(Contagion.simple(g, level.setting.sources, m.nodes).drop(1).count { it != INFINITE })
                ConstraintType.CASCADE -> Contagion.threshold(g, m.nodes, c.p, c.q).drop(1).count { it != INFINITE }.let { Check(c, it >= c.v, Reading.Count(it)) }
                ConstraintType.RESIST -> Contagion.weak(g, m.nodes, c.p, c.q).size.let { bad ->
                    if (bad > 0) Check(c, false, Reading.Failing(bad)) else Check(c, m.nodes.size >= c.v, Reading.Count(m.nodes.size))
                }
                in PREDICTIONS -> predicted(level, c).let { real ->
                    val bad = (real - m.nodes.toSet()).size + (m.nodes - real).size
                    if (bad == 0) Check(c, true, Reading.Count(real.size)) else Check(c, false, Reading.Failing(bad))
                }
                ConstraintType.NODE_SEEDS, ConstraintType.PARITY_SEEDS, ConstraintType.TIME_SEEDS, ConstraintType.BLOCKED_SEEDS, ConstraintType.PAYOFF_SEEDS ->
                    Contagion.varying(level, m.nodes, c).drop(1).count { it != INFINITE }.let { Check(c, it == g.n - level.setting.blocked.size, Reading.Count(it)) }
                else -> Contagion.strongViolations(g, m.edges).size.let { bad ->
                    if (bad > 0) Check(c, false, Reading.Failing(bad)) else Check(c, m.edges.size >= c.v, Reading.Count(m.edges.size))
                }
            }
            Play.ORDER -> when (c.type) {
                ConstraintType.GN_SPLIT -> Communities.wrongCut(g, m.moves).let { bad ->
                    if (bad >= 0) Check(c, false, Reading.WrongCut(bad + 1)) else exact(Metrics.components(afterCuts(level, m.moves)).size)
                }
                ConstraintType.CONSENSUS_VOTER, ConstraintType.CONSENSUS_MAJORITY, ConstraintType.CONSENSUS_SZNAJD ->
                    Opinions.after(level, m.moves).drop(1).count { it.toInt() == c.v }.let { Check(c, it == g.n, Reading.Count(it)) }
                ConstraintType.LABELS_LEFT -> exact(Opinions.after(level, m.moves).drop(1).distinct().size)
                ConstraintType.LOUVAIN -> Communities.modularity(g, Opinions.after(level, m.moves).drop(1).map { it.toInt() }).let { Check(c, it >= target - Checker.EPS, Reading.Decimal(it)) }
                ConstraintType.OPINION_SPREAD -> Opinions.spread(Opinions.after(level, m.moves)).let { Check(c, it <= c.v + Checker.EPS, Reading.Decimal(it)) }
                ConstraintType.OPINION_OF -> Opinions.after(level, m.moves)[c.a].let { Check(c, abs(it - c.v) < Checker.EPS, Reading.Decimal(it)) }
                ConstraintType.INFORMS -> yes(c.b in Temporal.reached(g.n, clock(m.moves), c.a))
                ConstraintType.KEEPS_FROM -> yes(c.b !in Temporal.reached(g.n, clock(m.moves), c.a))
                else -> exact(Temporal.reached(g.n, clock(m.moves), c.a).size)
            }
            Play.MATRIX -> (if (reorders(level)) Matrices.broken(g, order(level, m)) else wrongCells(level, m).size).let { Check(c, it == 0, if (it == 0) Reading.YesNo(true) else Reading.Failing(it)) }
            Play.READ -> m.answers[level.constraints.indexOf(c)].let { x -> Check(c, x != null && x in Matrices.answers(level.setting.matrix, c), if (x == null) Reading.Missing else Reading.Count(x)) }
            else -> {
                val s = sets(level, m)
                when (c.type) {
                    // Contano gli insiemi, non le lettere né l'ordine; quelli vuoti si ignorano.
                    ConstraintType.CLIQUE_COMMUNITIES -> {
                        val real = Communities.kCliques(g, c.v).toSet()
                        val mine = s.filter { it.isNotEmpty() }.toSet()
                        val bad = maxOf((real - mine).size, (mine - real).size)
                        Check(c, bad == 0, if (bad == 0) Reading.Count(real.size) else Reading.Failing(bad))
                    }
                    ConstraintType.HYPER_SIZE -> exact(s[c.a - 1].size)
                    ConstraintType.HYPER_DEGREE -> exact(Hypergraph.degree(s, c.a))
                    ConstraintType.HYPER_SHARED -> exact(Hypergraph.shared(s, c.a, c.b).size)
                    ConstraintType.HYPER_PROJECTED -> exact(Hypergraph.projection(s).size)
                    ConstraintType.HYPER_DISTANCE -> exact(Hypergraph.distance(s, c.a, c.b, c.p))
                    ConstraintType.HYPER_OPEN -> exact(Hypergraph.triples(s, closed = false).size)
                    else -> exact(Hypergraph.triples(s, closed = true).size)
                }
            }
        }
    }

    private val PREDICTIONS = ConstraintType.entries.filter { it.isPrediction }.toSet()

    /** I nodi che la regola del vincolo determina. Nelle cascate chi parte non si conta. */
    fun predicted(level: Level, c: Constraint): Set<Int> {
        val g = graph(level)
        val s = level.setting
        return when (c.type) {
            ConstraintType.INFLUENCE_SET -> Temporal.reached(g.n, s.times, c.a)
            ConstraintType.INFECTED_SIR -> Contagion.infectedAt(g, s.sources, c.v, c.p, again = false)
            ConstraintType.INFECTED_SIS -> Contagion.infectedAt(g, s.sources, c.v, 1, again = true)
            ConstraintType.WINDOW_DEGREE -> Temporal.busiest(g.n, s.times, c.a, c.b)
            else -> Contagion.varying(level, s.sources, c).let { t -> (1..g.n).filter { t[it] != INFINITE && it !in s.sources } }
        }.toSet()
    }

    /** Cosa evidenziare. Con [explain] si mostra anche perché: solo dopo una verifica. */
    fun evidence(level: Level, m: Marks, c: Constraint?, explain: Boolean): Evidence {
        val asked = Evidence(c?.nodes.orEmpty())
        if (c == null || !explain) return if (level.rule == Rule.CONTACT || level.rule == Rule.CUT) asked.copy(steps = clock(m.moves)) else asked
        val g = graph(level)
        fun arrival(t: IntArray) = Evidence(nodeValues = (1..g.n).filter { t[it] != INFINITE }.associateWith { t[it].toDouble() })
        return when (c.type) {
            ConstraintType.GROUP_CONDUCTANCE, ConstraintType.MODULARITY -> colours(level, m).let { k -> Evidence(edges = g.edges().filter { k[it.u - 1] != k[it.v - 1] }) }
            ConstraintType.GROUP_DENSITY -> Communities.groups(g, colours(level, m)).minBy { d -> Communities.density(d).let { it.p.toDouble() / it.q } }.let { Evidence(it.nodes) }
            ConstraintType.CHANGES_MAX -> Evidence(Communities.changed(level.setting.before, colours(level, m)))
            ConstraintType.SPREAD_TIME -> arrival(Contagion.simple(g, m.nodes))
            ConstraintType.CONTAIN -> arrival(Contagion.simple(g, level.setting.sources, m.nodes))
            ConstraintType.CASCADE -> arrival(Contagion.threshold(g, m.nodes, c.p, c.q))
            ConstraintType.NODE_SEEDS, ConstraintType.PARITY_SEEDS, ConstraintType.TIME_SEEDS, ConstraintType.BLOCKED_SEEDS, ConstraintType.PAYOFF_SEEDS -> arrival(Contagion.varying(level, m.nodes, c))
            ConstraintType.RESIST -> Evidence(Contagion.weak(g, m.nodes, c.p, c.q))
            ConstraintType.STRONG_CLOSURE -> Evidence(edges = Contagion.strongViolations(g, m.edges).firstOrNull()?.toList().orEmpty())
            ConstraintType.GN_SPLIT -> afterCuts(level, m.moves).let { now ->
                Evidence(steps = clock(m.moves), groups = Metrics.components(now).map { it.bits() }, edgeValues = Metrics.edgeTraffic(now).filterKeys { it in Communities.busiest(now) })
            }
            ConstraintType.INFORMS, ConstraintType.KEEPS_FROM, ConstraintType.INFORMS_COUNT ->
                Evidence(listOf(c.a) + Temporal.reached(g.n, clock(m.moves), c.a), steps = clock(m.moves))
            ConstraintType.HYPER_SHARED -> Evidence(Hypergraph.shared(sets(level, m), c.a, c.b))
            ConstraintType.HYPER_PROJECTED -> Evidence(edges = Hypergraph.projection(sets(level, m)).toList())
            ConstraintType.HYPER_OPEN, ConstraintType.HYPER_CLOSED ->
                Evidence(Hypergraph.triples(sets(level, m), closed = c.type == ConstraintType.HYPER_CLOSED).firstOrNull().orEmpty())
            else -> asked
        }
    }

    // --- Verso la soluzione -----------------------------------------------------------------

    /** Completa una sequenza già iniziata, oppure null se da qui non si riesce. La ricerca è limitata. */
    fun finish(level: Level, start: List<Edge>, budget: Int = 60_000): List<Edge>? {
        val g = graph(level)
        var left = budget
        val dead = HashSet<Any>()
        val options = when (level.rule) {
            Rule.FOLLOW, Rule.RELABEL -> (1..g.n).map { Edge(it, it) }
            Rule.SPEAK, Rule.JOIN -> level.given.flatMap { listOf(it, Edge(it.v, it.u)) }
            else -> level.given
        }
        fun go(moves: List<Edge>): List<Edge>? {
            if (left-- < 0) return null
            if (Puzzle.isSolved(level, Marks(moves = moves))) return moves
            if (moves.size >= level.maxEdges) return null
            // Stesse opinioni con lo stesso numero di mosse: è già stato provato.
            val key: Any = when (level.rule) {
                Rule.FOLLOW, Rule.MEET, Rule.RELABEL, Rule.JOIN, Rule.PERSUADE -> Opinions.after(level, moves).toList() to moves.size
                Rule.SPEAK -> Opinions.after(level, moves).toList() to moves.map { it.u }.toSet()
                Rule.CUT -> moves.toSet()
                else -> moves
            }
            if (!dead.add(key)) return null
            val next = if (level.rule == Rule.CUT) Communities.busiest(afterCuts(level, moves)) else options
            for (e in next) if (refuseMove(level, moves, e) == null) go(moves + e)?.let { return it }
            return null
        }
        if (level.rule == Rule.CUT && Communities.wrongCut(g, start) >= 0) return null
        return go(start)
    }

    /** La soluzione nota con i gruppi rinominati per somigliare il più possibile a quelli del giocatore. */
    fun closestColours(level: Level, m: Marks): List<Int> {
        val goal = level.answer.colours
        if (level.setting.before.isNotEmpty()) return goal
        val now = colours(level, m)
        val names = (1..level.setting.groups).toList()
        fun orders(l: List<Int>): List<List<Int>> = if (l.isEmpty()) listOf(emptyList()) else l.flatMap { x -> orders(l - x).map { listOf(x) + it } }
        return orders(names).map { o -> goal.map { o[it - 1] } }.maxBy { k -> k.indices.count { k[it] == now[it] } }
    }

    /** Come [closestColours], ma per gli insiemi: conta quali sono, non la loro lettera. */
    fun closestSets(level: Level, m: Marks): List<List<Int>> {
        val goal = level.answer.sets
        if (level.constraints.none { it.type == ConstraintType.CLIQUE_COMMUNITIES }) return goal
        val now = sets(level, m)
        fun orders(l: List<List<Int>>): List<List<List<Int>>> = if (l.isEmpty()) listOf(emptyList()) else l.indices.flatMap { i -> orders(l.filterIndexed { j, _ -> j != i }).map { listOf(l[i]) + it } }
        return orders(goal).maxBy { o -> o.indices.sumOf { i -> o[i].count { it in now[i] } } }
    }

    /** I nodi di una soluzione che tiene il più possibile le scelte già fatte. */
    fun closestPicks(level: Level, m: Marks): List<Int> {
        var best = level.answer.nodes
        var kept = best.count { it in m.nodes }
        if (level.maxEdges <= 4 && level.constraints.none { it.type.isPrediction }) Metrics.subsets(level.shape.n, level.maxEdges) { s ->
            val picks = s.bits()
            val k = picks.count { it in m.nodes }
            if (k > kept && picks.none { refusePick(level, Marks(), it) != null } && Puzzle.isSolved(level, Marks(nodes = picks))) { best = picks; kept = k }
        }
        return best
    }
}
