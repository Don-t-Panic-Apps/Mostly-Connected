package com.dontpanicapps.mostlyconnected.engine

import kotlin.math.abs

/** Contagi su una rete: a ogni passo tutti insieme. `passi[i]` è quando il nodo i viene raggiunto, [INFINITE] se mai. */
object Contagion {
    /** Contagio semplice: basta un vicino infetto. I nodi in [immune] non si infettano e non trasmettono. */
    fun simple(g: Graph, from: List<Int>, immune: List<Int> = emptyList()): IntArray = run(g, from, immune) { infected, _ -> infected > 0 }

    /** Contagio complesso: serve almeno una quota p/q di vicini. */
    fun threshold(g: Graph, from: List<Int>, p: Int, q: Int): IntArray = run(g, from, emptyList()) { x, k -> k > 0 && x * q >= p * k }

    /** Infetti al passo [steps], se l'infezione dura [length] passi. Con [again] si torna suscettibili, altrimenti immuni. */
    fun infectedAt(g: Graph, from: List<Int>, steps: Int, length: Int, again: Boolean): List<Int> {
        val left = IntArray(g.n + 1)
        val immune = BooleanArray(g.n + 1)
        for (i in from) left[i] = length
        repeat(steps) {
            val sick = (1..g.n).filter { left[it] > 0 }
            // Chi è ancora infetto non può reinfettarsi: si contagia solo chi era suscettibile all'inizio del passo.
            val fresh = (1..g.n).filter { i -> left[i] == 0 && !immune[i] && sick.any { g.has(i, it) } }
            for (i in sick) { left[i]--; if (left[i] == 0 && !again) immune[i] = true }
            for (i in fresh) left[i] = length
        }
        return (1..g.n).filter { left[it] > 0 }
    }

    /** Cascata con le soglie variabili di [c], per esattamente c.v passi: con soglie che calano, un passo fermo non è la fine. */
    fun varying(level: Level, from: List<Int>, c: Constraint): IntArray {
        val g = Graph(level.shape, level.given)
        val s = level.setting
        val at = IntArray(g.n + 1) { INFINITE }
        var on = 0
        for (i in from) { at[i] = 0; on = on or (1 shl i) }
        for (step in 1..c.v) {
            val fresh = (1..g.n).filter { i ->
                val k = g.adj[i].countOneBits()
                val x = (g.adj[i] and on).countOneBits()
                fun quota(p: Int, q: Int) = k > 0 && x * q >= p * k
                !(on hasBit i) && when (c.metric) {
                    Metric.THRESHOLD_NODE -> x >= s.thresholds[i - 1]
                    Metric.THRESHOLD_PARITY -> if (k % 2 == 0) quota(c.p, c.q) else quota(c.a, c.b)
                    Metric.THRESHOLD_TIME -> if (step <= 2) quota(c.p, c.q) else quota(c.a, c.b)
                    Metric.COORDINATION -> quota(c.q, c.p + c.q)
                    else -> i !in s.blocked && quota(c.p, c.q)
                }
            }
            for (i in fresh) { at[i] = step; on = on or (1 shl i) }
        }
        return at
    }

    private fun run(g: Graph, from: List<Int>, immune: List<Int>, joins: (Int, Int) -> Boolean): IntArray {
        val at = IntArray(g.n + 1) { INFINITE }
        var on = 0
        for (i in from) { at[i] = 0; on = on or (1 shl i) }
        var step = 0
        while (true) {
            step++
            val fresh = (1..g.n).filter { !(on hasBit it) && it !in immune && joins((g.adj[it] and on).countOneBits(), g.adj[it].countOneBits()) }
            if (fresh.isEmpty()) return at
            for (i in fresh) { at[i] = step; on = on or (1 shl i) }
        }
    }

    /** I nodi del gruppo che cederebbero: la quota di vicini fuori dal gruppo basta a convincerli. */
    fun weak(g: Graph, group: List<Int>, p: Int, q: Int): List<Int> {
        val mask = group.fold(0) { m, i -> m or (1 shl i) }
        return group.filter { i -> (g.adj[i] and mask.inv()).countOneBits() * q >= p * g.adj[i].countOneBits() }
    }

    /** Coppie di legami forti che condividono un nodo mentre gli altri due estremi non si conoscono. */
    fun strongViolations(g: Graph, strong: List<Edge>): List<Pair<Edge, Edge>> = buildList {
        for (i in strong.indices) for (j in 0 until i) {
            val x = strong[i]
            val y = strong[j]
            val hub = listOf(x.u, x.v).firstOrNull { y.touches(it) } ?: continue
            val a = if (x.u == hub) x.v else x.u
            val b = if (y.u == hub) y.v else y.u
            if (!g.has(a, b)) add(y to x)
        }
    }
}

