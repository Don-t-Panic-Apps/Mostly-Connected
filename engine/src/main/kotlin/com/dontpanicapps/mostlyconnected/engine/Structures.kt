package com.dontpanicapps.mostlyconnected.engine

/** Reti con archi amici e nemici. I legami in [negative] sono ostili, gli altri amichevoli. */
object Signed {
    /** I segni dopo le modifiche: ogni arco toccato cambia segno. */
    fun after(level: Level, m: Marks): Set<Edge> = level.setting.signs.toSet().let { s -> (s - m.edges.toSet()) + (m.edges - s) }

    /** I legami fuori posto con questa divisione: amici separati o nemici insieme. */
    fun misplaced(edges: List<Edge>, negative: Set<Edge>, side: List<Int>) = edges.filter { (side[it.u - 1] == side[it.v - 1]) == (it in negative) }

    /** La divisione in due fazioni con meno legami fuori posto. Se sono zero la rete è in equilibrio. */
    fun best(n: Int, edges: List<Edge>, negative: Set<Edge>): Pair<Int, List<Int>> = (0 until (1 shl n - 1)).map { s -> List(n) { if (it > 0 && s shr (it - 1) and 1 == 1) 2 else 1 } }
        .map { misplaced(edges, negative, it).size to it }.minBy { it.first }

    fun balanced(n: Int, edges: List<Edge>, negative: Set<Edge>) = best(n, edges, negative).first == 0

    /** I triangoli con un numero dispari di legami ostili. */
    fun tense(g: Graph, negative: Set<Edge>): List<List<Edge>> = Cores.triangles(g).map { (a, b, c) -> listOf(Edge(a, b), Edge(b, c), Edge(a, c)) }.filter { t -> t.count { it in negative } % 2 == 1 }
}

/** Nuclei e crolli. */
object Cores {
    fun triangles(g: Graph): List<List<Int>> = buildList {
        for (a in 1..g.n) for (b in a + 1..g.n) if (g.has(a, b)) for (c in b + 1..g.n) if (g.has(a, c) && g.has(b, c)) add(listOf(a, b, c))
    }

    /** Il k-core: si tolgono i nodi con meno di k vicini, finché non ce ne sono più. */
    fun core(g: Graph, k: Int): List<Int> {
        var left = (1 shl g.n + 1) - 2
        while (true) {
            val weak = left.bits().filter { (g.adj[it] and left).countOneBits() < k }
            if (weak.isEmpty()) return left.bits()
            for (i in weak) left = left and (1 shl i).inv()
        }
    }

    /** Il numero di nucleo di ogni nodo: il k più alto a cui resiste. */
    fun numbers(g: Graph): IntArray = IntArray(g.n + 1).also { x -> for (k in 1 until g.n) for (i in core(g, k)) x[i] = k }

    /**
     * Crollo per sovraccarico. Chi cade divide il suo carico in parti uguali tra i vicini ancora in piedi; chi supera il
     * limite cade al passo dopo. Restituisce a quale passo cade ogni nodo, o [INFINITE], e i carichi finali.
     */
    fun collapse(g: Graph, load: List<Int>, limit: List<Int>, first: List<Int>, safe: List<Int> = emptyList()): Pair<IntArray, DoubleArray> {
        val at = IntArray(g.n + 1) { INFINITE }
        val x = DoubleArray(g.n + 1) { if (it == 0) 0.0 else load[it - 1].toDouble() }
        var falling = first.filter { it !in safe }
        var step = 0
        while (falling.isNotEmpty()) {
            for (i in falling) at[i] = step
            for (i in falling) {
                val near = g.adj[i].bits().filter { at[it] == INFINITE }
                for (j in near) x[j] += x[i] / near.size
                x[i] = 0.0
            }
            step++
            falling = (1..g.n).filter { at[it] == INFINITE && it !in safe && x[it] > limit[it - 1] + Checker.EPS }
        }
        return at to x
    }

    fun fallen(level: Level, first: List<Int>, safe: List<Int> = emptyList()): List<Int> =
        collapse(Arena.graph(level), level.setting.loads, level.setting.limits, first, safe).first.let { t -> (1..level.shape.n).filter { t[it] != INFINITE } }
}

/** Terne di nodi in una rete diretta, contate per forma. Valgono solo quelle esatte: nessun arco in più tra i tre. */
object Motifs {
    /** Il risolutore la chiama milioni di volte: niente liste. */
    fun of(g: Graph, a: Int, b: Int, c: Int): ConstraintType? {
        fun x(i: Int, j: Int) = g.adj[i] shr j and 1
        val ab = x(a, b); val ba = x(b, a); val bc = x(b, c); val cb = x(c, b); val ac = x(a, c); val ca = x(c, a)
        if (ab + ba > 1 || bc + cb > 1 || ac + ca > 1) return null
        val outA = ab + ac
        val outB = ba + bc
        val outC = ca + cb
        return when (outA + outB + outC) {
            2 -> if (outA == 2 || outB == 2 || outC == 2) ConstraintType.MOTIF_OUT else if (ba + ca == 2 || ab + cb == 2 || ac + bc == 2) ConstraintType.MOTIF_IN else ConstraintType.MOTIF_CHAIN
            3 -> if (outA == 1 && outB == 1) ConstraintType.FEEDBACK else ConstraintType.FEED_FORWARD
            else -> null
        }
    }

