package com.dontpanicapps.mostlyconnected.engine

import kotlin.math.abs

/** Regole dei giochi in cui il grafo è dato: percorrere, attaccare, prevedere. Gli altri sono in [Arena]. */
object Puzzle {
    /** Perché una mossa non è ammessa. */
    enum class Refusal { NO_EDGE, EDGE_USED, NODE_USED, NO_MOVES_LEFT, PROTECTED, ALREADY_LINKED, TOO_EARLY, HAS_SPOKEN, NO_EFFECT, TOO_FAR, DISAGREE, FIXED, NO_QUORUM }

    private val ENDS = setOf(ConstraintType.TRACE_FROM, ConstraintType.TRACE_TO, ConstraintType.GREEDY_ROUTE, ConstraintType.LAYER_ROUTE)
    private fun visitsOnce(level: Level) = level.constraints.none { it.type == ConstraintType.TRACE_EVERY_EDGE }
    private fun closes(level: Level) = level.constraints.any { it.type == ConstraintType.TRACE_CLOSED || it.type == ConstraintType.TRACE_CYCLE }

    fun trailEdges(level: Level, trail: List<Int>) = trail.zipWithNext { a, b -> level.shape.edge(a, b) }

    /** Prossimo passo di un percorso. Null se è ammesso. */
    fun refuseStep(level: Level, trail: List<Int>, node: Int): Refusal? {
        val last = trail.lastOrNull() ?: return null
        val e = level.shape.edge(last, node)
        val used = trailEdges(level, trail)
        val closed = trail.size > 1 && trail.first() == last
        return when {
            e !in level.given -> Refusal.NO_EDGE
            e in used -> Refusal.EDGE_USED
            used.isNotEmpty() && level.setting.times.isNotEmpty() && level.setting.times.getValue(e) <= level.setting.times.getValue(used.last()) -> Refusal.TOO_EARLY
            visitsOnce(level) && closed -> Refusal.NODE_USED
            visitsOnce(level) && node in trail && !(closes(level) && node == trail.first() && trail.size > 2) -> Refusal.NODE_USED
            else -> null
        }
    }

    fun refuseRemoval(level: Level, marks: Marks, node: Int): Refusal? = when {
        node in marks.nodes -> null
        level.constraints.any { it.type == ConstraintType.ATTACK_SEPARATE && node in it.nodes } -> Refusal.PROTECTED
        marks.nodes.size >= level.maxEdges -> Refusal.NO_MOVES_LEFT
        else -> null
    }

    fun refuseCut(level: Level, marks: Marks, e: Edge): Refusal? = when {
        e !in level.given -> Refusal.NO_EDGE
        e in marks.edges -> null
        marks.edges.size >= level.maxEdges -> Refusal.NO_MOVES_LEFT
        else -> null
    }

    /** Il grafo dopo le rimozioni: i nodi tolti restano, ma isolati. */
    fun remaining(level: Level, marks: Marks) = Graph(level.shape, level.given.filter { e -> e !in marks.edges && marks.nodes.none { e.touches(it) } })

    private fun removedMask(m: Marks) = m.nodes.fold(0) { x, i -> x or (1 shl i) }

    fun check(level: Level, marks: Marks): List<Check> = level.constraints.mapIndexed { i, c -> check(level, marks, i, c) }

    fun isSolved(level: Level, marks: Marks) = check(level, marks).all { it.ok } && Arena.withinLimits(level, marks) &&
        (level.play != Play.ATTACK || marks.nodes.size + marks.edges.size <= level.maxEdges)

    private fun validTrail(level: Level, trail: List<Int>): Boolean =
        trail.indices.all { i -> refuseStep(level, trail.take(i), trail[i]) == null }