/** Opinioni che cambiano parlando. */
object Opinions {
    /** Le opinioni dopo le mosse, con l'indice del nodo. */
    fun after(level: Level, moves: List<Edge>): DoubleArray {
        val x = DoubleArray(level.shape.n + 1) { if (it == 0) 0.0 else level.setting.opinions.getOrElse(it - 1) { 0 }.toDouble() }
        if (level.rule == Rule.REWIRE) return rewired(level, moves).first
        for (m in moves) when (level.rule) {
            Rule.SPEAK -> x[m.v] = x[m.u]
            Rule.FOLLOW, Rule.QUORUM -> x[m.u] = 3 - x[m.u]
            Rule.FEED -> closest(Graph(level.shape, level.given), x, m.u, level.setting.confidence)?.let { j -> ((x[m.u] + x[j]) / 2).let { x[m.u] = it; x[j] = it } }
            Rule.MEET -> ((x[m.u] + x[m.v]) / 2).let { x[m.u] = it; x[m.v] = it }
            Rule.RELABEL -> x[m.u] = Communities.relabel(Graph(level.shape, level.given), x.drop(1).map { it.toInt() }, m.u).toDouble()
            Rule.JOIN -> x[m.u] = x[m.v]
            Rule.PERSUADE -> Graph(level.shape, level.given).let { g -> (g.adj[m.u] or g.adj[m.v]).forEachBit { x[it] = x[m.u] } }
            else -> Unit
        }
        return x
    }

    /** Il vicino con l'opinione diversa ma più simile, purché disti meno di [limit]; a pari merito il numero più basso. */
    fun closest(g: Graph, x: DoubleArray, i: Int, limit: Int): Int? =
        g.adj[i].bits().filter { abs(x[it] - x[i]).let { d -> d > Checker.EPS && d < limit } }.minByOrNull { abs(x[it] - x[i]) }

    /** Opinioni e legami dopo le mosse, quando ci si può anche legare a qualcun altro. */
    fun rewired(level: Level, moves: List<Edge>): Pair<DoubleArray, Graph> {
        val x = DoubleArray(level.shape.n + 1) { if (it == 0) 0.0 else level.setting.opinions[it - 1].toDouble() }
        val g = Graph(level.shape, level.given)
        for (m in moves) if (g.has(m.u, m.v)) x[m.v] = x[m.u] else {
            rival(g, x, m.u)?.let { g.flip(m.u, it) }
            g.flip(m.u, m.v)
        }
        return x to g
    }

    /** Il vicino in disaccordo da lasciare: quello con il numero più basso. */
    fun rival(g: Graph, x: DoubleArray, i: Int): Int? = g.adj[i].bits().firstOrNull { x[it] != x[i] }

    fun discordant(level: Level, moves: List<Edge>): List<Edge> = rewired(level, moves).let { (x, g) -> g.edges().filter { x[it.u] != x[it.v] } }

    /** Vero se più di metà dei vicini la pensa in modo diverso: in parità si resta della propria idea. */
    fun outvoted(g: Graph, x: DoubleArray, i: Int): Boolean {
        val near = g.adj[i].bits()
        return 2 * near.count { x[it] != x[i] } > near.size
    }

    fun spread(x: DoubleArray) = x.drop(1).let { it.max() - it.min() }

    fun refuse(level: Level, g: Graph, moves: List<Edge>, m: Edge): Puzzle.Refusal? {
        val x = after(level, moves)
        return when (level.rule) {
            Rule.RELABEL -> x.drop(1).map { it.toInt() }.let { l -> if (Communities.relabel(g, l, m.u) != l[m.u - 1]) null else Puzzle.Refusal.NO_EFFECT }
            Rule.JOIN -> when {
                !g.has(m.u, m.v) -> Puzzle.Refusal.NO_EDGE
                else -> x.drop(1).map { it.toInt() }.let { l ->
                    val next = l.mapIndexed { i, k -> if (i == m.u - 1) l[m.v - 1] else k }
                    if (Communities.modularity(g, next) > Communities.modularity(g, l) + Checker.EPS) null else Puzzle.Refusal.NO_EFFECT
                }
            }
            Rule.PERSUADE -> when {
                !g.has(m.u, m.v) -> Puzzle.Refusal.NO_EDGE
                x[m.u] != x[m.v] -> Puzzle.Refusal.DISAGREE
                (g.adj[m.u] or g.adj[m.v]).bits().all { x[it] == x[m.u] } -> Puzzle.Refusal.NO_EFFECT
                else -> null
            }
            Rule.QUORUM -> if (g.adj[m.u].bits().count { x[it] != x[m.u] } >= level.constraints.first { it.type == ConstraintType.CONSENSUS_Q }.p) null else Puzzle.Refusal.NO_QUORUM
            Rule.FEED -> if (closest(g, x, m.u, level.setting.confidence) != null) null else if (g.adj[m.u].bits().all { x[it] == x[m.u] }) Puzzle.Refusal.NO_EFFECT else Puzzle.Refusal.TOO_FAR
            Rule.REWIRE -> rewired(level, moves).second.let { now ->
                when {
                    m.u == m.v -> Puzzle.Refusal.NO_EDGE
                    now.has(m.u, m.v) -> if (x[m.u] == x[m.v]) Puzzle.Refusal.NO_EFFECT else null
                    x[m.u] != x[m.v] -> Puzzle.Refusal.DISAGREE
                    rival(now, x, m.u) == null -> Puzzle.Refusal.NO_EFFECT
                    else -> null
                }
            }
            Rule.FOLLOW -> if (outvoted(g, x, m.u)) null else Puzzle.Refusal.NO_EFFECT
            Rule.SPEAK -> when {
                !g.has(m.u, m.v) -> Puzzle.Refusal.NO_EDGE
                moves.any { it.u == m.u } -> Puzzle.Refusal.HAS_SPOKEN
                x[m.u] == x[m.v] -> Puzzle.Refusal.NO_EFFECT
                else -> null
            }
            Rule.MEET -> when {
                !g.has(m.u, m.v) -> Puzzle.Refusal.NO_EDGE
                x[m.u] == x[m.v] -> Puzzle.Refusal.NO_EFFECT
                abs(x[m.u] - x[m.v]) >= level.setting.confidence -> Puzzle.Refusal.TOO_FAR
                else -> null
            }
            else -> null
        }
    }
}