    fun count(g: Graph, type: ConstraintType): Int {
        var k = 0
        for (a in 1..g.n) for (b in a + 1..g.n) for (c in b + 1..g.n) if (of(g, a, b, c) == type) k++
        return k
    }

    fun all(g: Graph, type: ConstraintType): List<List<Int>> = buildList {
        for (a in 1..g.n) for (b in a + 1..g.n) for (c in b + 1..g.n) if (of(g, a, b, c) == type) add(listOf(a, b, c))
    }
}

/** Colorazioni, coppie e flussi. */
object Matchings {
    fun conflicts(edges: List<Edge>, colours: List<Int>) = edges.filter { colours[it.u - 1] == colours[it.v - 1] }

    /** Una colorazione con al più [k] colori, oppure null. */
    fun colouring(g: Graph, k: Int): List<Int>? {
        val c = IntArray(g.n + 1)
        fun go(i: Int): Boolean {
            if (i > g.n) return true
            val used = c.max()
            for (x in 1..minOf(k, used + 1)) if (g.adj[i].bits().none { c[it] == x }) { c[i] = x; if (go(i + 1)) return true; c[i] = 0 }
            return false
        }
        return if (go(1)) c.drop(1) else null
    }

    fun chromatic(g: Graph): Int = (1..g.n).first { colouring(g, it) != null }

    /** Un accoppiamento massimo: archi senza nodi in comune, il più possibile. */
    fun pairing(g: Graph): List<Edge> {
        fun go(free: Int): List<Edge> {
            if (free == 0) return emptyList()
            val i = free.countTrailingZeroBits()
            val rest = free and (1 shl i).inv()
            var best = go(rest)
            for (j in (g.adj[i] and rest).bits()) (listOf(Edge(i, j)) + go(rest and (1 shl j).inv())).let { if (it.size > best.size) best = it }
            return best
        }
        return go((1 shl g.n + 1) - 2)
    }

    /** Quanti nodi compaiono in più di uno degli archi. */
    fun clashes(edges: List<Edge>) = edges.flatMap { listOf(it.u, it.v) }.groupBy { it }.count { it.value.size > 1 }

    /** Unità spinte su ogni arco. */
    fun pushed(moves: List<Edge>): Map<Edge, Int> = moves.groupingBy { it }.eachCount()

    /** Quanto entra meno quanto esce. */
    fun excess(flow: Map<Edge, Int>, i: Int) = flow.entries.sumOf { (e, x) -> if (e.v == i) x else if (e.u == i) -x else 0 }

    /**
     * Un flusso da [s] a [t] di almeno [value] unità che contiene quello già spinto in [base], oppure null. È una
     * circolazione con minimi: l'arco t→s porta il valore, e ogni minimo diventa domanda per una sorgente ausiliaria.
     */
    fun flow(n: Int, capacity: Map<Edge, Int>, s: Int, t: Int, value: Int, base: Map<Edge, Int> = emptyMap()): Map<Edge, Int>? {
        val from = 0
        val to = n + 1
        val c = Array(n + 2) { IntArray(n + 2) }
        for ((e, k) in capacity) {
            val b = base[e] ?: 0
            c[e.u][e.v] += k - b
            c[from][e.v] += b
            c[e.u][to] += b
        }
        c[from][s] += value
        c[t][to] += value
        c[t][s] += 1000
        val start = c.map { it.clone() }
        var need = c[from].sum()
        while (need > 0) {
            val prev = IntArray(n + 2) { -1 }
            prev[from] = from
            val queue = ArrayDeque(listOf(from))
            while (queue.isNotEmpty() && prev[to] < 0) queue.removeFirst().let { u -> for (v in 0..to) if (prev[v] < 0 && c[u][v] > 0) { prev[v] = u; queue += v } }
            if (prev[to] < 0) return null
            var v = to
            while (v != from) { c[prev[v]][v]--; c[v][prev[v]]++; v = prev[v] }
            need--
        }
        return capacity.keys.associateWith { e -> (base[e] ?: 0) + (start[e.u][e.v] - c[e.u][e.v]).coerceAtLeast(0) }.filterValues { it > 0 }
    }

    fun maxFlow(n: Int, capacity: Map<Edge, Int>, s: Int, t: Int): Int = (0..capacity.values.sum()).last { flow(n, capacity, s, t, it) != null }
}

/** Ciò che si vede da un nodo: la sua rete personale, e la strada scelta guardando solo i vicini. */
object Local {
    fun egoEdges(g: Graph, a: Int): List<Edge> = (g.adj[a] or (1 shl a)).let { m -> g.edges().filter { m hasBit it.u && m hasBit it.v } }