    private fun check(level: Level, marks: Marks, index: Int, c: Constraint): Check {
        if (level.play in Arena.PLAYS) return Arena.check(level, marks, c)
        val trail = marks.trail
        val steps = maxOf(0, trail.size - 1)
        val closed = steps > 1 && trail.first() == trail.last()
        fun yes(ok: Boolean) = Check(c, ok, Reading.YesNo(ok))
        return when (c.type) {
            ConstraintType.TRACE_EVERY_EDGE -> Check(c, steps == level.given.size && validTrail(level, trail), Reading.Count(steps))
            ConstraintType.TRACE_EVERY_NODE -> trail.toSet().size.let { Check(c, it == level.shape.n && validTrail(level, trail), Reading.Count(it)) }
            ConstraintType.TRACE_CYCLE -> Check(c, closed && steps == c.v && validTrail(level, trail), Reading.Count(steps))
            ConstraintType.TRACE_CLOSED -> yes(closed)
            ConstraintType.TIMED -> yes(steps > 0 && validTrail(level, trail))
            ConstraintType.FOREMOST, ConstraintType.FASTEST, ConstraintType.FEWEST_STEPS ->
                if (steps == 0 || !validTrail(level, trail)) Check(c, false, Reading.Missing)
                else Temporal.cost(level.setting.times, trailEdges(level, trail), c.type).let { Check(c, it <= c.v, Reading.Count(it)) }
            ConstraintType.GREEDY_ROUTE -> Check(c, trail.isNotEmpty() && trail == Local.greedy(Graph(level.shape, level.given), c.a, c.b), if (trail.lastOrNull() == c.b && trail.first() == c.a) Reading.YesNo(trail == Local.greedy(Graph(level.shape, level.given), c.a, c.b)) else Reading.Missing)
            ConstraintType.LAYER_ROUTE -> Layers.cost(level.setting.layers, trailEdges(level, trail)).let { x ->
                if (x == null || steps == 0 || trail.first() != c.a || trail.last() != c.b || !validTrail(level, trail)) Check(c, false, Reading.Missing) else Check(c, x.first <= c.v, Reading.Count(x.first))
            }
            ConstraintType.LAYER_CHANGES -> Layers.cost(level.setting.layers, trailEdges(level, trail)).let { x -> if (x == null || steps == 0) Check(c, false, Reading.Missing) else Check(c, x.second <= c.v, Reading.Count(x.second)) }
            ConstraintType.TRACE_FROM -> yes(trail.firstOrNull() == c.a)
            ConstraintType.TRACE_TO -> yes(steps > 0 && trail.last() == c.a)
            ConstraintType.ATTACK_GIANT -> Metrics.giant(remaining(level, marks), removedMask(marks)).let { Check(c, it <= c.v, Reading.Count(it)) }
            ConstraintType.ATTACK_SEPARATE -> yes(!(Metrics.reach(remaining(level, marks), c.a) hasBit c.b))
            else -> {
                val pair = marks.pairs[index] ?: return Check(c, false, Reading.Missing)
                val g = Graph(level.shape, level.given)
                val all = Metrics.scores(g, checkNotNull(c.type.score))
                val own = all[pair] ?: return Check(c, false, Reading.AlreadyLinked)
                val best = all.values.max()
                Check(c, abs(best - own) < Checker.EPS && best > 0, Reading.Pair(pair, Reading.Ranked(own, best)))
            }
        }
    }

    /** Cosa mostrare sulla tavola. [explain] aggiunge i valori: solo dopo una verifica. */
    fun evidence(level: Level, marks: Marks, index: Int, explain: Boolean): Evidence {
        val c = level.constraints.getOrNull(index)
        return when (level.play) {
            Play.TRACE -> {
                val edges = trailEdges(level, marks.trail)
                val focus = c?.takeIf { it.type in ENDS }?.nodes.orEmpty()
                val odd = if (explain && c?.type == ConstraintType.TRACE_EVERY_EDGE) Metrics.oddNodes(Graph(level.shape, level.given)) else emptyList()
                val missed = if (explain && c?.type == ConstraintType.TRACE_EVERY_NODE) (1..level.shape.n).filter { it !in marks.trail } else emptyList()
                Evidence(focus + odd + missed, edges, steps = edges.withIndex().associate { (i, e) -> e to i + 1 })
            }
            Play.ATTACK -> {
                val g = remaining(level, marks)
                val groups = if (!explain) emptyList() else Metrics.components(g).map { it.bits() }.filter { it.first() !in marks.nodes }.sortedByDescending { it.size }
                Evidence(c?.nodes.orEmpty(), groups = groups)
            }
            Play.PREDICT -> {
                val pair = marks.pairs[index]
                val values = if (explain && c != null) Checker.topPairs(Graph(level.shape, level.given), checkNotNull(c.type.score), pair) else emptyMap()
                Evidence(listOfNotNull(pair?.u, pair?.v), listOfNotNull(pair), pairValues = values)
            }
            Play.BUILD -> Evidence()
            Play.COLOUR, Play.SELECT, Play.ORDER, Play.HYPER, Play.MATRIX, Play.READ -> Arena.evidence(level, marks, c, explain)
        }
    }