/** Reti in cui ogni arco è attivo in un istante: si può proseguire solo su archi più recenti. */
object Temporal {
    /** Tempo di arrivo, durata o numero di archi di un cammino. */
    fun cost(times: Map<Edge, Int>, path: List<Edge>, type: ConstraintType): Int = when (type) {
        ConstraintType.FOREMOST -> times.getValue(path.last())
        ConstraintType.FASTEST -> times.getValue(path.last()) - times.getValue(path.first())
        else -> path.size
    }

    /** Tutti i cammini da a a b che rispettano il tempo, senza ripetere nodi. */
    fun paths(times: Map<Edge, Int>, a: Int, b: Int): List<List<Int>> = buildList {
        fun go(trail: List<Int>, last: Int) {
            if (trail.last() == b) { add(trail); return }
            for ((e, t) in times) if (t > last && e.touches(trail.last())) (if (e.u == trail.last()) e.v else e.u).let { if (it !in trail) go(trail + it, t) }
        }
        go(listOf(a), Int.MIN_VALUE)
    }

    /** Quando ogni nodo può essere raggiunto al più presto da [a]; [INFINITE] se mai. */
    fun arrivals(n: Int, times: Map<Edge, Int>, a: Int): IntArray {
        val at = IntArray(n + 1) { INFINITE }
        at[a] = Int.MIN_VALUE
        for ((e, t) in times.entries.sortedBy { it.value }) {
            // Il confronto è stretto: due archi dello stesso istante non si concatenano.
            if (at[e.u] < t && at[e.v] == INFINITE) at[e.v] = t
            else if (at[e.v] < t && at[e.u] == INFINITE) at[e.u] = t
        }
        return at
    }

    /** I nodi con più contatti tra gli istanti [from] e [to], estremi compresi. */
    fun busiest(n: Int, times: Map<Edge, Int>, from: Int, to: Int): List<Int> {
        val k = (1..n).associateWith { i -> times.count { (e, t) -> t in from..to && e.touches(i) } }
        return k.filterValues { it == k.values.max() }.keys.toList()
    }

    fun reached(n: Int, times: Map<Edge, Int>, a: Int): List<Int> = arrivals(n, times, a).let { t -> (1..n).filter { it != a && t[it] != INFINITE } }
}

/** Ipergrafi: ogni iperarco è un insieme di nodi. */
object Hypergraph {
    fun degree(sets: List<List<Int>>, node: Int) = sets.count { node in it }
    fun shared(sets: List<List<Int>>, a: Int, b: Int) = sets[a - 1].filter { it in sets[b - 1] }

    /** Le coppie che stanno insieme in almeno un iperarco: gli archi della proiezione. */
    fun projection(sets: List<List<Int>>): Set<Edge> = buildSet { for (s in sets) for (i in s) for (j in s) if (i < j) add(Edge(i, j)) }

    /** Passi tra due iperarchi, passando solo tra quelli che condividono almeno [s] nodi. */
    fun distance(sets: List<List<Int>>, a: Int, b: Int, s: Int): Int = walk(sets, a, b, s)?.let { it.size - 1 } ?: INFINITE

    fun walk(sets: List<List<Int>>, a: Int, b: Int, s: Int): List<Int>? {
        var paths = listOf(listOf(a))
        val seen = mutableSetOf(a)
        while (paths.isNotEmpty()) {
            paths.firstOrNull { it.last() == b }?.let { return it }
            paths = paths.flatMap { w -> (1..sets.size).filter { it !in seen && shared(sets, w.last(), it).size >= s }.map { seen += it; w + it } }
        }
        return null
    }

    /** Terne di nodi che si incontrano tutti a coppie. [closed]: esiste un iperarco che li contiene tutti e tre. */
    fun triples(sets: List<List<Int>>, closed: Boolean): List<List<Int>> {
        val near = projection(sets)
        val nodes = sets.flatten().distinct().sorted()
        return buildList {
            for (i in nodes) for (j in nodes) for (k in nodes) if (i < j && j < k && Edge(i, j) in near && Edge(j, k) in near && Edge(i, k) in near)
                if (sets.any { i in it && j in it && k in it } == closed) add(listOf(i, j, k))
        }
    }
}