    /** I gruppi in cui si dividono i vicini di [a] quando [a] non c'è. */
    fun circles(g: Graph, a: Int): List<List<Int>> {
        val near = g.adj[a].bits()
        return Metrics.components(Graph(Shape(g.n), g.edges().filter { it.u in near && it.v in near })).map { it.bits() }.filter { it.first() in near }
    }

    /** Distanza in posti lungo un anello di [n] nodi. */
    fun ring(n: Int, a: Int, b: Int) = kotlin.math.abs(a - b).let { minOf(it, n - it) }

    /** La strada golosa: ogni volta il vicino più vicino alla meta; a pari merito il numero più basso. Null se ci si blocca. */
    fun greedy(g: Graph, a: Int, b: Int): List<Int>? {
        val trail = mutableListOf(a)
        while (trail.last() != b) {
            val at = trail.last()
            val next = g.adj[at].bits().minByOrNull { ring(g.n, it, b) * 100 + it } ?: return null
            if (ring(g.n, next, b) >= ring(g.n, at, b)) return null
            trail += next
        }
        return trail
    }
}

/** Reti a strati: gli stessi nodi, legami di due tipi. 1 per lo strato A, 2 per B, 3 per entrambi. */
object Layers {
    private const val FAR = 1000

    fun layer(n: Int, edges: Map<Edge, Int>, k: Int) = Graph(Shape(n), edges.filterValues { it and k != 0 }.keys)

    /** Passi più cambi di strato: è la lunghezza del cammino nella rete a strati, dove cambiare è un arco. Null se manca un arco. */
    fun cost(edges: Map<Edge, Int>, trail: List<Edge>): Pair<Int, Int>? {
        var best = intArrayOf(0, 0)
        for (e in trail) {
            val k = edges[e] ?: return null
            best = IntArray(2) { x -> if (k and (1 shl x) == 0) FAR else minOf(best[x], best[1 - x] + 1) }
        }
        return best.min().let { if (it >= FAR) null else trail.size + it to it }
    }

    /** Il gruppo più grande in cui tutti restano collegati in entrambi gli strati, usando solo nodi del gruppo. */
    fun mutual(n: Int, edges: Map<Edge, Int>): List<List<Int>> {
        fun split(group: List<Int>): List<List<Int>> {
            for (k in 1..2) {
                val g = Graph(Shape(n), edges.filter { (e, x) -> x and k != 0 && e.u in group && e.v in group }.keys)
                val parts = Metrics.components(g).map { it.bits() }.filter { it.first() in group }
                if (parts.size > 1) return parts.flatMap(::split)
            }
            return listOf(group)
        }
        return split((1..n).toList()).sortedByDescending { it.size }
    }
}

/** Complessi simpliciali: la rete dà nodi e archi, gli insiemi sono le facce riempite. */
object Complexes {
    /** Le facce che mancano: lati non presenti nella rete e, per le facce da quattro, i loro triangoli. */
    fun missing(g: Graph, sets: List<List<Int>>): Int {
        val own = sets.filter { it.isNotEmpty() }.toSet()
        val sides = own.flatMap { s -> s.flatMap { i -> s.filter { it > i }.map { Edge(i, it) } } }.toSet().count { !g.has(it) }
        val faces = own.filter { it.size > 3 }.flatMap { s -> s.map { s - it } }.toSet().count { it !in own }
        return sides + faces + own.count { it.size < 3 }
    }

    fun faces(sets: List<List<Int>>, size: Int) = sets.filter { it.size == size }.toSet().size

    /** I buchi: cicli indipendenti che nessuna faccia riempie, cioè il primo numero di Betti. */
    fun holes(g: Graph, sets: List<List<Int>>): Int {
        val edges = g.edges()
        val rows = sets.filter { it.size == 3 }.toSet().map { (a, b, c) -> listOf(Edge(a, b), Edge(b, c), Edge(a, c)).fold(0L) { x, e -> edges.indexOf(e).let { if (it < 0) x else x or (1L shl it) } } }
        // Rango del bordo in aritmetica modulo 2.
        val base = mutableListOf<Long>()
        for (r in rows) base.fold(r) { x, b -> minOf(x, x xor b) }.let { if (it != 0L) base += it }
        return edges.size - g.n + Metrics.components(g).size - base.size
    }
}

/** Scelte fatte in fila: ognuno ha un'impressione propria e vede le scelte dei vicini venuti prima. */
object Herd {
    /** Con almeno due scelte di scarto si segue il gruppo, altrimenti la propria impressione. */
    fun choices(g: Graph, own: List<Int>): List<Int> {
        val x = IntArray(g.n + 1)
        for (i in 1..g.n) {
            val seen = g.adj[i].bits().filter { it < i }
            val gap = seen.count { x[it] == 1 } - seen.count { x[it] == 2 }
            x[i] = if (gap >= 2) 1 else if (gap <= -2) 2 else own[i - 1]
        }
        return x.drop(1)
    }
}