    // --- Soluzioni, per aiuti e generatore --------------------------------------------------

    /** Completa un percorso già iniziato, oppure null se da qui non si può più. */
    fun finishTrail(level: Level, trail: List<Int>): List<Int>? {
        val goal = level.constraints.first { it.type != ConstraintType.TRACE_FROM && it.type != ConstraintType.TRACE_TO && it.type != ConstraintType.TRACE_CLOSED }
        // Un percorso si controlla per intero solo quando ha la lunghezza giusta.
        fun complete(t: List<Int>) = when (goal.type) {
            ConstraintType.TRACE_EVERY_EDGE -> t.size - 1 == level.given.size
            ConstraintType.TRACE_CYCLE -> t.size - 1 == goal.v
            ConstraintType.TIMED, ConstraintType.FOREMOST, ConstraintType.FASTEST, ConstraintType.FEWEST_STEPS, ConstraintType.GREEDY_ROUTE, ConstraintType.LAYER_ROUTE, ConstraintType.LAYER_CHANGES -> t.size > 1
            else -> t.size >= level.shape.n
        }
        val near = (1..level.shape.n).associateWith { v -> level.given.filter { it.touches(v) }.map { if (it.u == v) it.v else it.u } }
        val start = level.constraints.firstOrNull { it.type == ConstraintType.TRACE_FROM || it.type == ConstraintType.GREEDY_ROUTE || it.type == ConstraintType.LAYER_ROUTE }?.a
        fun go(t: List<Int>): List<Int>? {
            if (complete(t) && isSolved(level, Marks(trail = t))) return t
            val next = if (t.isEmpty()) start?.let { listOf(it) } ?: near.keys.toList() else near.getValue(t.last())
            for (v in next) if (refuseStep(level, t, v) == null) go(t + v)?.let { return it }
            return null
        }
        return go(trail)
    }

    /** L'attacco che lascia la componente più piccola: esaustivo, per al più 3 rimozioni su 10 nodi. */
    fun bestAttack(shape: Shape, given: List<Edge>, budget: Int): Pair<Int, List<Int>> {
        val g = Graph(shape, given)
        var best = Int.MAX_VALUE
        var set = 0
        Metrics.subsets(shape.n, budget) { s -> Metrics.giant(g, s).let { if (it < best) { best = it; set = s } } }
        return best to set.bits()
    }

    /** Quanto resta in media del gruppo più grande togliendo a caso [budget] nodi. */
    fun randomFailure(shape: Shape, given: List<Edge>, budget: Int): Double {
        val g = Graph(shape, given)
        var sum = 0
        var count = 0
        Metrics.subsets(shape.n, budget) { s -> sum += Metrics.giant(g, s); count++ }
        return sum.toDouble() / count
    }

    /** La coppia prevista da ogni vincolo di previsione. */
    fun predictions(level: Level): Map<Int, List<Edge>> {
        val g = Graph(level.shape, level.given)
        return level.constraints.indices.associateWith { i ->
            val all = Metrics.scores(g, checkNotNull(level.constraints[i].type.score))
            val best = all.values.max()
            all.filterValues { best - it < Checker.EPS && best > 0 }.keys.toList()
        }
    }
}
